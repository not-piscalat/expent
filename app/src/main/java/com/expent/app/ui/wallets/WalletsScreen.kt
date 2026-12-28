package com.expent.app.ui.wallets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expent.app.R
import com.expent.app.data.local.dao.WalletWithBalance
import com.expent.app.ui.components.CategoryAvatar
import com.expent.app.ui.components.EmptyState
import com.expent.app.ui.components.ExpentFab
import com.expent.app.ui.components.UndoDeleteConfirmDialog
import com.expent.app.ui.components.rememberUndoDelete
import com.expent.app.ui.theme.formatMoney

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletsScreen(
    onBack: () -> Unit,
    onAddWallet: () -> Unit,
    onEditWallet: (Long) -> Unit,
    viewModel: WalletsViewModel = hiltViewModel()
) {
    val wallets by viewModel.wallets.collectAsStateWithLifecycle()
    val deletedMessage = stringResource(R.string.deleted_wallet)
    val undoLabel = stringResource(R.string.undo)
    val undoDelete = rememberUndoDelete<WalletWithBalance>(
        deletedMessage = deletedMessage,
        undoLabel = undoLabel,
        onCommit = { viewModel.delete(it.wallet) }
    )

    // Always show all wallets; the default wallet is protected from deletion
    val visible = wallets

    Scaffold(
        snackbarHost = { SnackbarHost(undoDelete.snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.wallets)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            ExpentFab(
                onClick = onAddWallet,
                contentDescription = stringResource(R.string.add_wallet)
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (visible.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    EmptyState(
                        icon = Icons.Filled.Add,
                        title = stringResource(R.string.wallets_empty_title),
                        body = stringResource(R.string.wallets_empty_body),
                        modifier = Modifier.padding(32.dp)
                    )
                }
            } else {
                LazyColumn {
                    items(visible, key = { it.wallet.id }) { item ->
                        Column {
                            ListItem(
                                headlineContent = {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = item.wallet.name,
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = formatMoney(item.balanceCents),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                },
                                leadingContent = {
                                    CategoryAvatar(
                                        iconName = item.wallet.iconName,
                                        colorArgb = item.wallet.colorArgb
                                    )
                                },
                                trailingContent = {
                                    if (!item.wallet.isDefault) {
                                        IconButton(
                                            onClick = { undoDelete.requestDelete(item) }
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = stringResource(R.string.delete),
                                                tint = MaterialTheme.colorScheme.outline
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (item.wallet.isDefault) Modifier
                                        else Modifier.clickable(onClick = { onEditWallet(item.wallet.id) })
                                    )
                            )
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant
                            )
                        }
                    }
                }
            }
        }
    }

    UndoDeleteConfirmDialog(
        state = undoDelete,
        title = stringResource(R.string.delete_wallet_title),
        body = stringResource(R.string.delete_wallet_body),
        deleteLabel = stringResource(R.string.delete),
        cancelLabel = stringResource(R.string.cancel)
    )
}
