package com.fintrack.domain.usecase

import com.fintrack.domain.model.*
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

enum class Bucket { DAY, WEEK, MONTH }

data class PeriodPoint(val start: LocalDate, val income: Long, val expense: Long)
data class CategorySpending(val categoryId: Long, val amount: Long, val share: Double)
data class Analytics(
    val totals: Totals,
    val byCategory: List<CategorySpending>,
    val series: List<PeriodPoint>,
    val bucket: Bucket,
)

class BuildAnalyticsUseCase @Inject constructor(
    private val totals: CalculateTotalsUseCase,
    private val convert: ConvertCurrencyUseCase,
) {
    operator fun invoke(
        items: List<Transaction>,
        first: LocalDate,
        last: LocalDate,
        currency: String,
        rates: List<ExchangeRate>,
        zone: ZoneId = ZoneId.systemDefault(),
        requested: Bucket? = null,
    ): Analytics {
        val range = DateRange.of(first, last, zone)
        val inPeriod = items.filter { it.transactionDate in range }
        val sum = totals(inPeriod, currency, rates)

        val categories = inPeriod
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .map { (id, list) -> id to list.sumOf { convert(it.amountMinor, it.currencyCode, currency, rates) ?: 0L } }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .map { CategorySpending(it.first, it.second, it.second.toDouble() / sum.expense) }

        val days = ChronoUnit.DAYS.between(first, last) + 1
        val bucket = requested ?: when {
            days <= 31 -> Bucket.DAY
            days <= 120 -> Bucket.WEEK
            else -> Bucket.MONTH
        }
        fun key(date: LocalDate): LocalDate = when (bucket) {
            Bucket.DAY -> date
            Bucket.WEEK -> date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            Bucket.MONTH -> date.withDayOfMonth(1)
        }
        val grouped = inPeriod.groupBy { key(it.transactionDate.toLocalDate(zone)) }
        val series = generateSequence(key(first)) {
            when (bucket) {
                Bucket.DAY -> it.plusDays(1)
                Bucket.WEEK -> it.plusWeeks(1)
                Bucket.MONTH -> it.plusMonths(1)
            }
        }.takeWhile { !it.isAfter(last) }.map { start ->
            val t = totals(grouped[start].orEmpty(), currency, rates)
            PeriodPoint(start, t.income, t.expense)
        }.toList()

        return Analytics(sum, categories, series, bucket)
    }
}
