package com.expent.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.expent.app.data.local.dao.CategoryDao
import com.expent.app.data.local.dao.DebtDao
import com.expent.app.data.local.dao.DebtPaymentDao
import com.expent.app.data.local.dao.RecurringTemplateDao
import com.expent.app.data.local.dao.TransactionDao
import com.expent.app.data.local.dao.WalletDao
import com.expent.app.data.local.entity.CategoryEntity
import com.expent.app.data.local.entity.DebtEntity
import com.expent.app.data.local.entity.DebtPaymentEntity
import com.expent.app.data.local.entity.RecurringTemplateEntity
import com.expent.app.data.local.entity.TransactionEntity
import com.expent.app.data.local.entity.WalletEntity

@Database(
    entities = [
        TransactionEntity::class,
        CategoryEntity::class,
        DebtEntity::class,
        DebtPaymentEntity::class,
        RecurringTemplateEntity::class,
        WalletEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class ExpentDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun debtDao(): DebtDao
    abstract fun debtPaymentDao(): DebtPaymentDao
    abstract fun recurringTemplateDao(): RecurringTemplateDao
    abstract fun walletDao(): WalletDao
}

/** v1 -> v2: adds the optional monthly budget to categories. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE categories ADD COLUMN budgetCents INTEGER")
    }
}

/** v2 -> v3: adds recurring transaction templates. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `recurring_templates` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `amountCents` INTEGER NOT NULL,
                `type` TEXT NOT NULL,
                `categoryId` INTEGER,
                `note` TEXT,
                `frequency` TEXT NOT NULL,
                `dayOfMonth` INTEGER NOT NULL,
                `dayOfWeek` INTEGER NOT NULL,
                `nextDueEpochDay` INTEGER NOT NULL,
                `isActive` INTEGER NOT NULL,
                FOREIGN KEY(`categoryId`) REFERENCES `categories`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
            )
            """
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS index_recurring_templates_categoryId ON recurring_templates (categoryId)"
        )
    }
}

/**
 * v3 -> v4: adds the sync columns that let debts and payments travel between
 * accounts (see the mutual-debt milestone). Existing local debts keep their
 * defaults: not shared, open, never synced, alive.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE debts ADD COLUMN remoteId TEXT")
        db.execSQL("ALTER TABLE debts ADD COLUMN creatorId TEXT")
        db.execSQL("ALTER TABLE debts ADD COLUMN otherParticipantId TEXT")
        db.execSQL("ALTER TABLE debts ADD COLUMN status TEXT NOT NULL DEFAULT 'OPEN'")
        db.execSQL("ALTER TABLE debts ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE debts ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE debt_payments ADD COLUMN remoteId TEXT")
        db.execSQL("ALTER TABLE debt_payments ADD COLUMN payerId TEXT")
        db.execSQL("ALTER TABLE debt_payments ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v4 -> v5: adds the share code that lets a partner link a debt with a short
 * code instead of an account identifier. Nullable — existing local debts are
 * simply not shared yet.
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE debts ADD COLUMN shareCode TEXT")
    }
}

/**
 * v5 -> v6: tombstones for payments. Debts already carry `deletedAt` (from v4);
 * payments now do too, so soft-deleting a shared debt (and its payments)
 * propagates reliably to the other participant instead of racing a hard
 * delete. Existing payments stay alive with the default 0.
 */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE debt_payments ADD COLUMN deletedAt INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v6 -> v7: persisted push guards. `lastPushedUpdatedAt` records the row state
 * that was last written to Firestore, so the sync engine only re-pushes rows
 * that actually changed instead of every synced row on every launch (a big
 * write-quota saver). Existing rows default to 0 — dirty — and get pushed
 * once on the next sync, then settle.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE debts ADD COLUMN lastPushedUpdatedAt INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE debt_payments ADD COLUMN lastPushedUpdatedAt INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * v7 -> v8: transaction ownership. Rows carry the uid of the account that
 * created them so account switching on a shared device hides the other
 * account's spending. Nullable — pre-existing transactions stay visible to
 * everyone rather than vanishing for their original owner.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE transactions ADD COLUMN ownerId TEXT")
    }
}

/**
 * v8 -> v9: ownership for categories (and their budgets) and recurring
 * templates, so account switching on a shared device also hides the other
 * account's setup. Nullable — pre-existing rows (defaults, legacy categories
 * and templates) stay visible to everyone.
 */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE categories ADD COLUMN ownerId TEXT")
        db.execSQL("ALTER TABLE recurring_templates ADD COLUMN ownerId TEXT")
    }
}

/**
 * v9 -> v10: wallets. Creates the wallets table, adds walletId to transactions
 * (backfilled to a new default "Own Money" wallet), and inserts the default
 * wallet so existing data keeps working.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `wallets` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `type` TEXT NOT NULL,
                `colorArgb` INTEGER NOT NULL,
                `iconName` TEXT,
                `currencyCode` TEXT NOT NULL DEFAULT 'PHP',
                `isDefault` INTEGER NOT NULL DEFAULT 0,
                `createdAt` INTEGER NOT NULL,
                `ownerId` TEXT
            )
            """
        )
        db.execSQL("ALTER TABLE transactions ADD COLUMN walletId INTEGER")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_transactions_walletId ON transactions (walletId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_wallets_ownerId ON wallets (ownerId)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_wallets_isDefault ON wallets (isDefault)")

        // Insert the default "Own Money" wallet so existing transactions have
        // a wallet to belong to. type='OWN', isDefault=1, name='Own Money'.
        db.execSQL(
            """
            INSERT INTO wallets (name, type, colorArgb, currencyCode, isDefault, createdAt)
            VALUES ('Own Money', 'OWN', -16711936, 'PHP', 1, 0)
            """
        )
        // Backfill every transaction that lacks a wallet to the default wallet.
        db.execSQL(
            """
            UPDATE transactions SET walletId = 1 WHERE walletId IS NULL
            """
        )
    }
}
