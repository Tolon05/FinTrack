package com.fintrack.presentation.screens.transactions

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.model.TransactionType
import com.fintrack.domain.usecase.DateRange
import com.fintrack.domain.usecase.SortOrder
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.TransactionsViewModel
import java.time.LocalDate
import java.time.ZoneId

private val sortNames = mapOf(
    SortOrder.DATE_DESC to "новые", SortOrder.DATE_ASC to "старые",
    SortOrder.AMOUNT_DESC to "сумма ↓", SortOrder.AMOUNT_ASC to "сумма ↑",
)

@Composable
fun TransactionsScreen(onAdd: () -> Unit, onOpen: (Long) -> Unit, viewModel: TransactionsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val categories by viewModel.allCategories.collectAsStateWithLifecycle()
    var pickDate by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        Column {
            Text("Транзакции", Modifier.padding(16.dp), style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                filter.query, { q -> viewModel.update { it.copy(query = q) } },
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                label = { Text("Поиск по названию") }, singleLine = true,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Dropdown(
                    "Тип", when (filter.type) { TransactionType.INCOME -> "доходы"; TransactionType.EXPENSE -> "расходы"; null -> "все" },
                    listOf<Pair<String, () -> Unit>>(
                        "все" to { viewModel.update { it.copy(type = null) } },
                        "доходы" to { viewModel.update { it.copy(type = TransactionType.INCOME) } },
                        "расходы" to { viewModel.update { it.copy(type = TransactionType.EXPENSE) } },
                    ),
                )
                Dropdown(
                    "Категория", categories.firstOrNull { it.id == filter.categoryId }?.name ?: "все",
                    listOf<Pair<String, () -> Unit>>("все" to { viewModel.update { it.copy(categoryId = null) } }) +
                        categories.map { c -> c.name to { viewModel.update { it.copy(categoryId = c.id) } } },
                )
                Dropdown(
                    "Дата", if (filter.range == null) "все" else "выбрана",
                    listOf<Pair<String, () -> Unit>>(
                        "все" to { viewModel.update { it.copy(range = null) } },
                        "выбрать день" to { pickDate = true },
                    ),
                )
                Dropdown(
                    "Сортировка", sortNames.getValue(filter.sort),
                    sortNames.map { (order, name) -> name to { viewModel.update { it.copy(sort = order) } } },
                )
            }
            StateContent(state, { viewModel.retry.value++ }, "Операции не найдены") { data ->
                LazyColumn(contentPadding = PaddingValues(bottom = 88.dp)) {
                    items(data.items, key = { it.id }) { t -> TransactionRow(t, data.categories[t.categoryId]) { onOpen(t.id) } }
                }
            }
        }
        FloatingActionButton(onAdd, Modifier.align(Alignment.BottomEnd).padding(16.dp)) {
            Icon(Icons.Filled.Add, "Добавить операцию")
        }
    }
    if (pickDate) {
        DateDialog(LocalDate.now(), { pickDate = false }) { day ->
            viewModel.update { it.copy(range = DateRange.of(day, day, ZoneId.systemDefault())) }
        }
    }
}
