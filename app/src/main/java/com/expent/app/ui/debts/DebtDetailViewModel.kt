package com.expent.app.ui.debts

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expent.app.data.local.dao.DebtWithPaid
import com.expent.app.data.local.entity.DebtPaymentEntity
import com.expent.app.data.repository.DebtRepository
import com.expent.app.data.repository.ShareDebtResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where the share dialog stands: idle, generating, ready with a code, or failed. */
sealed interface ShareState {
    data object Idle : ShareState
    data object Sharing : ShareState
    data class Ready(val code: String, val title: String) : ShareState
    data class Error(val message: String) : ShareState
}

@HiltViewModel
class DebtDetailViewModel @Inject constructor(
    private val debtRepository: DebtRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val debtId: Long = checkNotNull(savedStateHandle["debtId"])

    val debt: StateFlow<DebtWithPaid?> = debtRepository.observeByIdWithPaid(debtId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val payments: StateFlow<List<DebtPaymentEntity>> = debtRepository.observePayments(debtId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _shareState = MutableStateFlow<ShareState>(ShareState.Idle)
    val shareState: StateFlow<ShareState> = _shareState.asStateFlow()

    /** Shares this debt via [DebtRepository], which owns its sync identity. */
    fun shareDebt() {
        viewModelScope.launch {
            _shareState.value = ShareState.Sharing
            _shareState.value = try {
                when (val result = debtRepository.shareDebt(debtId)) {
                    is ShareDebtResult.Ready -> ShareState.Ready(result.code, result.title)
                    ShareDebtResult.NotSignedIn -> ShareState.Idle
                    ShareDebtResult.NotFound -> ShareState.Error("Debt not found")
                }
            } catch (e: Exception) {
                ShareState.Error(e.message ?: "Sharing failed")
            }
        }
    }

    fun resetShare() {
        _shareState.value = ShareState.Idle
    }

    fun recordPayment(amountCents: Long, note: String?) {
        viewModelScope.launch {
            debtRepository.addPayment(
                DebtPaymentEntity(
                    debtId = debtId,
                    amountCents = amountCents,
                    timestamp = System.currentTimeMillis(),
                    note = note
                )
            )
        }
    }

    fun deletePayment(paymentId: Long) {
        viewModelScope.launch {
            debtRepository.deletePaymentById(paymentId)
        }
    }

    fun deleteDebt() {
        viewModelScope.launch {
            debtRepository.deleteDebtById(debtId)
        }
    }
}
