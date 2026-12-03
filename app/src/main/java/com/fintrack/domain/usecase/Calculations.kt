package com.fintrack.domain.usecase

import com.fintrack.domain.model.*
import java.math.BigDecimal
import java.math.RoundingMode
import javax.inject.Inject

/** Converts amounts using rates that share one base currency. Stored amounts are never modified. */
class ConvertCurrencyUseCase @Inject constructor() {
    /** Returns null when a required rate is unknown. */
    operator fun invoke(amountMinor: Long, from: String, to: String, rates: List<ExchangeRate>): Long? {
        if (from == to) return amountMinor
        val fromRate = rateOf(from, rates) ?: return null
        val toRate = rateOf(to, rates) ?: return null
        return BigDecimal.valueOf(amountMinor)
            .multiply(BigDecimal.valueOf(toRate))
            .divide(BigDecimal.valueOf(fromRate), 0, RoundingMode.HALF_UP)
            .toLong()
    }

    private fun rateOf(code: String, rates: List<ExchangeRate>): Double? =
        if (rates.any { it.baseCurrency == code }) 1.0
        else rates.firstOrNull { it.targetCurrency == code }?.rate?.takeIf { it > 0 }
}

data class Totals(val income: Long, val expense: Long, val skipped: Int) {
    val balance: Long get() = income - expense
}

class CalculateTotalsUseCase @Inject constructor(private val convert: ConvertCurrencyUseCase) {
    operator fun invoke(items: List<Transaction>, currency: String, rates: List<ExchangeRate>): Totals {
        var income = 0L
        var expense = 0L
        var skipped = 0
        for (t in items) {
            val value = convert(t.amountMinor, t.currencyCode, currency, rates)
            if (value == null) skipped++
            else if (t.type == TransactionType.INCOME) income += value
            else expense += value
        }
        return Totals(income, expense, skipped)
    }
}

data class BudgetProgress(
    val budget: Budget,
    val spentMinor: Long,
    val skipped: Int,
) {
    val remainingMinor: Long get() = budget.amountMinor - spentMinor
    val percent: Double
        get() = if (budget.amountMinor <= 0) 0.0 else spentMinor * 100.0 / budget.amountMinor
}

class CalculateBudgetProgressUseCase @Inject constructor(private val totals: CalculateTotalsUseCase) {
    operator fun invoke(
        budget: Budget,
        transactions: List<Transaction>,
        rates: List<ExchangeRate>,
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    ): BudgetProgress {
        val range = DateRange.month(java.time.YearMonth.of(budget.year, budget.month), zone)
        val matching = transactions.filter {
            it.type == TransactionType.EXPENSE &&
                it.transactionDate in range &&
                (budget.categoryId == null || it.categoryId == budget.categoryId)
        }
        val result = totals(matching, budget.currencyCode, rates)
        return BudgetProgress(budget, result.expense, result.skipped)
    }
}
