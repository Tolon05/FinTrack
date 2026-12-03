package com.fintrack.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import com.fintrack.utils.Money
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TransactionForm(
    val title: String = "",
    val amount: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val currency: String = "KGS",
    val date: Long = System.currentTimeMillis(),
    val description: String = "",
    val errors: Set<ValidationError> = emptySet(),
    val saving: Boolean = false,
    val saved: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class EditTransactionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    transactions: TransactionRepository,
    categories: CategoryRepository,
    settings: SettingsRepository,
    private val validate: ValidateTransactionUseCase,
    private val save: SaveTransactionUseCase,
) : ViewModel() {
    private val id: Long = savedState.get<Long>("id") ?: 0L
    private var createdAt = System.currentTimeMillis()
    val isEditing = id != 0L

    private val _form = MutableStateFlow(
        TransactionForm(type = TransactionType.entries.firstOrNull { it.name == savedState.get<String>("type") }),
    )
    val form = _form.asStateFlow()

    val categories = categories.observeAll()
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            val existing = if (isEditing) transactions.observeById(id).first() else null
            if (existing != null) {
                createdAt = existing.createdAt
                _form.value = TransactionForm(
                    existing.title, Money.toInput(existing.amountMinor), existing.type, existing.categoryId,
                    existing.currencyCode, existing.transactionDate, existing.description.orEmpty(),
                )
            } else {
                val currency = settings.settings.first().mainCurrency
                _form.update { it.copy(currency = currency) }
            }
        }
    }

    fun update(transform: (TransactionForm) -> TransactionForm) =
        _form.update { transform(it).copy(errors = emptySet(), message = null) }

    fun submit() {
        val f = _form.value
        if (f.saving || f.saved) return
        val amount = Money.parse(f.amount)
        val errors = validate(TransactionInput(f.title, amount, f.type, f.categoryId))
        if (errors.isNotEmpty()) {
            _form.update { it.copy(errors = errors) }
            return
        }
        _form.update { it.copy(saving = true) }
        viewModelScope.launch {
            runCatching {
                save(
                    Transaction(
                        id, f.title, amount!!, f.type!!, f.categoryId!!, f.description.ifBlank { null },
                        f.currency, f.date, createdAt,
                    ),
                )
            }.onSuccess { result ->
                _form.update { it.copy(saving = false, saved = result.isEmpty(), errors = result) }
            }.onFailure {
                _form.update { it.copy(saving = false, message = "Не удалось сохранить") }
            }
        }
    }
}
