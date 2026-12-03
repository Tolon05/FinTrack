package com.fintrack.presentation.screens.analytics

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.usecase.AnalyticsPeriod
import com.fintrack.domain.usecase.Bucket
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.AnalyticsViewModel
import com.fintrack.ui.theme.ExpenseColor
import com.fintrack.ui.theme.IncomeColor
import com.fintrack.utils.Money
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val periodNames = mapOf(
    AnalyticsPeriod.LAST_7_DAYS to "7 дней", AnalyticsPeriod.CURRENT_MONTH to "Этот месяц",
    AnalyticsPeriod.PREVIOUS_MONTH to "Прошлый месяц", AnalyticsPeriod.CURRENT_YEAR to "Этот год",
    AnalyticsPeriod.CUSTOM to "Свой период",
)
private val bucketNames = mapOf(Bucket.DAY to "по дням", Bucket.WEEK to "по неделям", Bucket.MONTH to "по месяцам")
private val day = DateTimeFormatter.ofPattern("dd.MM.yy")

@Composable
fun AnalyticsScreen(viewModel: AnalyticsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val selection by viewModel.selection.collectAsStateWithLifecycle()
    var picking by remember { mutableStateOf(0) }
    var first by remember { mutableStateOf(LocalDate.now()) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Аналитика", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            periodNames.forEach { (period, name) ->
                FilterChip(selection.period == period, {
                    if (period == AnalyticsPeriod.CUSTOM) picking = 1 else viewModel.select { it.copy(period = period) }
                }, { Text(name) })
            }
        }
        Dropdown(
            "Группировка", selection.bucket?.let { bucketNames[it] } ?: "авто",
            listOf<Pair<String, () -> Unit>>("авто" to { viewModel.select { it.copy(bucket = null) } }) +
                bucketNames.map { (b, n) -> n to { viewModel.select { it.copy(bucket = b) } } },
        )
        StateContent(state, { viewModel.retry.value++ }, "За этот период операций нет") { data ->
            val a = data.analytics
            fun money(v: Long) = Money.format(v, data.currency)
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Доходы: ${money(a.totals.income)}", color = IncomeColor)
                Text("Расходы: ${money(a.totals.expense)}", color = ExpenseColor)
                Text("Разница: ${money(a.totals.balance)}")
                SkippedWarning(a.totals.skipped)

                Text("Расходы по категориям", style = MaterialTheme.typography.titleMedium)
                if (a.byCategory.isEmpty()) Text("Расходов нет")
                else {
                    Box(Modifier.fillMaxWidth(), Alignment.Center) {
                        PieChart(a.byCategory.map { s ->
                            s.share.toFloat() to (data.categories[s.categoryId]?.let { parseColor(it.color) } ?: Color.Gray)
                        })
                    }
                    a.byCategory.forEachIndexed { i, s ->
                        val category = data.categories[s.categoryId]
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CategoryBadge(category)
                            Text("${i + 1}. ${category?.name.orEmpty()}: ${money(s.amount)} (${(s.share * 100).toInt()}%)")
                        }
                    }
                }

                val range = "${day.format(a.series.first().start)} – ${day.format(a.series.last().start)}, ${bucketNames[a.bucket]}"
                Text("Доходы и расходы", style = MaterialTheme.typography.titleMedium)
                BarChart(a.series.map { it.income to it.expense }, IncomeColor, ExpenseColor)
                Text("$range. Максимум: ${money(a.series.maxOf { maxOf(it.income, it.expense) })}")
                Text("Изменение расходов", style = MaterialTheme.typography.titleMedium)
                LineChart(a.series.map { it.expense }, ExpenseColor)
                Text("$range. Максимум: ${money(a.series.maxOf { it.expense })}")
            }
        }
    }
    if (picking == 1) {
        // The first dialog closes itself, so the second is opened from onPick.
        DateDialog(LocalDate.now(), { if (picking == 1) picking = 0 }) { first = it; picking = 2 }
    }
    if (picking == 2) {
        DateDialog(first, { picking = 0 }) { second ->
            val range = if (second.isBefore(first)) second to first else first to second
            viewModel.select { it.copy(period = AnalyticsPeriod.CUSTOM, custom = range) }
        }
    }
}
