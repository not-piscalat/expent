package com.expent.app.ui.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
                        WalletRow(
                            wallet = item.wallet,
                            balanceCents = item.balanceCents,
                            isDefault = item.wallet.isDefault,
                            onEdit = { if (!item.wallet.isDefault) onEditWallet(item.wallet.id) },
                            onDelete = { if (!item.wallet.isDefault) undoDelete.requestDelete(item) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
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

/** A wallet row — color dot, name, balance, default badge, edit/delete actions. */
@Composable
private fun WalletRow(
    wallet: com.expent.app.data.local.entity.WalletEntity,
    balanceCents: Long,
    isDefault: Boolean,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val walletColor = Color(wallet.colorArgb)

    Row(
        modifier = modifier
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = { onEdit?.invoke() },
                enabled = onEdit != null
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Leading: color dot + default badge overlay
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(walletColor)
        ) {
            if (isDefault) {
                Text(
                    text = "D",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    ),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
        }

        Spacer(Modifier.width(16.dp))

        // Middle: name + balance
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = wallet.name,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatMoney(balanceCents),
                    style = MaterialTheme.typography.titleMedium,
                    color = when {
                        balanceCents > 0 -> MaterialTheme.colorScheme.primary
                        balanceCents < 0 -> MaterialTheme.colorScheme.error
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                if (isDefault) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.wallet_default),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Trailing actions
        if (onDelete != null) {
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = stringResource(R.string.delete),
                    tint = MaterialTheme.colorScheme.outline
                )
            }
        } else if (onEdit != null) {
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = stringResource(R.string.edit),
                    tint = MaterialTheme.colorScheme.outlineVariant
                )
            }
        }
    }
}
