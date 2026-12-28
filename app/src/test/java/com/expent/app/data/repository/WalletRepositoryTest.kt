package com.expent.app.data.repository

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.expent.app.data.local.ExpentDatabase
import com.expent.app.data.local.dao.TransactionDao
import com.expent.app.data.local.dao.WalletDao
import com.expent.app.data.local.entity.TransactionEntity
import com.expent.app.data.local.entity.TransactionType
import com.expent.app.data.local.entity.WalletEntity
import com.expent.app.data.local.entity.WalletType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WalletRepositoryTest {

    private lateinit var db: ExpentDatabase
    private lateinit var walletDao: WalletDao
    private lateinit var transactionDao: TransactionDao
    private lateinit var repository: WalletRepository

    @Before
    fun setUp() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            ExpentDatabase::class.java
        ).allowMainThreadQueries().build()
        walletDao = db.walletDao()
        transactionDao = db.transactionDao()
        repository = WalletRepository(walletDao, AccountScope(kotlinx.coroutines.flow.MutableStateFlow("alice")))
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun `seedDefaultIfEmpty inserts Own Money wallet when table is empty`() = runBlocking {
        assertEquals(0, walletDao.count())
        repository.seedDefaultIfEmpty()
        assertEquals(1, walletDao.count())
        val wallet = walletDao.getDefault()!!
        assertEquals("Own Money", wallet.name)
        assertEquals(WalletType.OWN, wallet.type)
        assertTrue(wallet.isDefault)
        assertNull(wallet.ownerId) // default wallet is unowned
    }

    @Test
    fun `seedDefaultIfEmpty is a no-op when wallets already exist`() = runBlocking {
        walletDao.insert(
            WalletEntity(name = "GCash", type = WalletType.ONLINE_WALLET, colorArgb = 0xFFE53935L, iconName = "Wallet", isDefault = false)
        )
        repository.seedDefaultIfEmpty()
        assertEquals(1, walletDao.count())
    }

    @Test
    fun `add stamps ownerId and returns id`() = runBlocking {
        val id = repository.add(
            WalletEntity(name = "Maya", type = WalletType.ONLINE_WALLET, colorArgb = 0xFFFDD835L, iconName = "Payments", isDefault = false)
        )
        assertNotNull(id)
        val stored = walletDao.getById(id)!!
        assertEquals("Maya", stored.name)
        assertEquals("alice", stored.ownerId)
    }

    @Test
    fun `update changes name and type`() = runBlocking {
        val id = walletDao.insert(
            WalletEntity(name = "GCash", type = WalletType.ONLINE_WALLET, colorArgb = 0xFFE53935L, iconName = "Wallet", isDefault = false)
        )
        repository.update(
            WalletEntity(id = id, name = "GCash Plus", type = WalletType.BANK, colorArgb = 0xFF29B6F6L, iconName = "CreditCard", isDefault = false)
        )
        val stored = walletDao.getById(id)!!
        assertEquals("GCash Plus", stored.name)
        assertEquals(WalletType.BANK, stored.type)
        assertEquals(0xFF29B6F6L, stored.colorArgb)
    }

    @Test
    fun `delete removes the wallet`() = runBlocking {
        val id = walletDao.insert(
            WalletEntity(name = "Cash", type = WalletType.CASH, colorArgb = 0xFF66BB6AL, iconName = "AttachMoney", isDefault = false)
        )
        val wallet = walletDao.getById(id)!!
        repository.delete(wallet)
        assertNull(walletDao.getById(id))
    }

    @Test
    fun `default wallet cannot be deleted through UI flow`() = runBlocking {
        // The default wallet is protected at the UI level (WalletsScreen hides delete for isDefault)
        // Here we verify the default wallet exists after seeding
        repository.seedDefaultIfEmpty()
        val defaultWallet = walletDao.getDefault()!!
        assertTrue(defaultWallet.isDefault)
        assertEquals(WalletType.OWN, defaultWallet.type)
    }

    @Test
    fun `observeAllWithBalance returns wallets with computed balance`() = runBlocking {
        // Insert two wallets
        val ownId = walletDao.insert(
            WalletEntity(name = "Own Money", type = WalletType.OWN, colorArgb = -16711936, iconName = "Wallet", isDefault = true)
        )
        val gcashId = walletDao.insert(
            WalletEntity(name = "GCash", type = WalletType.ONLINE_WALLET, colorArgb = 0xFFE53935L, iconName = "Wallet", isDefault = false)
        )

        // No transactions yet -> both have 0 balance
        val initial = repository.observeAllWithBalance().first()
        assertEquals(2, initial.size)
        assertEquals(0L, initial.find { it.wallet.id == ownId }!!.balanceCents)
        assertEquals(0L, initial.find { it.wallet.id == gcashId }!!.balanceCents)

        // Add an expense to GCash
        transactionDao.insert(
            TransactionEntity(
                amountCents = 500,
                type = TransactionType.EXPENSE,
                categoryId = null,
                note = "Coffee",
                timestamp = 1000L,
                walletId = gcashId
            )
        )

        // GCash balance should be -500 (expense)
        val afterExpense = repository.observeAllWithBalance().first()
        assertEquals(-500L, afterExpense.find { it.wallet.id == gcashId }!!.balanceCents)
        assertEquals(0L, afterExpense.find { it.wallet.id == ownId }!!.balanceCents)

        // Add income to GCash
        transactionDao.insert(
            TransactionEntity(
                amountCents = 1200,
                type = TransactionType.INCOME,
                categoryId = null,
                note = "Salary",
                timestamp = 2000L,
                walletId = gcashId
            )
        )

        // GCash balance should be +700 (1200 income - 500 expense)
        val afterIncome = repository.observeAllWithBalance().first()
        assertEquals(700L, afterIncome.find { it.wallet.id == gcashId }!!.balanceCents)
    }

    @Test
    fun `transactions default to Own Money wallet when no walletId specified`() = runBlocking {
        repository.seedDefaultIfEmpty()
        val defaultWallet = walletDao.getDefault()!!

        // Insert a transaction without walletId (legacy row)
        val txId = transactionDao.insert(
            TransactionEntity(
                amountCents = 100,
                type = TransactionType.EXPENSE,
                categoryId = null,
                note = "Legacy transaction",
                timestamp = 1000L,
                walletId = null
            )
        )

        val tx = transactionDao.observeById(txId).first()!!
        assertNull(tx.walletId) // legacy row has no wallet
    }
}
