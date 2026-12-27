package com.expent.app.data.repository

import com.expent.app.core.visibleTo
import com.expent.app.data.local.dao.TransactionDao
import com.expent.app.data.local.dao.TransactionWithCategory
import com.expent.app.data.local.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class TransactionRepository @Inject constructor(
    private val dao: TransactionDao,
    private val accountScope: AccountScope
) {

    /**
     * Creates a transaction stamped with the signed-in user as its owner, so a
     * different account on the same device never sees it. Created while signed
     * out the transaction stays unowned (visible to everyone, like legacy rows).
     */
    suspend fun add(transaction: TransactionEntity): Long =
        dao.insert(accountScope.currentUid()?.let { transaction.copy(ownerId = it) } ?: transaction)

    suspend fun update(transaction: TransactionEntity) = dao.update(transaction)

    suspend fun delete(transaction: TransactionEntity) = dao.delete(transaction)

    fun observeById(id: Long): Flow<TransactionEntity?> =
        accountScope.observeVisible(dao.observeById(id)) { tx, uid -> tx.visibleTo(uid) }

    /** Transactions the signed-in user may see (their own, plus pre-ownership rows). */
    fun observeAllWithCategory(): Flow<List<TransactionWithCategory>> =
        accountScope.observeVisibleList(dao.observeAllWithCategory()) { item, uid ->
            item.transaction.visibleTo(uid)
        }

    fun observeBetweenWithCategory(
        startInclusive: Long,
        endExclusive: Long
    ): Flow<List<TransactionWithCategory>> =
        accountScope.observeVisibleList(
            dao.observeBetweenWithCategory(startInclusive, endExclusive)
        ) { item, uid -> item.transaction.visibleTo(uid) }

    /** Transactions for one wallet in a date range; null walletId shows all wallets. */
    fun observeBetweenWithCategory(
        walletId: Long?,
        startInclusive: Long,
        endExclusive: Long
    ): Flow<List<TransactionWithCategory>> =
        accountScope.observeVisibleList(
            if (walletId == null) {
                dao.observeBetweenWithCategory(startInclusive, endExclusive)
            } else {
                dao.observeBetweenWithCategoryByWallet(walletId, startInclusive, endExclusive)
            }
        ) { item, uid -> item.transaction.visibleTo(uid) }
}
