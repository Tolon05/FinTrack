package com.fintrack.presentation.screens.budgets

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.model.*
import com.fintrack.domain.usecase.ValidationError
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.BudgetsViewModel
import com.fintrack.utils.Money

@Composable
fun BudgetsScreen(viewModel: BudgetsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val month by viewModel.month.collectAsStateWithLifecycle()
    val currency by viewModel.currency.collectAsStateWithLifecycle()
    val categories by viewModel.expenseCategories.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Budget?>(null) }
    var deleting by remember { mutableStateOf<Budget?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Бюджеты", style = MaterialTheme.typography.headlineSmall)
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            TextButton(onClick = { viewModel.month.value = month.minusMonths(1) }) { Text("←") }
            Text("%02d.%d".format(month.monthValue, month.year))
            TextButton(onClick = { viewModel.month.value = month.plusMonths(1) }) { Text("→") }
        }
        Button(onClick = {
            viewModel.error.value = null
            editing = Budget(0, "", 0, currency, null, month.year, month.monthValue, System.currentTimeMillis())
        }) { Text("Создать бюджет") }
        StateContent(state, { viewModel.retry.value++ }, "На этот месяц бюджетов нет") { data ->
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(data.items, key = { it.budget.id }) { p ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(p.budget.name, style = MaterialTheme.typography.titleMedium)
                            Text(p.budget.categoryId?.let { data.categories[it]?.name } ?: "Общий бюджет")
                            BudgetBar(p)
                            Row {
                                TextButton(onClick = { viewModel.error.value = null; editing = p.budget }) { Text("Изменить") }
                                TextButton(onClick = { deleting = p.budget }) { Text("Удалить") }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { budget ->
        var name by remember(budget) { mutableStateOf(budget.name) }
        var amount by remember(budget) { mutableStateOf(if (budget.amountMinor > 0) Money.toInput(budget.amountMinor) else "") }
        var code by remember(budget) { mutableStateOf(budget.currencyCode) }
        var category by remember(budget) { mutableStateOf(budget.categoryId) }
        AlertDialog(
            onDismissRequest = { editing = null },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.save(
                        budget.copy(name = name.trim(), amountMinor = Money.parse(amount) ?: 0, currencyCode = code, categoryId = category),
                    ) { editing = null }
                }) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Отмена") } },
            title = { Text("Бюджет") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Название") }, singleLine = true)
                    OutlinedTextField(
                        amount, { amount = it }, label = { Text("Сумма") }, singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                    Dropdown("Валюта", code, SUPPORTED_CURRENCIES.map { c -> c to { code = c } })
                    Dropdown(
                        "Категория", categories.firstOrNull { it.id == category }?.name ?: "общий",
                        listOf<Pair<String, () -> Unit>>("общий" to { category = null }) +
                            categories.map { c -> c.name to { category = c.id } },
                    )
                    error?.let {
                        Text(
                            when (it) {
                                ValidationError.EMPTY_TITLE -> "Введите название"
                                ValidationError.DUPLICATE_BUDGET -> "Такой бюджет на этот месяц уже есть"
                                else -> "Сумма должна быть больше нуля"
                            },
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
        )
    }
    deleting?.let { b -> ConfirmDialog("Удалить бюджет «${b.name}»?", { deleting = null }) { viewModel.delete(b.id) } }
}
