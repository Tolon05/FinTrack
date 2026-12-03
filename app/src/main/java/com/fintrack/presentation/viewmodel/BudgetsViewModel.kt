package com.fintrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class BudgetsData(val items: List<BudgetProgress>, val categories: Map<Long, Category>)

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val budgets: BudgetRepository,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val rates: ExchangeRateRepository,
    settings: SettingsRepository,
    private val progress: CalculateBudgetProgressUseCase,
    private val saveBudget: SaveBudgetUseCase,
) : ViewModel() {
    val retry = MutableStateFlow(0)
    val month = MutableStateFlow(YearMonth.now())
    val error = MutableStateFlow<ValidationError?>(null)

    val currency = settings.settings.map { it.mainCurrency }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "KGS")
    val expenseCategories = categories.observeAll()
        .map { list -> list.filter { it.type == TransactionType.EXPENSE } }
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val state = asUiState(retry, isEmpty = { d: BudgetsData -> d.items.isEmpty() }) {
        month.flatMapLatest { m ->
            combine(budgets.observeAll(), transactions.observeAll(), categories.observeAll(), rates.observeRates()) { b, t, c, r ->
                BudgetsData(
                    b.filter { it.year == m.year && it.month == m.monthValue }
                        .sortedBy { it.categoryId != null }
                        .map { progress(it, t, r) },
                    c.associateBy { it.id },
                )
            }
        }
    }

    fun save(budget: Budget, onDone: () -> Unit) = viewModelScope.launch {
        val result = saveBudget(budget)
        error.value = result
        if (result == null) onDone()
    }

    fun delete(id: Long) = viewModelScope.launch { budgets.delete(id) }
}
