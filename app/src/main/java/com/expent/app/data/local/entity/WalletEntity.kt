package com.expent.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A wallet holds money of a particular kind: own money (the default), a bank
 * account, an online wallet (GCash, Maya), physical cash, or a budget envelope
 * (house budget, grocery budget, etc.).
 *
 * Balance is not stored — it is derived from the transactions assigned to this
 * wallet by [WalletDao.observeAllWithBalance], so it can never drift out of sync.
 */
@Serializable
@Entity(
    tableName = "wallets",
    indices = [Index("ownerId"), Index("isDefault")]
)
data class WalletEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: WalletType,
    val colorArgb: Long,
    val iconName: String?,
    val currencyCode: String = "PHP",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * The uid of the account that owns this wallet, so a different account on
     * the same device never sees it. Null means visible to everyone (the default
     * "Own Money" wallet stays available to every account).
     */
    val ownerId: String? = null
)
