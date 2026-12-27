package com.expent.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

/**
 * A single money movement — an expense or an income ("money log").
 *
 * Amounts are stored as integer minor units (cents) to avoid floating point drift.
 */
@Serializable
enum class TransactionType { EXPENSE, INCOME }

@Serializable
@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("categoryId"), Index("timestamp"), Index("walletId")]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountCents: Long,
    val type: TransactionType,
    val categoryId: Long?,
    val note: String?,
    val timestamp: Long,
    val createdAt: Long = System.currentTimeMillis(),
    /**
     * The wallet this transaction belongs to. Null means it uses the default
     * wallet ("Own Money"); set on migration for all pre-existing rows.
     */
    val walletId: Long? = null,
    /**
     * The uid of the account that owns this transaction, stamped at creation
     * so a different account on the same device never sees it. Null on rows
     * created before ownership was tracked (they stay visible to everyone).
     */
    val ownerId: String? = null
)
