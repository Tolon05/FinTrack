package com.fintrack

import com.fintrack.domain.model.*
import com.fintrack.domain.usecase.*
import com.fintrack.utils.Money
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.*
import org.junit.Test

class CalculationsTest {
    private val convert = ConvertCurrencyUseCase()
    private val totals = CalculateTotalsUseCase(convert)
    private val rates = listOf(
        ExchangeRate("USD", "USD", 1.0, 0),
        ExchangeRate("USD", "KGS", 87.5, 0),
        ExchangeRate("USD", "EUR", 0.8, 0),
    )

    private fun time(date: String) = LocalDate.parse(date).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli()

    private fun tx(amount: Long, type: TransactionType, date: String = "2026-12-05", currency: String = "KGS", category: Long = 1) =
        Transaction(0, "t", amount, type, category, null, currency, time(date), 0)

    @Test fun balanceAddsIncome() {
        val result = totals(listOf(tx(100_00, TransactionType.INCOME), tx(50_00, TransactionType.INCOME)), "KGS", rates)
        assertEquals(150_00, result.balance)
    }

    @Test fun balanceSubtractsExpenses() {
        val result = totals(listOf(tx(100_00, TransactionType.INCOME), tx(130_00, TransactionType.EXPENSE)), "KGS", rates)
        assertEquals(-30_00, result.balance)
    }

    @Test fun filtersExpensesOfOneMonth() {
        val items = listOf(
            tx(1, TransactionType.EXPENSE, "2026-11-30"),
            tx(2, TransactionType.EXPENSE, "2026-12-01"),
            tx(3, TransactionType.EXPENSE, "2026-12-31"),
            tx(4, TransactionType.INCOME, "2026-12-10"),
            tx(5, TransactionType.EXPENSE, "2027-01-01"),
        )
        val range = DateRange.of(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31), ZoneOffset.UTC)
        val found = FilterTransactionsUseCase()(items, TransactionFilter(type = TransactionType.EXPENSE, range = range))
        assertEquals(listOf(3L, 2L), found.map { it.amountMinor })
    }

    @Test fun budgetProgress() {
        val budget = Budget(1, "Месяц", 30_000_00, "KGS", null, 2026, 12, 0)
        val progress = CalculateBudgetProgressUseCase(totals)(
            budget, listOf(tx(18_000_00, TransactionType.EXPENSE)), rates, ZoneOffset.UTC,
        )
        assertEquals(60.0, progress.percent, 0.001)
        assertEquals(12_000_00, progress.remainingMinor)
    }

    @Test fun convertsCurrencies() {
        assertEquals(875_00L, convert(10_00, "USD", "KGS", rates))
        assertEquals(10_00L, convert(875_00, "KGS", "USD", rates))
        assertEquals(8_00L, convert(875_00, "KGS", "EUR", rates))
    }

    @Test fun unknownRateIsReportedNotGuessed() {
        assertNull(convert(100, "RUB", "KGS", rates))
        assertEquals(1, totals(listOf(tx(100, TransactionType.EXPENSE, currency = "RUB")), "KGS", rates).skipped)
    }

    @Test fun rejectsNegativeAmountAndMissingCategory() {
        val errors = ValidateTransactionUseCase()(TransactionInput("Обед", -5, TransactionType.EXPENSE, null))
        assertEquals(setOf(ValidationError.INVALID_AMOUNT, ValidationError.NO_CATEGORY), errors)
        assertNull(Money.parse("-5"))
        assertEquals(1250L, Money.parse("12,5"))
    }

    @Test fun alertIsNotRepeated() {
        val budget = Budget(1, "b", 100, "KGS", null, 2026, 12, 0)
        val find = FindBudgetAlertsUseCase()
        val (first, keys) = find(listOf(BudgetProgress(budget, 85, 0)), emptySet())
        assertEquals(80, first.single().threshold)
        assertTrue(find(listOf(BudgetProgress(budget, 90, 0)), keys).first.isEmpty())
        assertEquals(100, find(listOf(BudgetProgress(budget, 100, 0)), keys).first.single().threshold)
    }

    @Test fun analyticsGroupsByCategoryAndDay() {
        val items = listOf(
            tx(300, TransactionType.EXPENSE, "2026-12-01", category = 1),
            tx(100, TransactionType.EXPENSE, "2026-12-03", category = 2),
        )
        val result = BuildAnalyticsUseCase(totals, convert)(
            items, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 7), "KGS", rates, ZoneOffset.UTC,
        )
        assertEquals(7, result.series.size)
        assertEquals(0.75, result.byCategory.first().share, 0.001)
    }
}
