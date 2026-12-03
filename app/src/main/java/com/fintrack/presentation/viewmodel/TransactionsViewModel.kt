package com.fintrack.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TransactionsData(val items: List<Transaction>, val categories: Map<Long, Category>)

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val rates: ExchangeRateRepository,
    private val filterUseCase: FilterTransactionsUseCase,
    private val convert: ConvertCurrencyUseCase,
) : ViewModel() {
    val retry = MutableStateFlow(0)
    private val _filter = MutableStateFlow(TransactionFilter())
    val filter = _filter.asStateFlow()

    val allCategories = categories.observeAll()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val state = asUiState(retry, isEmpty = { d: TransactionsData -> d.items.isEmpty() }) {
        combine(transactions.observeAll(), categories.observeAll(), rates.observeRates(), _filter) { items, cats, r, f ->
            val found = filterUseCase(items, f) { convert(it.amountMinor, it.currencyCode, "KGS", r) ?: it.amountMinor }
            TransactionsData(found, cats.associateBy { it.id })
        }
    }

    fun update(transform: (TransactionFilter) -> TransactionFilter) = _filter.update(transform)
}

data class DetailsData(val transaction: Transaction, val category: Category?)

@HiltViewModel
class TransactionDetailsViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
) : ViewModel() {
    private val id: Long = checkNotNull(savedState["transactionId"])
    val retry = MutableStateFlow(0)

    val state = asUiState(retry, isEmpty = { d: DetailsData? -> d == null }) {
        combine(transactions.observeById(id), categories.observeAll()) { t, cats ->
            t?.let { DetailsData(it, cats.firstOrNull { c -> c.id == it.categoryId }) }
        }
    }

    fun delete(onDone: () -> Unit) = viewModelScope.launch {
        transactions.delete(id)
        onDone()
    }
}
