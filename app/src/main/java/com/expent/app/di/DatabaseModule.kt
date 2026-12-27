package com.expent.app.di

import android.content.Context
import androidx.room.Room
import com.expent.app.data.local.ExpentDatabase
import com.expent.app.data.local.MIGRATION_1_2
import com.expent.app.data.local.MIGRATION_2_3
import com.expent.app.data.local.MIGRATION_3_4
import com.expent.app.data.local.MIGRATION_4_5
import com.expent.app.data.local.MIGRATION_5_6
import com.expent.app.data.local.MIGRATION_6_7
import com.expent.app.data.local.MIGRATION_7_8
import com.expent.app.data.local.MIGRATION_8_9
import com.expent.app.data.local.MIGRATION_9_10
import com.expent.app.data.local.dao.CategoryDao
import com.expent.app.data.local.dao.DebtDao
import com.expent.app.data.local.dao.DebtPaymentDao
import com.expent.app.data.local.dao.RecurringTemplateDao
import com.expent.app.data.local.dao.TransactionDao
import com.expent.app.data.local.dao.WalletDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): ExpentDatabase =
        Room.databaseBuilder(context, ExpentDatabase::class.java, "expent.db")
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10)
            .build()

    @Provides
    fun provideTransactionDao(db: ExpentDatabase): TransactionDao = db.transactionDao()

    @Provides
    fun provideCategoryDao(db: ExpentDatabase): CategoryDao = db.categoryDao()

    @Provides
    fun provideDebtDao(db: ExpentDatabase): DebtDao = db.debtDao()

    @Provides
    fun provideDebtPaymentDao(db: ExpentDatabase): DebtPaymentDao = db.debtPaymentDao()

    @Provides
    fun provideRecurringTemplateDao(db: ExpentDatabase): RecurringTemplateDao = db.recurringTemplateDao()

    @Provides
    fun provideWalletDao(db: ExpentDatabase): WalletDao = db.walletDao()
}
