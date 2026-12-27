package com.expent.app.data.repository

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AccountScopeTest {

    @Test
    fun `observeVisible follows account switches`() = runBlocking {
        val uid = MutableStateFlow<String?>("alice")
        val scope = AccountScope(uid)
        val rows = MutableStateFlow(listOf("alice-row", "bob-row", "legacy-row"))
        val visible = scope.observeVisibleList(rows) { row, myUid ->
            myUid == null || row == "legacy-row" || row.startsWith(myUid)
        }

        assertEquals(listOf("alice-row", "legacy-row"), visible.first())
        uid.value = "bob"
        assertEquals(listOf("bob-row", "legacy-row"), visible.first())
        uid.value = null
        assertEquals(listOf("alice-row", "bob-row", "legacy-row"), visible.first())
    }

    @Test
    fun `observeVisible hides a single invisible row`() = runBlocking {
        val uid = MutableStateFlow<String?>("alice")
        val scope = AccountScope(uid)
        val row = MutableStateFlow<String?>("bob-row")
        val visible = scope.observeVisible(row) { value, myUid -> value.startsWith(myUid.orEmpty()) }

        assertNull(visible.first())
        uid.value = "bob"
        assertEquals("bob-row", visible.first())
    }

    @Test
    fun `currentUid reads the signed-in account`() = runBlocking {
        val uid = MutableStateFlow<String?>("alice")
        val scope = AccountScope(uid)
        assertEquals("alice", scope.currentUid())
        uid.value = null
        assertNull(scope.currentUid())
    }
}
