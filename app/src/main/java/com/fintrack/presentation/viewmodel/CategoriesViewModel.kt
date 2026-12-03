package com.fintrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.YearMonth
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CategoriesData(val categories: List<Category>, val spent: Map<Long, Long>, val currency: String)

@HiltViewModel
class CategoriesViewModel @Inject constructor(
    private val categories: CategoryRepository,
    private val transactions: TransactionRepository,
    private val rates: ExchangeRateRepository,
    private val settings: SettingsRepository,
    private val build: BuildAnalyticsUseCase,
    private val deleteCategory: DeleteCategoryUseCase,
) : ViewModel() {
    val retry = MutableStateFlow(0)
    val message = MutableStateFlow<String?>(null)

    val state = asUiState(retry, isEmpty = { d: CategoriesData -> d.categories.isEmpty() }) {
        combine(categories.observeAll(), transactions.observeAll(), rates.observeRates(), settings.settings) { c, t, r, s ->
            val now = YearMonth.now()
            val month = build(t, now.atDay(1), now.atEndOfMonth(), s.mainCurrency, r, ZoneId.systemDefault())
            CategoriesData(c, month.byCategory.associate { it.categoryId to it.amount }, s.mainCurrency)
        }
    }

    fun save(category: Category) = viewModelScope.launch { categories.save(category) }

    fun delete(category: Category) = viewModelScope.launch {
        message.value = if (deleteCategory(category)) null
        else "Нельзя удалить стандартную или используемую категорию"
    }
}
