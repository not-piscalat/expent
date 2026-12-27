package com.expent.app.data.repository

import com.expent.app.core.visibleTo
import com.expent.app.data.local.dao.RecurringTemplateDao
import com.expent.app.data.local.entity.RecurringTemplateEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecurringRepository @Inject constructor(
    private val dao: RecurringTemplateDao,
    private val accountScope: AccountScope
) {

    /** The signed-in user's templates (their own, plus pre-ownership rows). */
    fun observeAll(): Flow<List<RecurringTemplateEntity>> =
        accountScope.observeVisibleList(dao.observeAll()) { it, uid -> it.visibleTo(uid) }

    suspend fun getById(id: Long): RecurringTemplateEntity? {
        val template = dao.getById(id) ?: return null
        return template.takeIf { it.visibleTo(accountScope.currentUid()) }
    }

    /** Inserts when [template.id] is 0, otherwise updates in place. New
     *  templates are stamped with the signed-in user as their owner. */
    suspend fun upsert(template: RecurringTemplateEntity) {
        if (template.id == 0L) {
            dao.insert(accountScope.currentUid()?.let { template.copy(ownerId = it) } ?: template)
        } else {
            dao.update(template)
        }
    }

    suspend fun delete(template: RecurringTemplateEntity) = dao.delete(template)
}
