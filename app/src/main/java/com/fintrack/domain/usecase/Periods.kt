package com.fintrack.domain.usecase

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId

/** Half-open interval [start, end) in epoch milliseconds. */
data class DateRange(val start: Long, val end: Long) {
    operator fun contains(time: Long): Boolean = time >= start && time < end

    companion object {
        /** Both dates are inclusive. */
        fun of(first: LocalDate, last: LocalDate, zone: ZoneId) = DateRange(
            first.atStartOfDay(zone).toInstant().toEpochMilli(),
            last.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli(),
        )

        fun month(month: YearMonth, zone: ZoneId) = of(month.atDay(1), month.atEndOfMonth(), zone)
    }
}

fun Long.toLocalDate(zone: ZoneId): LocalDate = Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

enum class AnalyticsPeriod { LAST_7_DAYS, CURRENT_MONTH, PREVIOUS_MONTH, CURRENT_YEAR, CUSTOM }

/** Returns the inclusive first and last day of the period. */
fun AnalyticsPeriod.dates(today: LocalDate, custom: Pair<LocalDate, LocalDate>? = null): Pair<LocalDate, LocalDate> =
    when (this) {
        AnalyticsPeriod.LAST_7_DAYS -> today.minusDays(6) to today
        AnalyticsPeriod.CURRENT_MONTH -> YearMonth.from(today).let { it.atDay(1) to it.atEndOfMonth() }
        AnalyticsPeriod.PREVIOUS_MONTH -> YearMonth.from(today).minusMonths(1).let { it.atDay(1) to it.atEndOfMonth() }
        AnalyticsPeriod.CURRENT_YEAR -> LocalDate.of(today.year, 1, 1) to LocalDate.of(today.year, 12, 31)
        AnalyticsPeriod.CUSTOM -> custom ?: (today to today)
    }
