package com.fintrack.domain.usecase

import com.fintrack.domain.model.Transaction
import com.fintrack.domain.model.TransactionType
import javax.inject.Inject

enum class SortOrder { DATE_DESC, DATE_ASC, AMOUNT_DESC, AMOUNT_ASC }

data class TransactionFilter(
    val query: String = "",
    val type: TransactionType? = null,
    val categoryId: Long? = null,
    val range: DateRange? = null,
    val sort: SortOrder = SortOrder.DATE_DESC,
)

class FilterTransactionsUseCase @Inject constructor() {
    /** [amountOf] gives a comparable amount so that different currencies sort correctly. */
    operator fun invoke(
        items: List<Transaction>,
        filter: TransactionFilter,
        amountOf: (Transaction) -> Long = { it.amountMinor },
    ): List<Transaction> {
        val found = items.filter { t ->
            (filter.query.isBlank() || t.title.contains(filter.query.trim(), ignoreCase = true)) &&
                (filter.type == null || t.type == filter.type) &&
                (filter.categoryId == null || t.categoryId == filter.categoryId) &&
                (filter.range == null || t.transactionDate in filter.range)
        }
        return when (filter.sort) {
            SortOrder.DATE_DESC -> found.sortedByDescending { it.transactionDate }
            SortOrder.DATE_ASC -> found.sortedBy { it.transactionDate }
            SortOrder.AMOUNT_DESC -> found.sortedByDescending(amountOf)
            SortOrder.AMOUNT_ASC -> found.sortedBy(amountOf)
        }
    }
}
