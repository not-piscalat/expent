package com.expent.app.data.local.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.expent.app.data.local.entity.WalletEntity
import kotlinx.coroutines.flow.Flow

/** A wallet joined with its computed balance (income minus expense, cents). */
data class WalletWithBalance(
    @Embedded val wallet: WalletEntity,
    @ColumnInfo(name = "balanceCents") val balanceCents: Long
)

@Dao
interface WalletDao {

    @Insert
    suspend fun insert(wallet: WalletEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(wallets: List<WalletEntity>)

    @Update
    suspend fun update(wallet: WalletEntity)

    @Delete
    suspend fun delete(wallet: WalletEntity)

    @Query("SELECT * FROM wallets WHERE id = :id")
    suspend fun getById(id: Long): WalletEntity?

    @Query("SELECT * FROM wallets WHERE isDefault = 1 LIMIT 1")
    suspend fun getDefault(): WalletEntity?

    @Query("SELECT COUNT(*) FROM wallets")
    suspend fun count(): Int

    @Query("SELECT * FROM wallets ORDER BY isDefault DESC, name")
    suspend fun getAll(): List<WalletEntity>

    /**
     * All wallets with their computed balance (sum of income minus expense
     * transactions assigned to each wallet). Wallets with no transactions
     * report a balance of 0.
     */
    @Query(
        """
        SELECT w.*,
               COALESCE((
                   SELECT SUM(
                       CASE t.type
                           WHEN 'INCOME' THEN t.amountCents
                           WHEN 'EXPENSE' THEN -t.amountCents
                       END
                   )
                   FROM transactions t
                   WHERE t.walletId = w.id
               ), 0) AS balanceCents
        FROM wallets w
        ORDER BY w.isDefault DESC, w.name
        """
    )
    fun observeAllWithBalance(): Flow<List<WalletWithBalance>>

    @Query("SELECT * FROM wallets WHERE id = :id")
    fun observeById(id: Long): Flow<WalletEntity?>

    @Query("DELETE FROM wallets")
    suspend fun clearAll()
}
