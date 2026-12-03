package com.fintrack.domain.usecase

import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import javax.inject.Inject
import kotlinx.coroutines.flow.first

enum class ValidationError { EMPTY_TITLE, INVALID_AMOUNT, NO_CATEGORY, NO_TYPE, DUPLICATE_BUDGET }

data class TransactionInput(
    val title: String,
    val amountMinor: Long?,
    val type: TransactionType?,
    val categoryId: Long?,
)

class ValidateTransactionUseCase @Inject constructor() {
    operator fun invoke(input: TransactionInput): Set<ValidationError> = buildSet {
        if (input.title.isBlank()) add(ValidationError.EMPTY_TITLE)
        if (input.amountMinor == null || input.amountMinor <= 0) add(ValidationError.INVALID_AMOUNT)
        if (input.categoryId == null) add(ValidationError.NO_CATEGORY)
        if (input.type == null) add(ValidationError.NO_TYPE)
    }
}

class SaveTransactionUseCase @Inject constructor(
    private val repository: TransactionRepository,
    private val categories: CategoryRepository,
    private val validate: ValidateTransactionUseCase,
    private val alerts: BudgetAlerts,
) {
    suspend operator fun invoke(t: Transaction): Set<ValidationError> {
        val errors = validate(TransactionInput(t.title, t.amountMinor, t.type, t.categoryId)).toMutableSet()
        if (categories.getById(t.categoryId)?.type != t.type) errors.add(ValidationError.NO_CATEGORY)
        if (errors.isEmpty()) {
            repository.save(t.copy(title = t.title.trim()))
            alerts.check()
        }
        return errors
    }
}

class SaveBudgetUseCase @Inject constructor(
    private val repository: BudgetRepository,
    private val alerts: BudgetAlerts,
) {
    suspend operator fun invoke(budget: Budget): ValidationError? {
        if (budget.name.isBlank()) return ValidationError.EMPTY_TITLE
        if (budget.amountMinor <= 0) return ValidationError.INVALID_AMOUNT
        val duplicate = repository.observeAll().first().any {
            it.id != budget.id && it.year == budget.year && it.month == budget.month &&
                it.categoryId == budget.categoryId
        }
        if (duplicate) return ValidationError.DUPLICATE_BUDGET
        repository.save(budget)
        alerts.check()
        return null
    }
}

class DeleteCategoryUseCase @Inject constructor(private val repository: CategoryRepository) {
    /** Only unused custom categories can be deleted. */
    suspend operator fun invoke(category: Category): Boolean {
        if (category.isDefault || repository.isUsed(category.id)) return false
        repository.delete(category.id)
        return true
    }
}
