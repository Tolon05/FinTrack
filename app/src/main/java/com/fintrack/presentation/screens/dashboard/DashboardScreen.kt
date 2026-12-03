package com.fintrack.presentation.screens.dashboard

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.model.TransactionType
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.DashboardViewModel
import com.fintrack.utils.Money

@Composable
fun DashboardScreen(
    onAdd: (TransactionType) -> Unit,
    onOpen: (Long) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    StateContent(state, onRetry = { viewModel.retry.value++ }) { data ->
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Общий баланс")
                        Text(Money.format(data.balance, data.currency), style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(8.dp))
                        Text("Доходы за месяц: ${Money.format(data.month.income, data.currency)}")
                        Text("Расходы за месяц: ${Money.format(data.month.expense, data.currency)}")
                        SkippedWarning(data.skipped)
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onAdd(TransactionType.INCOME) }, Modifier.weight(1f).testTag("add_income")) { Text("+ Доход") }
                    Button(onClick = { onAdd(TransactionType.EXPENSE) }, Modifier.weight(1f).testTag("add_expense")) { Text("+ Расход") }
                }
            }
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Бюджет месяца", style = MaterialTheme.typography.titleMedium)
                        data.budget?.let { BudgetBar(it) } ?: Text("Общий бюджет не задан")
                    }
                }
            }
            item {
                Text("Операций за месяц: ${data.count}")
                data.topCategory?.let { Text("Больше всего расходов: $it") }
            }
            item { Text("Последние операции", style = MaterialTheme.typography.titleMedium) }
            if (data.recent.isEmpty()) item { Text("Операций пока нет") }
            items(data.recent, key = { it.id }) { t -> TransactionRow(t, data.categories[t.categoryId]) { onOpen(t.id) } }
        }
    }
}
