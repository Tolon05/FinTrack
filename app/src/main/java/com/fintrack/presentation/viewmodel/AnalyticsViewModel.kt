package com.fintrack.presentation.viewmodel

import androidx.lifecycle.ViewModel
import com.fintrack.domain.model.Category
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.*

data class PeriodSelection(
    val period: AnalyticsPeriod = AnalyticsPeriod.CURRENT_MONTH,
    val custom: Pair<LocalDate, LocalDate>? = null,
    val bucket: Bucket? = null,
)

data class AnalyticsData(val analytics: Analytics, val categories: Map<Long, Category>, val currency: String)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val rates: ExchangeRateRepository,
    private val settings: SettingsRepository,
    private val build: BuildAnalyticsUseCase,
) : ViewModel() {
    val retry = MutableStateFlow(0)
    private val _selection = MutableStateFlow(PeriodSelection())
    val selection = _selection.asStateFlow()

    val state = asUiState(
        retry,
        isEmpty = { d: AnalyticsData -> d.analytics.totals.let { it.income == 0L && it.expense == 0L && it.skipped == 0 } },
    ) {
        val data = combine(transactions.observeAll(), categories.observeAll(), rates.observeRates()) { t, c, r -> Triple(t, c, r) }
        combine(data, settings.settings, _selection) { (items, cats, r), s, sel ->
            val (first, last) = sel.period.dates(LocalDate.now(), sel.custom)
            AnalyticsData(
                build(items, first, last, s.mainCurrency, r, ZoneId.systemDefault(), sel.bucket),
                cats.associateBy { it.id },
                s.mainCurrency,
            )
        }
    }

    fun select(transform: (PeriodSelection) -> PeriodSelection) = _selection.update(transform)
}
