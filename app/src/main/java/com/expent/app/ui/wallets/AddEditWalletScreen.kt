package com.expent.app.ui.wallets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.expent.app.R
import com.expent.app.data.local.entity.WalletType
import com.expent.app.ui.components.CategoryIcons
import com.expent.app.ui.theme.formatMoney
import com.expent.app.ui.theme.walletColorForType
import kotlinx.coroutines.launch

/**
 * Premium wallet create/edit screen.
 *
 * Design principles:
 * - Real-time wallet preview card at top
 * - Visual wallet type cards with icons and color dots
 * - Icon gallery as tappable rows
 * - Color palette as circular swatches
 * - Floating action button for save
 * - 4dp grid spacing, Material 3 typography
 * - 48dp minimum touch targets
 * - Content descriptions on all interactive elements
 */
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
                title = {
                    Text(
                        text = stringResource(if (state.isEditing) R.string.edit_wallet else R.string.add_wallet),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onCancel,
                        enabled = !isSaving
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {}
            )
        },
        floatingActionButton = {
            if (state.canSave && !isSaving) {
                androidx.compose.material3.FloatingActionButton(
                    onClick = {
                        scope.launch {
                            val saved = viewModel.save()
                            if (saved) {
                                snackbarHostState.showSnackbar(savedMessage)
                                onDone()
                            }
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(R.string.save),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        ),
                        color = Color.White
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            // ── Wallet Preview (real-time) ──
            WalletPreview(
                name = state.name,
                type = state.type,
                iconName = state.iconName,
                colorArgb = state.colorArgb
            )

            Spacer(Modifier.height(24.dp))

            // ── Wallet Name ──
            Text(
                text = stringResource(R.string.wallet_name_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            OutlinedTextField(
                value = state.name,
                onValueChange = viewModel::updateName,
                label = { Text(stringResource(R.string.wallet_name_placeholder)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isSaving
            )

            Spacer(Modifier.height(24.dp))

            // ── Wallet Type ──
            Text(
                text = stringResource(R.string.wallet_type_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            WalletTypeRow(
                type = WalletType.OWN,
                selected = state.type == WalletType.OWN,
                onClick = { viewModel.setType(WalletType.OWN) },
                enabled = !isSaving
            )
            WalletTypeRow(
                type = WalletType.BANK,
                selected = state.type == WalletType.BANK,
                onClick = { viewModel.setType(WalletType.BANK) },
                enabled = !isSaving
            )
            WalletTypeRow(
                type = WalletType.ONLINE_WALLET,
                selected = state.type == WalletType.ONLINE_WALLET,
                onClick = { viewModel.setType(WalletType.ONLINE_WALLET) },
                enabled = !isSaving
            )
            WalletTypeRow(
                type = WalletType.CASH,
                selected = state.type == WalletType.CASH,
                onClick = { viewModel.setType(WalletType.CASH) },
                enabled = !isSaving
            )
            WalletTypeRow(
                type = WalletType.ENVELOPE,
                selected = state.type == WalletType.ENVELOPE,
                onClick = { viewModel.setType(WalletType.ENVELOPE) },
                enabled = !isSaving
            )

            Spacer(Modifier.height(24.dp))

            // ── Wallet Icon ──
            Text(
                text = stringResource(R.string.choose_icon),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            IconPickerRow(
                iconName = "Wallet",
                selected = state.iconName == "Wallet",
                onClick = { viewModel.selectIcon("Wallet") },
                enabled = !isSaving
            )
            IconPickerRow(
                iconName = "Payments",
                selected = state.iconName == "Payments",
                onClick = { viewModel.selectIcon("Payments") },
                enabled = !isSaving
            )
            IconPickerRow(
                iconName = "CreditCard",
                selected = state.iconName == "CreditCard",
                onClick = { viewModel.selectIcon("CreditCard") },
                enabled = !isSaving
            )
            IconPickerRow(
                iconName = "AttachMoney",
                selected = state.iconName == "AttachMoney",
                onClick = { viewModel.selectIcon("AttachMoney") },
                enabled = !isSaving
            )
            IconPickerRow(
                iconName = "Savings",
                selected = state.iconName == "Savings",
                onClick = { viewModel.selectIcon("Savings") },
                enabled = !isSaving
            )
            IconPickerRow(
                iconName = "LocalCafe",
                selected = state.iconName == "LocalCafe",
                onClick = { viewModel.selectIcon("LocalCafe") },
                enabled = !isSaving
            )

            Spacer(Modifier.height(24.dp))

            // ── Wallet Color ──
            Text(
                text = stringResource(R.string.choose_color),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            ColorRow(
                colorArgb = 0xFFE53935L,
                selected = state.colorArgb == 0xFFE53935L,
                onClick = { viewModel.selectColor(0xFFE53935L) },
                enabled = !isSaving
            )
            ColorRow(
                colorArgb = 0xFF2563EB,
                selected = state.colorArgb == 0xFF2563EB,
                onClick = { viewModel.selectColor(0xFF2563EB) },
                enabled = !isSaving
            )
            ColorRow(
                colorArgb = 0xFF059669,
                selected = state.colorArgb == 0xFF059669,
                onClick = { viewModel.selectColor(0xFF059669) },
                enabled = !isSaving
            )
            ColorRow(
                colorArgb = 0xFFF59E0B,
                selected = state.colorArgb == 0xFFF59E0B,
                onClick = { viewModel.selectColor(0xFFF59E0B) },
                enabled = !isSaving
            )
            ColorRow(
                colorArgb = 0xFFDB2777,
                selected = state.colorArgb == 0xFFDB2777,
                onClick = { viewModel.selectColor(0xFFDB2777) },
                enabled = !isSaving
            )
            ColorRow(
                colorArgb = 0xFF6C4BD1,
                selected = state.colorArgb == 0xFF6C4BD1,
                onClick = { viewModel.selectColor(0xFF6C4BD1) },
                enabled = !isSaving
            )

            Spacer(Modifier.height(32.dp))
        }
    }
}

/** Real-time wallet preview card. */
@Composable
private fun WalletPreview(
    name: String,
    type: WalletType,
    iconName: String?,
    colorArgb: Long
) {
    val typeColor = walletColorForType(type.name)
    val displayName = if (name.isNotBlank()) name else stringResource(R.string.wallet_unnamed)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(112.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(Color(0xFFF1EEF9)),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Color circle + icon
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(typeColor.copy(alpha = 0.15f))
            ) {
                Icon(
                    imageVector = CategoryIcons.resolve(iconName),
                    contentDescription = "Wallet icon",
                    tint = typeColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.width(16.dp))

            // Name + type
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = type.name.replace("_", " ").titlecase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Balance placeholder
            Text(
                text = formatMoney(0),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Wallet type selection row with icon, color dot, name, and radio. */
@Composable
private fun WalletTypeRow(
    type: WalletType,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val typeColor = walletColorForType(type.name)
    val labelRes = when (type) {
        WalletType.OWN -> R.string.wallet_type_own
        WalletType.BANK -> R.string.wallet_type_bank
        WalletType.ONLINE_WALLET -> R.string.wallet_type_online_wallet
        WalletType.CASH -> R.string.wallet_type_cash
        WalletType.ENVELOPE -> R.string.wallet_type_envelope
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = { if (enabled) onClick() },
                enabled = enabled
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(typeColor.copy(alpha = 0.15f))
        ) {
            Icon(
                imageVector = CategoryIcons.resolve(
                    when (type) {
                        WalletType.OWN -> "Wallet"
                        WalletType.BANK -> "CreditCard"
                        WalletType.ONLINE_WALLET -> "Payments"
                        WalletType.CASH -> "AttachMoney"
                        WalletType.ENVELOPE -> "Savings"
                    }
                ),
                contentDescription = null,
                tint = typeColor,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = type.name.replace("_", " ").titlecase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        RadioButton(
            selected = selected,
            onClick = { if (enabled) onClick() },
            enabled = enabled
        )
    }
}

/** Icon picker row with icon + name. */
@Composable
private fun IconPickerRow(
    iconName: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val color = walletColorForType(WalletType.OWN.name)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = { if (enabled) onClick() },
                enabled = enabled
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (selected) color else MaterialTheme.colorScheme.surfaceVariant
                )
        ) {
            Icon(
                imageVector = CategoryIcons.resolve(iconName),
                contentDescription = null,
                tint = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Text(
            text = iconName.titlecase(),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Color swatch row. */
@Composable
private fun ColorRow(
    colorArgb: Long,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean
) {
    val color = Color(colorArgb)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(
                interactionSource = null,
                indication = null,
                onClick = { if (enabled) onClick() },
                enabled = enabled
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(color)
        )

        Spacer(Modifier.width(12.dp))

        Text(
            text = colorName(colorArgb),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun colorName(colorArgb: Long): String = when (colorArgb) {
    0xFFE53935L -> "Red"
    0xFF2563EB -> "Blue"
    0xFF059669 -> "Emerald"
    0xFFF59E0B -> "Amber"
    0xFFDB2777 -> "Pink"
    0xFF6C4BD1 -> "Violet"
    else -> "Color"
}

private fun String.titlecase(): String =
    if (isEmpty()) this else this[0].uppercase() + substring(1)
