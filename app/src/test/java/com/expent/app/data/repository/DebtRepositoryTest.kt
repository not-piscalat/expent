package com.expent.app.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.expent.app.data.local.ExpentDatabase
import com.expent.app.data.local.dao.DebtDao
import com.expent.app.data.local.dao.DebtPaymentDao
import com.expent.app.data.local.entity.DebtEntity
import com.expent.app.data.local.entity.DebtPaymentEntity
import com.expent.app.data.local.entity.DebtStatus
import com.expent.app.data.local.entity.DebtType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DebtRepositoryTest {

    private lateinit var db: ExpentDatabase
    private lateinit var debtDao: DebtDao
    private lateinit var paymentDao: DebtPaymentDao
    private lateinit var uid: MutableStateFlow<String?>
    private var now = 1_000L
    private lateinit var repository: DebtRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ExpentDatabase::class.java
        ).allowMainThreadQueries().build()
        debtDao = db.debtDao()
        paymentDao = db.debtPaymentDao()
        uid = MutableStateFlow("alice")
        repository = DebtRepository(debtDao, paymentDao, AccountScope(uid)) { now }
    }

    @After
    fun tearDown() = db.close()

    private fun debt(
        remoteId: String? = null,
        creatorId: String? = "alice",
        otherParticipantId: String? = null,
        shareCode: String? = null
    ) = DebtEntity(
        title = "Lunch",
        personName = "Bob",
        type = DebtType.LENT,
        amountCents = 1_000,
        note = null,
        dueTimestamp = null,
        createdAt = 500L,
        remoteId = remoteId,
        creatorId = creatorId,
        otherParticipantId = otherParticipantId,
        shareCode = shareCode,
        status = DebtStatus.OPEN,
        updatedAt = 500L,
        deletedAt = 0L,
        lastPushedUpdatedAt = 0L
    )

    @Test
    fun `sharing a local debt stamps remote identity, creator, code and clock time`() = runBlocking {
        val id = debtDao.insert(debt(creatorId = null))
        now = 9_000L

        val result = repository.shareDebt(id)

        assertTrue(result is ShareDebtResult.Ready)
        val code = (result as ShareDebtResult.Ready).code
        assertEquals(6, code.length)
        val stored = debtDao.getById(id)!!
        assertTrue(stored.remoteId != null)
        assertEquals("alice", stored.creatorId)
        assertEquals(code, stored.shareCode)
        assertEquals(9_000L, stored.updatedAt)
    }

    @Test
    fun `sharing a debt that already has a remote id keeps it and mints a code`() = runBlocking {
        val id = debtDao.insert(debt(remoteId = "doc-1", shareCode = null))
        now = 12_000L

        val result = repository.shareDebt(id)

        assertTrue(result is ShareDebtResult.Ready)
        val stored = debtDao.getById(id)!!
        assertEquals("doc-1", stored.remoteId)
        assertEquals((result as ShareDebtResult.Ready).code, stored.shareCode)
        assertEquals(12_000L, stored.updatedAt)
    }

    @Test
    fun `sharing while signed out fails without changing the debt`() = runBlocking {
        uid.value = null
        val id = debtDao.insert(debt(creatorId = null))

        assertEquals(ShareDebtResult.NotSignedIn, repository.shareDebt(id))

        val stored = debtDao.getById(id)!!
        assertNull(stored.remoteId)
        assertNull(stored.shareCode)
    }

    @Test
    fun `observePayments hides payments when the debt belongs to another account`() = runBlocking {
        val debtId = debtDao.insert(debt(creatorId = "alice", otherParticipantId = "bob"))
        paymentDao.insert(
            DebtPaymentEntity(
                debtId = debtId,
                amountCents = 250,
                timestamp = 1L,
                note = null,
                remoteId = null,
                payerId = null,
                updatedAt = 0L,
                deletedAt = 0L,
                lastPushedUpdatedAt = 0L
            )
        )
        assertEquals(1, repository.observePayments(debtId).first().size)

        uid.value = "carol"
        assertTrue(repository.observePayments(debtId).first().isEmpty())
    }

    @Test
    fun `deleting a shared debt tombstones it and its shared payments`() = runBlocking {
        val debtId = debtDao.insert(debt(remoteId = "doc-1"))
        paymentDao.insert(
            DebtPaymentEntity(
                debtId = debtId,
                amountCents = 250,
                timestamp = 1L,
                note = null,
                remoteId = "pay-1",
                payerId = "bob",
                updatedAt = 100L,
                deletedAt = 0L,
                lastPushedUpdatedAt = 100L
            )
        )
        now = 42_000L

        repository.deleteDebt(debtDao.getById(debtId)!!)

        val storedDebt = debtDao.getById(debtId)!!
        assertEquals(42_000L, storedDebt.deletedAt)
        assertEquals(42_000L, storedDebt.updatedAt)
        val storedPayment = paymentDao.getByDebtId(debtId).single()
        assertEquals(42_000L, storedPayment.deletedAt)
        assertEquals(42_000L, storedPayment.updatedAt)
        assertNotEquals(0L, storedPayment.lastPushedUpdatedAt)
    }
}
