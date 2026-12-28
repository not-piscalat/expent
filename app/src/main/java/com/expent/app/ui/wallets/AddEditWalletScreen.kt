package com.expent.app.ui.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expent.app.R
import com.expent.app.data.local.entity.WalletType
import com.expent.app.ui.components.CategoryColors
import com.expent.app.ui.components.CategoryIcons
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditWalletScreen(
    onCancel: () -> Unit,
    onDone: () -> Unit,
    viewModel: AddEditWalletViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle(false)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(if (state.isEditing) R.string.wallet_saved else R.string.wallet_saved)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(if (state.isEditing) R.string.edit_wallet else R.string.add_wallet)) },
                navigationIcon = {
                    IconButton(onClick = onCancel, enabled = !isSaving) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back)
                        )
                    }
                },
                actions = {}
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text(stringResource(R.string.wallet_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            )

            Text(
                text = stringResource(R.string.wallet_type_label),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth()
            )
            WalletTypeSelector(
                selected = state.type,
                onTypeSelected = { viewModel.setType(it) },
                enabled = !isSaving
            )

            Text(
                text = stringResource(R.string.choose_icon),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth()
            )
            IconPicker(
                selected = state.iconName,
                onIconSelected = { viewModel.selectIcon(it) },
                enabled = !isSaving
            )

            Text(
                text = stringResource(R.string.choose_color),
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.fillMaxWidth()
            )
            ColorPicker(
                selected = state.colorArgb,
                onColorSelected = { viewModel.selectColor(it) },
                enabled = !isSaving
            )

            Button(
                onClick = {
                    scope.launch {
                        val saved = viewModel.save()
                        if (saved) {
                            snackbarHostState.showSnackbar(savedMessage)
                            onDone()
                        }
                    }
                },
                enabled = state.canSave && !isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp))
                } else {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

/** Wallet type selector — radio list, easier to tap than segmented buttons on mobile. */
@Composable
private fun WalletTypeSelector(
    selected: WalletType,
    onTypeSelected: (WalletType) -> Unit,
    enabled: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        WalletType.entries.forEachIndexed { _, walletType ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { if (enabled) onTypeSelected(walletType) },
                        enabled = enabled
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(
                    selected = selected == walletType,
                    onClick = { if (enabled) onTypeSelected(walletType) },
                    enabled = enabled
                )
                Text(
                    text = stringResource(walletTypeLabel(walletType)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

/** Icon picker — grid-like rows of tappable icons with labels. */
@Composable
private fun IconPicker(
    selected: String?,
    onIconSelected: (String) -> Unit,
    enabled: Boolean = true
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        CategoryIcons.all.forEachIndexed { _, pair ->
            val name = pair.first
            val icon = pair.second
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { if (enabled) onIconSelected(name) },
                        enabled = enabled
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .border(
                            if (selected == name) 2.dp else 0.dp,
                            MaterialTheme.colorScheme.primary,
                            CircleShape
                        )
                        .background(
                            if (selected == name) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else Color.Transparent
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = name,
                        tint = if (selected == name) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

/** Color picker — horizontal row of color swatches. */
@Composable
private fun ColorPicker(
    selected: Long,
    onColorSelected: (Long) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryColors.palette.forEachIndexed { _, colorArgb ->
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(colorArgb))
                    .border(
                        if (selected == colorArgb) 3.dp else 0.dp,
                        MaterialTheme.colorScheme.primary,
                        CircleShape
                    )
                    .clickable(
                        interactionSource = null,
                        indication = null,
                        onClick = { if (enabled) onColorSelected(colorArgb) },
                        enabled = enabled
                    ),
                contentAlignment = Alignment.Center
            ) {
            }
        }
    }
}

private fun walletTypeLabel(type: WalletType): Int = when (type) {
    WalletType.OWN -> R.string.wallet_type_own
    WalletType.BANK -> R.string.wallet_type_bank
    WalletType.ONLINE_WALLET -> R.string.wallet_type_online_wallet
    WalletType.CASH -> R.string.wallet_type_cash
    WalletType.ENVELOPE -> R.string.wallet_type_envelope
}
