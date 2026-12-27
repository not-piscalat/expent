package com.expent.app.data.repository

import com.expent.app.core.visibleTo
import com.expent.app.data.local.dao.WalletDao
import com.expent.app.data.local.dao.WalletWithBalance
import com.expent.app.data.local.entity.WalletEntity
import com.expent.app.data.local.entity.WalletType
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class WalletRepository @Inject constructor(
    private val dao: WalletDao,
    private val accountScope: AccountScope
) {

    /** All wallets visible to the signed-in user, each with its computed balance. */
    fun observeAllWithBalance(): Flow<List<WalletWithBalance>> =
        accountScope.observeVisibleList(dao.observeAllWithBalance()) { item, uid ->
            item.wallet.visibleTo(uid)
        }

    fun observeById(id: Long): Flow<WalletEntity?> =
        accountScope.observeVisible(dao.observeById(id)) { wallet, uid -> wallet.visibleTo(uid) }

    suspend fun getById(id: Long): WalletEntity? {
        val wallet = dao.getById(id) ?: return null
        return wallet.takeIf { it.visibleTo(accountScope.currentUid()) }
    }

    suspend fun getDefault(): WalletEntity? = dao.getDefault()

    /** Creates a wallet stamped with the signed-in user as its owner. */
    suspend fun add(wallet: WalletEntity): Long =
        dao.insert(accountScope.currentUid()?.let { wallet.copy(ownerId = it) } ?: wallet)

    suspend fun update(wallet: WalletEntity) = dao.update(wallet)

    suspend fun delete(wallet: WalletEntity) = dao.delete(wallet)

    /**
     * Seeds the default "Own Money" wallet on first launch; safe to call
     * repeatedly. The default wallet stays unowned so it remains available to
     * every account on a shared device; user-created wallets are stamped by [add].
     */
    suspend fun seedDefaultIfEmpty() {
        if (dao.count() > 0) return
        dao.insert(
            WalletEntity(
                name = "Own Money",
                type = WalletType.OWN,
                colorArgb = -16711936, // violet
                iconName = "Wallet",
                currencyCode = "PHP",
                isDefault = true
            )
        )
    }
}
