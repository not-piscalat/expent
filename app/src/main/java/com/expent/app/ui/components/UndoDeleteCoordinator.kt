package com.expent.app.ui.components

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Commits a delete after its undo window has elapsed. The decision runs in a
 * scope that outlives any individual screen, so navigating away while the
 * snackbar is showing does not silently cancel the delete.
 */
object UndoDeleteCoordinator {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    fun schedule(
        snackbarHostState: SnackbarHostState,
        message: String,
        undoLabel: String,
        onCommit: suspend () -> Unit
    ) {
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undoLabel,
                duration = SnackbarDuration.Long
            )
            if (result != SnackbarResult.ActionPerformed) onCommit()
        }
    }
}
