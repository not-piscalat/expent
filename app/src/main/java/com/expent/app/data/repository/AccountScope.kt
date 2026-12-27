package com.expent.app.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The signed-in account's effect on local rows. Every repository and the
 * recurring engine cross this seam instead of combining auth state with their
 * own queries, so per-account visibility and stamping have one home.
 *
 * The [userUid] flow is the app's real auth seam: it has a Firebase adapter in
 * production and a plain state flow in tests.
 */
@Singleton
class AccountScope @Inject constructor(
    private val userUid: Flow<String?>
) {

    /** Keeps only rows visible to whoever is currently signed in. */
    fun <T> observeVisibleList(
        source: Flow<List<T>>,
        isVisible: (T, String?) -> Boolean
    ): Flow<List<T>> = combine(source, userUid) { items, uid ->
        items.filter { isVisible(it, uid) }
    }

    fun <T> observeVisible(
        source: Flow<T?>,
        isVisible: (T, String?) -> Boolean
    ): Flow<T?> = combine(source, userUid) { item, uid ->
        item?.takeIf { isVisible(it, uid) }
    }

    /** Emits the signed-in uid (or null when signed out) on every account change. */
    val uid: Flow<String?> = userUid

    /** The uid to stamp on newly created rows, or null in single-user mode. */
    suspend fun currentUid(): String? = userUid.first()
}
