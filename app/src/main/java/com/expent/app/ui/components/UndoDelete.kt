package com.expent.app.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/**
 * One screen's delete flow: confirm the deletion, then commit it after the
 * undo window via [UndoDeleteCoordinator]. The snackbar host is owned here so
 * screens have a single place to attach confirmation and undo messaging.
 */
class UndoDeleteState<T> internal constructor(
    val snackbarHostState: SnackbarHostState,
    private val deletedMessage: String,
    private val undoLabel: String,
    private val onCommit: suspend (T) -> Unit
) {
    var pendingConfirm by mutableStateOf<T?>(null)
        private set

    fun requestDelete(item: T) {
        pendingConfirm = item
    }

    fun cancelConfirm() {
        pendingConfirm = null
    }

    fun confirmDelete() {
        val item = pendingConfirm ?: return
        pendingConfirm = null
        schedule(item)
    }

    /** Shows the undo prompt without a confirmation dialog. */
    fun schedule(item: T) {
        UndoDeleteCoordinator.schedule(snackbarHostState, deletedMessage, undoLabel) {
            onCommit(item)
        }
    }
}

@Composable
fun <T> rememberUndoDelete(
    deletedMessage: String,
    undoLabel: String,
    onCommit: suspend (T) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
): UndoDeleteState<T> = remember(deletedMessage, undoLabel, onCommit, snackbarHostState) {
    UndoDeleteState(snackbarHostState, deletedMessage, undoLabel, onCommit)
}

@Composable
fun <T> UndoDeleteConfirmDialog(
    state: UndoDeleteState<T>,
    title: String,
    body: String,
    deleteLabel: String,
    cancelLabel: String
) {
    val pending = state.pendingConfirm ?: return
    AlertDialog(
        onDismissRequest = state::cancelConfirm,
        title = { Text(title) },
        text = { Text(body) },
        confirmButton = {
            TextButton(onClick = state::confirmDelete) { Text(deleteLabel) }
        },
        dismissButton = {
            TextButton(onClick = state::cancelConfirm) { Text(cancelLabel) }
        }
    )
}
