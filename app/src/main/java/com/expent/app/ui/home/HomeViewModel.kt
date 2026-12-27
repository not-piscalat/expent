package com.expent.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expent.app.core.BudgetPacing
import com.expent.app.core.CategorySpending
import com.expent.app.core.DailySpending
import com.expent.app.core.DebtPosition
import com.expent.app.core.ForecastAccuracy
import com.expent.app.core.Insight
import com.expent.app.core.MonthlyForecast
import com.expent.app.core.budgetPacing
import com.expent.app.core.dailySpending
import com.expent.app.core.debtPosition
import com.expent.app.core.forecast
import com.expent.app.core.forecastAccuracy
import com.expent.app.core.insights
import com.expent.app.core.spendingByCategory
import com.expent.app.core.withBudgets
import com.expent.app.data.local.dao.DebtWithPaid
import com.expent.app.data.local.dao.TransactionWithCategory
import com.expent.app.data.local.entity.CategoryEntity
import com.expent.app.data.local.entity.RecurringTemplateEntity
import com.expent.app.data.local.entity.TransactionType
import com.expent.app.data.repository.CategoryRepository
import com.expent.app.data.repository.DebtRepository
import com.expent.app.data.repository.RecurringRepository
import com.expent.app.data.repository.SettingsRepository
import com.expent.app.data.repository.TransactionRepository
import com.expent.app.data.repository.WalletRepository
import com.expent.app.data.local.entity.WalletEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class HomeUiState(
    val monthTransactions: List<TransactionWithCategory> = emptyList(),
    val incomeCents: Long = 0,
    val expenseCents: Long = 0,
    val spendingByCategory: List<CategorySpending> = emptyList(),
    val dailySpending: List<DailySpending> = emptyList(),
    val debtPosition: DebtPosition = DebtPosition(),
    val startingBalanceCents: Long = 0,
    /** Running-rate pacing per budgeted category; empty unless viewing the current month. */
    val pacingByCategory: Map<Long, BudgetPacing> = emptyMap(),
    /** Projection for the next calendar month; independent of the browsed month. */
    val forecast: MonthlyForecast = MonthlyForecast(),
    /** How close past forecasts were to reality. */
    val forecastAccuracy: ForecastAccuracy = ForecastAccuracy(),
    /** Explainable flags (unusual spend, duplicates, missed recurring). */
    val insights: List<Insight> = emptyList(),
    val monthLabel: String = "",
    val isCurrentMonth: Boolean = true,
    /** All wallets for the selector; null selectedWalletId means all wallets. */
    val wallets: List<WalletEntity> = emptyList(),
    val selectedWalletId: Long? = null
) {
    val balanceCents: Long get() = incomeCents - expenseCents
    val netWorthCents: Long get() = startingBalanceCents + balanceCents + debtPosition.netCents
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    transactionRepository: TransactionRepository,
    categoryRepository: CategoryRepository,
    debtRepository: DebtRepository,
    private val settingsRepository: SettingsRepository,
    recurringRepository: RecurringRepository,
    private val walletRepository: WalletRepository
) : ViewModel() {

    private val monthFormatter = DateTimeFormatter.ofPattern("MMM yyyy")
    private val currentMonth: LocalDate get() = LocalDate.now().withDayOfMonth(1)

    private val selectedMonth = MutableStateFlow(currentMonth)
    /** null means all wallets; any Long value scopes to that wallet. */
    private val selectedWalletId = MutableStateFlow<Long?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val monthTransactions: Flow<List<TransactionWithCategory>> = combine(
        selectedMonth, selectedWalletId
    ) { month, walletId ->
        Pair(month, walletId)
    }
    .flatMapLatest { (month, walletId) ->
        transactionRepository.observeBetweenWithCategory(
            walletId = walletId,
            startInclusive = monthStartMillis(month),
            endExclusive = monthEndMillis(month)
        )
    }

    /** All wallets visible to the signed-in user, for the wallet selector. */
    @OptIn(ExperimentalCoroutinesApi::class)
    val wallets: StateFlow<List<WalletEntity>> = walletRepository.observeAllWithBalance()
        .map { it.map { it.wallet } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** The currently selected wallet for the daily spending chart; null = all wallets. */
    val selectedWallet: StateFlow<Long?> = selectedWalletId.asStateFlow()

    private val categories: Flow<List<CategoryEntity>> = categoryRepository.observeAll()

    private val debts: Flow<List<DebtWithPaid>> = debtRepository.observeAll()

    private val startingBalance: Flow<Long> = settingsRepository.startingBalance

    private val templates: Flow<List<RecurringTemplateEntity>> = recurringRepository.observeAll()

    /** The last six complete months plus the current one: enough history for the
     *  forecast's baseline, accuracy scoring, and anomaly medians. One query. */
    private val recentTransactions: Flow<List<TransactionWithCategory>> =
        transactionRepository.observeBetweenWithCategory(
            startInclusive = monthStartMillis(currentMonth.minusMonths(6)),
            endExclusive = monthEndMillis(currentMonth)
        )

    private data class HomeContext(
        val transactions: List<TransactionWithCategory>,
        val month: LocalDate,
        val categories: List<CategoryEntity>,
        val debts: List<DebtWithPaid>
    )

    private data class ForecastContext(
        val startingBalance: Long,
        val templates: List<RecurringTemplateEntity>,
        val recentTransactions: List<TransactionWithCategory>
    )

    private val dismissedInsights: Flow<Set<String>> = settingsRepository.dismissedInsightKeys

    val uiState: StateFlow<HomeUiState> = combine(
        combine(monthTransactions, selectedMonth, categories, debts) { t, m, c, d ->
            HomeContext(t, m, c, d)
        },
        combine(startingBalance, templates, recentTransactions) { sb, tpl, recent ->
            ForecastContext(sb, tpl, recent)
        },
        wallets,
        selectedWallet,
        dismissedInsights
    ) { ctx, forecastCtx, walletsList, selectedWallet, dismissed ->
        val budgets = ctx.categories.associate { it.id to it.budgetCents }
        val spending = ctx.transactions.spendingByCategory().withBudgets(budgets)
        val isCurrentMonth = ctx.month == currentMonth
        val today = LocalDate.now()
        val daysInMonth = ctx.month.lengthOfMonth()
        HomeUiState(
            monthTransactions = ctx.transactions,
            incomeCents = ctx.transactions
                .filter { it.transaction.type == TransactionType.INCOME }
                .sumOf { it.transaction.amountCents },
            expenseCents = ctx.transactions
                .filter { it.transaction.type == TransactionType.EXPENSE }
                .sumOf { it.transaction.amountCents },
            spendingByCategory = spending,
            dailySpending = ctx.transactions.dailySpending(daysInMonth),
            debtPosition = ctx.debts.debtPosition(),
            startingBalanceCents = forecastCtx.startingBalance,
            pacingByCategory = if (isCurrentMonth) {
                spending.mapNotNull { item ->
                    val budget = item.budgetCents?.takeIf { it > 0 } ?: return@mapNotNull null
                    item.categoryId?.let { it to budgetPacing(item.amountCents, budget, today) }
                }.toMap()
            } else {
                emptyMap()
            },
            forecast = forecast(
                templates = forecastCtx.templates,
                pastTransactions = forecastCtx.recentTransactions,
                budgets = budgets,
                targetMonth = YearMonth.from(today).plusMonths(1)
            ),
            forecastAccuracy = forecastAccuracy(
                templates = forecastCtx.templates,
                transactions = forecastCtx.recentTransactions,
                budgets = budgets,
                today = today
            ),
            insights = insights(forecastCtx.recentTransactions, forecastCtx.templates, today)
                .filter { it.dismissKey !in dismissed },
            monthLabel = ctx.month.format(monthFormatter),
            isCurrentMonth = isCurrentMonth,
            wallets = walletsList,
            selectedWalletId = selectedWallet
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HomeUiState()
    )

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    /** Hides an insight permanently (until the same situation recurs with a new key). */
    fun dismissInsight(key: String) {
        viewModelScope.launch {
            settingsRepository.dismissInsight(key)
        }
    }

    /** Selects a wallet for the daily spending chart; null shows all wallets. */
    fun selectWallet(walletId: Long?) {
        selectedWalletId.value = walletId
    }

    /** Moves forward one month but never beyond the current month. */
    fun nextMonth() {
        val next = selectedMonth.value.plusMonths(1)
        selectedMonth.value = if (next.isAfter(currentMonth)) currentMonth else next
    }

    private fun monthStartMillis(month: LocalDate): Long =
        month.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

    private fun monthEndMillis(month: LocalDate): Long =
        month.plusMonths(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
