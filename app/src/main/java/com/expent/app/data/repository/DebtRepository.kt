package com.expent.app.data.repository

import com.expent.app.core.DebtPerspective
import com.expent.app.core.ShareCode
import com.expent.app.data.local.dao.DebtDao
import com.expent.app.data.local.dao.DebtPaymentDao
import com.expent.app.data.local.dao.DebtWithPaid
import com.expent.app.data.local.entity.DebtEntity
import com.expent.app.data.local.entity.DebtPaymentEntity
import com.expent.app.data.local.entity.DebtType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.UUID
import javax.inject.Inject

/** Outcome of minting (or reusing) a share code for a debt. */
sealed interface ShareDebtResult {
    data class Ready(val code: String, val title: String) : ShareDebtResult
    data object NotSignedIn : ShareDebtResult
    data object NotFound : ShareDebtResult
}

class DebtRepository @Inject constructor(
    private val debtDao: DebtDao,
    private val paymentDao: DebtPaymentDao,
    private val accountScope: AccountScope,
    private val clock: () -> Long
) {

    /**
     * Creates a debt stamped with the signed-in user as its owner, so a
     * different account on the same device never sees it. Debts created before
     * this stamping (creatorId null) rely on the legacy fallback in
     * [DebtPerspective.visibleTo].
     */
    suspend fun addDebt(debt: DebtEntity): Long =
        debtDao.insert(accountScope.currentUid()?.let { debt.copy(creatorId = it) } ?: debt)

    /** Share codes already in use locally, so a new code never collides with them. */
    suspend fun getAllShareCodes(): Set<String> = debtDao.getAllShareCodes().toSet()

    /**
     * Makes a debt shareable: mints its remote identity, creator and a unique
     * share code in one place so the sync engine and the UI never have to
     * coordinate those invariants themselves.
     */
    suspend fun shareDebt(debtId: Long): ShareDebtResult {
        val uid = accountScope.currentUid() ?: return ShareDebtResult.NotSignedIn
        val debt = observeById(debtId).first() ?: return ShareDebtResult.NotFound
        val code = debt.shareCode ?: ShareCode.generateUnique(getAllShareCodes())
        val now = clock()
        val shared = when {
            debt.remoteId == null -> debt.copy(
                remoteId = UUID.randomUUID().toString(),
                creatorId = uid,
                otherParticipantId = null,
                shareCode = code,
                updatedAt = now
            )
            debt.shareCode == null -> debt.copy(shareCode = code, updatedAt = now)
            else -> debt
        }
        if (shared != debt) debtDao.update(shared)
        return ShareDebtResult.Ready(code, debt.title)
    }

    /**
     * Updates a debt. Shared debts get a fresh `updatedAt` so the sync engine
     * recognizes the change and pushes it (last-writer-wins).
     */
    suspend fun updateDebt(debt: DebtEntity) {
        val bumped = if (debt.remoteId != null) {
            debt.copy(updatedAt = clock())
        } else {
            debt
        }
        debtDao.update(bumped)
    }

    /**
     * Deletes a debt. Local-only debts are removed outright; shared debts are
     * tombstoned (`deletedAt` + `updatedAt` bump) so the sync engine pushes the
     * deletion to the other participant as an ordinary write — durable across
     * restarts and impossible to race, unlike a hard delete. The debt's
     * payments are tombstoned with it so no orphan docs linger remotely.
     */
    suspend fun deleteDebt(debt: DebtEntity) {
        if (debt.remoteId == null) {
            debtDao.delete(debt)
            return
        }
        val now = clock()
        debtDao.update(debt.copy(deletedAt = now, updatedAt = now))
        paymentDao.getByDebtId(debt.id).forEach { payment ->
            if (payment.remoteId != null) {
                paymentDao.update(payment.copy(deletedAt = now, updatedAt = now))
            }
        }
    }

    suspend fun deleteDebtById(id: Long) {
        val debt = debtDao.getById(id) ?: return
        deleteDebt(debt)
    }

    /**
     * Debts the signed-in user may see (participant or creator), with the
     * LENT/BORROWED direction flipped to their perspective. On a shared device
     * this is what keeps one account's debts out of another account's list.
     */
    fun observeAll(): Flow<List<DebtWithPaid>> =
        combine(
            accountScope.observeVisibleList(debtDao.observeDebtsWithPaid()) { debt, uid ->
                DebtPerspective.visibleTo(debt.debt, uid)
            },
            accountScope.uid
        ) { debts, uid -> debts.map { it.withPerspective(uid) } }

    fun observeByIdWithPaid(id: Long): Flow<DebtWithPaid?> =
        combine(
            accountScope.observeVisible(debtDao.observeDebtWithPaid(id)) { debt, uid ->
                DebtPerspective.visibleTo(debt.debt, uid)
            },
            accountScope.uid
        ) { debt, uid -> debt?.withPerspective(uid) }

    fun observeById(id: Long): Flow<DebtEntity?> =
        accountScope.observeVisible(debtDao.observeById(id)) { debt, uid ->
            DebtPerspective.visibleTo(debt, uid)
        }

    /**
     * Records a payment. On a shared debt the payment is stamped with a remote
     * ID, the payer (always the borrowing side of the canonical record), and a
     * fresh timestamp so the sync engine pushes it to the other participant.
     */
    suspend fun addPayment(payment: DebtPaymentEntity): Long {
        val debt = debtDao.getById(payment.debtId)
        if (debt?.remoteId == null) return paymentDao.insert(payment)
        return paymentDao.insert(
            payment.copy(
                remoteId = UUID.randomUUID().toString(),
                payerId = borrowingSide(debt),
                updatedAt = clock()
            )
        )
    }

    /**
     * Deletes a payment. Local-only payments are removed outright; shared ones
     * are tombstoned so the deletion propagates as a normal sync write.
     */
    suspend fun deletePayment(payment: DebtPaymentEntity) {
        if (payment.remoteId == null) {
            paymentDao.delete(payment)
            return
        }
        val now = clock()
        paymentDao.update(payment.copy(deletedAt = now, updatedAt = now))
    }

    suspend fun deletePaymentById(id: Long) {
        val payment = paymentDao.getById(id) ?: return
        deletePayment(payment)
    }

    /** Payments are only exposed for debts visible to the current account. */
    fun observePayments(debtId: Long): Flow<List<DebtPaymentEntity>> =
        combine(paymentDao.observeForDebt(debtId), observeById(debtId)) { payments, debt ->
            if (debt == null) emptyList() else payments
        }

    /** Payments always come from the borrower: the other participant for LENT, the creator for BORROWED. */
    private fun borrowingSide(debt: DebtEntity): String? = when (debt.type) {
        DebtType.LENT -> debt.otherParticipantId
        DebtType.BORROWED -> debt.creatorId
    }

    private fun DebtWithPaid.withPerspective(uid: String?): DebtWithPaid =
        copy(debt = debt.copy(type = DebtPerspective.displayedType(debt, uid)))
}
