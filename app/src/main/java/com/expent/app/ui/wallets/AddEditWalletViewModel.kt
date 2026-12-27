package com.expent.app.ui.wallets

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expent.app.data.local.entity.WalletEntity
import com.expent.app.data.local.entity.WalletType
import com.expent.app.data.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddEditWalletUiState(
    val name: String = "",
    val type: WalletType = WalletType.OWN,
    val colorArgb: Long = 0xFFE53935L,
    val iconName: String? = "Wallet",
    val isEditing: Boolean = false,
    val canSave: Boolean = false
)

@HiltViewModel
class AddEditWalletViewModel @Inject constructor(
    private val walletRepository: WalletRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val walletId: Long? = savedStateHandle["walletId"]
    private val editing: Boolean = walletId != null && walletId > 0

    private val name = MutableStateFlow("")
    private val type = MutableStateFlow(WalletType.OWN)
    private val colorArgb = MutableStateFlow(0xFFE53935L)
    private val iconName = MutableStateFlow<String?>("Wallet")
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    init {
        if (editing) {
            viewModelScope.launch {
                val existing = walletRepository.observeById(walletId!!).first()
                    ?: return@launch
                name.value = existing.name
                type.value = existing.type
                colorArgb.value = existing.colorArgb
                iconName.value = existing.iconName
            }
        }
    }

    val uiState: StateFlow<AddEditWalletUiState> = combine(
        name, type, colorArgb, iconName
    ) { n, t, c, i ->
        AddEditWalletUiState(
            name = n,
            type = t,
            colorArgb = c,
            iconName = i,
            isEditing = editing,
            canSave = n.isNotBlank()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddEditWalletUiState())

    fun updateName(input: String) {
        name.value = input
    }

    fun setType(newType: WalletType) {
        type.value = newType
    }

    fun selectColor(value: Long) {
        colorArgb.value = value
    }

    fun selectIcon(value: String?) {
        iconName.value = value
    }

    suspend fun save(): Boolean {
        _isSaving.value = true
        try {
            val wallet = WalletEntity(
                name = name.value.trim(),
                type = type.value,
                colorArgb = colorArgb.value,
                iconName = iconName.value,
                currencyCode = "PHP",
                isDefault = false
            )
            if (editing) {
                val current = walletRepository.observeById(walletId!!).first() ?: return false
                if (current.isDefault) return false // default wallet cannot be edited to change defaults
                walletRepository.update(current.copy(
                    name = wallet.name,
                    type = wallet.type,
                    colorArgb = wallet.colorArgb,
                    iconName = wallet.iconName
                ))
            } else {
                walletRepository.add(wallet)
            }
            return true
        } finally {
            _isSaving.value = false
        }
    }
}
