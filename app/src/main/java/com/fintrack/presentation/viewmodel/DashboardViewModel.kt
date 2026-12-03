package com.fintrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine

data class DashboardData(
    val currency: String,
    val balance: Long,
    val month: Totals,
    val skipped: Int,
    val budget: BudgetProgress?,
    val recent: List<Transaction>,
    val categories: Map<Long, Category>,
    val count: Int,
    val topCategory: String?,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val budgets: BudgetRepository,
    private val rates: ExchangeRateRepository,
    private val settings: SettingsRepository,
    private val totals: CalculateTotalsUseCase,
    private val progress: CalculateBudgetProgressUseCase,
    private val analytics: BuildAnalyticsUseCase,
) : ViewModel() {
    val retry = MutableStateFlow(0)

    val state = asUiState(retry) {
        combine(
            transactions.observeAll(), categories.observeAll(), budgets.observeAll(),
            rates.observeRates(), settings.settings,
        ) { items, cats, budgetList, currentRates, s ->
            val now = YearMonth.now()
            val month = analytics(items, now.atDay(1), now.atEndOfMonth(), s.mainCurrency, currentRates, ZoneId.systemDefault())
            val all = totals(items, s.mainCurrency, currentRates)
            val overall = budgetList.firstOrNull { it.categoryId == null && it.year == now.year && it.month == now.monthValue }
            val byId = cats.associateBy { it.id }
            DashboardData(
                s.mainCurrency, all.balance, month.totals, all.skipped,
                overall?.let { progress(it, items, currentRates) },
                items.take(5), byId,
                items.count { DateRange.month(now, ZoneId.systemDefault()).contains(it.transactionDate) },
                month.byCategory.firstOrNull()?.let { byId[it.categoryId]?.name },
            )
        }
    }
}
