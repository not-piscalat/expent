package com.expent.app.data.repository

import com.expent.app.core.visibleTo
import com.expent.app.data.local.dao.CategoryDao
import com.expent.app.data.local.entity.CategoryEntity
import com.expent.app.data.local.entity.TransactionType
import com.expent.app.data.seed.DefaultCategories
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class CategoryRepository @Inject constructor(
    private val dao: CategoryDao,
    private val accountScope: AccountScope
) {

    /** The signed-in user's categories (their own, plus pre-ownership rows). */
    fun observeAll(): Flow<List<CategoryEntity>> =
        accountScope.observeVisibleList(dao.observeAll()) { it, uid -> it.visibleTo(uid) }

    fun observeByType(type: TransactionType): Flow<List<CategoryEntity>> =
        accountScope.observeVisibleList(dao.observeByType(type)) { it, uid -> it.visibleTo(uid) }

    suspend fun getById(id: Long): CategoryEntity? {
        val category = dao.getById(id) ?: return null
        return category.takeIf { it.visibleTo(accountScope.currentUid()) }
    }

    /** Creates a category stamped with the signed-in user as its owner. */
    suspend fun add(category: CategoryEntity): Long =
        dao.insert(accountScope.currentUid()?.let { category.copy(ownerId = it) } ?: category)

    suspend fun update(category: CategoryEntity) = dao.update(category)

    suspend fun delete(category: CategoryEntity) = dao.delete(category)

    /**
     * Seeds the default categories on first launch; safe to call repeatedly.
     * Defaults stay unowned so they remain available to every account on a
     * shared device; user-created categories are stamped by [add].
     */
    suspend fun seedDefaultsIfEmpty() {
        if (dao.count() > 0) return
        dao.insertAll(DefaultCategories.all)
    }
}
