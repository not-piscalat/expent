package com.expent.app.ui.components

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UndoDeleteCoordinatorTest {

    private fun awaitSnackbar(host: SnackbarHostState) = runBlocking {
        repeat(100) {
            if (host.currentSnackbarData != null) return@runBlocking
            delay(10)
        }
        error("snackbar was never shown")
    }

    @Test
    fun `commits the delete when the snackbar is dismissed`() = runBlocking {
        val host = SnackbarHostState()
        val commits = mutableListOf<String>()

        UndoDeleteCoordinator.schedule(host, "Deleted", "Undo") { commits += "deleted" }
        awaitSnackbar(host)
        host.currentSnackbarData?.dismiss()

        waitUntil { commits.size == 1 }
        assertEquals(listOf("deleted"), commits)
    }

    @Test
    fun `does not commit when the user undoes`() = runBlocking {
        val host = SnackbarHostState()
        val commits = mutableListOf<String>()

        UndoDeleteCoordinator.schedule(host, "Deleted", "Undo") { commits += "deleted" }
        awaitSnackbar(host)
        host.currentSnackbarData?.performAction()

        delay(100)
        assertTrue(commits.isEmpty())
    }

    @Test
    fun `commits a scheduled delete even if the presenting scope is cancelled`() = runBlocking {
        val host = SnackbarHostState()
        val commits = mutableListOf<String>()
        val presentingScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        presentingScope.launch {
            UndoDeleteCoordinator.schedule(host, "Deleted", "Undo") { commits += "deleted" }
        }
        presentingScope.cancel()
        awaitSnackbar(host)
        host.currentSnackbarData?.dismiss()

        waitUntil { commits.size == 1 }
        assertEquals(listOf("deleted"), commits)
    }

    private suspend fun waitUntil(condition: () -> Boolean) {
        repeat(100) {
            if (condition()) return
            delay(10)
        }
        error("condition never became true")
    }
}
