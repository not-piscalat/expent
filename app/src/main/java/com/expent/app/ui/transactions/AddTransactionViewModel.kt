package com.expent.app.ui.transactions

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expent.app.core.CategorySuggestion
import com.expent.app.core.CategorySuggester
import com.expent.app.core.FormValidation
import com.expent.app.core.util.MoneyUtil
import com.expent.app.data.local.dao.TransactionWithCategory
import com.expent.app.data.local.entity.CategoryEntity
import com.expent.app.data.local.entity.TransactionEntity
import com.expent.app.data.local.entity.TransactionType
import com.expent.app.data.local.entity.WalletEntity
import com.expent.app.data.repository.CategoryRepository
import com.expent.app.data.repository.TransactionRepository
import com.expent.app.data.repository.WalletRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddTransactionUiState(
    val amountInput: String = "",
    val type: TransactionType = TransactionType.EXPENSE,
    val selectedCategoryId: Long? = null,
    val selectedWalletId: Long? = null,
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val suggestions: List<CategorySuggestion> = emptyList(),
    val isEditing: Boolean = false,
    val canSave: Boolean = false
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    walletRepository: WalletRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    /** -1 (or missing) means creating a new transaction; any positive value edits it. */
    private val transactionId: Long = savedStateHandle["transactionId"] ?: -1L
    private val editing: Boolean = transactionId > 0

    private val amountInput = MutableStateFlow("")
    private val type = MutableStateFlow(TransactionType.EXPENSE)
    private val selectedCategoryId = MutableStateFlow<Long?>(null)
    private val selectedWalletId = MutableStateFlow<Long?>(null)
    private val dateMillis = MutableStateFlow(System.currentTimeMillis())
    private val note = MutableStateFlow("")
    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    /** Categories matching the currently selected type, so the picker stays in sync. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val categories: StateFlow<List<CategoryEntity>> = type
        .flatMapLatest { categoryRepository.observeByType(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** All wallets, so the user can pick which wallet this transaction belongs to. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val wallets: StateFlow<List<WalletEntity>> = walletRepository.observeAllWithBalance()
        .map { it.map { it.wallet } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Every transaction the user has categorized, the suggester's training set. */
    private val history: StateFlow<List<TransactionWithCategory>> = transactionRepository.observeAllWithCategory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        if (editing) {
            viewModelScope.launch {
                val existing = transactionRepository.observeById(transactionId).first()
                    ?: return@launch
                amountInput.value = MoneyUtil.toInput(existing.amountCents)
                type.value = existing.type
                selectedCategoryId.value = existing.categoryId
                selectedWalletId.value = existing.walletId
                dateMillis.value = existing.timestamp
                note.value = existing.note.orEmpty()
            }
        }
    }

    /** Categories suggested from the note, learned from the user's own history. */
    val suggestions: StateFlow<List<CategorySuggestion>> = combine(
        note, type, history, categories
    ) { n, t, history, cats ->
        if (n.isBlank()) emptyList()
        else CategorySuggester.suggest(n, history, cats, t)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Main editable fields combined into one state (combine maxes at 5 flows, so nest). */
    private val amountTypeCat: StateFlow<Triple<String, TransactionType, Long?>> = combine(
        amountInput, type, selectedCategoryId
    ) { a, t, c -> Triple(a, t, c) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Triple("", TransactionType.EXPENSE, null))

    private val walletDateNote: StateFlow<Triple<Long?, Long, String>> = combine(
        selectedWalletId, dateMillis, note
    ) { w, d, n -> Triple(w, d, n) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Triple(null, System.currentTimeMillis(), ""))

    private val mainFields: StateFlow<MainFields> = combine(
        amountTypeCat, walletDateNote
    ) { f1, f2 ->
        MainFields(f1.first, f1.second, f1.third, f2.first, f2.second, f2.third)
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000),
            MainFields("", TransactionType.EXPENSE, null, null, System.currentTimeMillis(), ""))

    val uiState: StateFlow<AddTransactionUiState> = combine(
        mainFields, suggestions, wallets
    ) { main, suggestions, wallets ->
        val effectiveWalletId = main.selectedWalletId
            ?: wallets.firstOrNull { it.isDefault }?.id
            ?: wallets.firstOrNull()?.id
        AddTransactionUiState(
            amountInput = main.amountInput,
            type = main.type,
            selectedCategoryId = main.selectedCategoryId,
            selectedWalletId = effectiveWalletId,
            dateMillis = main.dateMillis,
            note = main.note,
            suggestions = suggestions,
            isEditing = editing,
            canSave = FormValidation.canSaveTransaction(main.amountInput)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddTransactionUiState())

    private data class MainFields(
        val amountInput: String,
        val type: TransactionType,
        val selectedCategoryId: Long?,
        val selectedWalletId: Long?,
        val dateMillis: Long,
        val note: String
    )

    fun updateAmount(input: String) {
        amountInput.value = MoneyUtil.sanitizeInput(input)
    }

    fun setType(newType: TransactionType) {
        type.value = newType
        selectedCategoryId.value = null
    }

    fun selectCategory(id: Long) {
        selectedCategoryId.value = id
    }

    fun selectWallet(id: Long?) {
        selectedWalletId.value = id
    }

    fun updateDate(millis: Long) {
        dateMillis.value = millis
    }

    fun updateNote(text: String) {
        note.value = text
    }

    suspend fun save(): Boolean {
        _isSaving.value = true
        try {
            val cents = MoneyUtil.parse(amountInput.value) ?: return false
            val categoryId = selectedCategoryId.value ?: categories.value.firstOrNull()?.id
            val walletId = selectedWalletId.value
            if (editing) {
                val current = transactionRepository.observeById(transactionId).first() ?: return false
                transactionRepository.update(
                    current.copy(
                        amountCents = cents,
                        type = type.value,
                        categoryId = categoryId,
                        walletId = walletId,
                        note = note.value.trim().ifEmpty { null },
                        timestamp = dateMillis.value
                    )
                )
            } else {
                transactionRepository.add(
                    TransactionEntity(
                        amountCents = cents,
                        type = type.value,
                        categoryId = categoryId,
                        walletId = walletId,
                        note = note.value.trim().ifEmpty { null },
                        timestamp = dateMillis.value
                    )
                )
            }
            return true
        } finally {
            _isSaving.value = false
        }
    }
}
