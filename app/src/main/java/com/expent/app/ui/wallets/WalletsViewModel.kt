package com.expent.app.ui.wallets

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expent.app.data.local.dao.WalletWithBalance
import com.expent.app.data.local.entity.WalletEntity
import com.expent.app.data.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WalletsViewModel @Inject constructor(
    private val walletRepository: WalletRepository
) : ViewModel() {

    /** All wallets visible to the signed-in user, each with its computed balance. */
    val wallets: StateFlow<List<WalletWithBalance>> = walletRepository.observeAllWithBalance()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun add(wallet: WalletEntity) {
        viewModelScope.launch {
            walletRepository.add(wallet)
        }
    }

    fun update(wallet: WalletEntity) {
        viewModelScope.launch {
            walletRepository.update(wallet)
        }
    }

    fun delete(wallet: WalletEntity) {
        viewModelScope.launch {
            walletRepository.delete(wallet)
        }
    }

    suspend fun seedDefaultIfEmpty() = walletRepository.seedDefaultIfEmpty()

    suspend fun getDefault(): WalletEntity? = walletRepository.getDefault()
}
