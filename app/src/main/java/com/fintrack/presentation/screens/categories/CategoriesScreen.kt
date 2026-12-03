package com.fintrack.presentation.screens.categories

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.model.*
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.CategoriesViewModel
import com.fintrack.utils.Money

@Composable
fun CategoriesScreen(onBack: () -> Unit, viewModel: CategoriesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<Category?>(null) }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onClick = onBack) { Text("← Назад") }
        Text("Категории", style = MaterialTheme.typography.headlineSmall)
        Button(onClick = { editing = Category(0, "", "other", categoryColors.first(), TransactionType.EXPENSE) }) {
            Text("Создать категорию")
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        StateContent(state, { viewModel.retry.value++ }) { data ->
            LazyColumn {
                items(data.categories, key = { it.id }) { c ->
                    ListItem(
                        leadingContent = { CategoryBadge(c) },
                        headlineContent = { Text(c.name) },
                        supportingContent = {
                            Text(
                                if (c.type == TransactionType.INCOME) "Доход"
                                else "Расход · за месяц ${Money.format(data.spent[c.id] ?: 0, data.currency)}",
                            )
                        },
                        trailingContent = {
                            Row {
                                IconButton(onClick = { editing = c }) { Icon(Icons.Filled.Edit, "Изменить") }
                                IconButton(onClick = { viewModel.delete(c) }) { Icon(Icons.Filled.Delete, "Удалить") }
                            }
                        },
                    )
                }
            }
        }
    }

    editing?.let { category ->
        var draft by remember(category) { mutableStateOf(category) }
        AlertDialog(
            onDismissRequest = { editing = null },
            confirmButton = {
                TextButton(
                    enabled = draft.name.isNotBlank(),
                    onClick = { viewModel.save(draft.copy(name = draft.name.trim())); editing = null },
                ) { Text("Сохранить") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Отмена") } },
            title = { Text("Категория") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(draft.name, { draft = draft.copy(name = it) }, label = { Text("Название") }, singleLine = true)
                    // The type of an existing category is fixed so that old records stay consistent.
                    if (category.id == 0L) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(draft.type == TransactionType.EXPENSE, { draft = draft.copy(type = TransactionType.EXPENSE) }, { Text("Расход") })
                            FilterChip(draft.type == TransactionType.INCOME, { draft = draft.copy(type = TransactionType.INCOME) }, { Text("Доход") })
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        categoryIcons.forEach { (key, icon) ->
                            FilledIconToggleButton(draft.icon == key, { draft = draft.copy(icon = key) }) { Icon(icon, key) }
                        }
                    }
                    Row(Modifier.horizontalScroll(rememberScrollState())) {
                        categoryColors.forEach { hex ->
                            RadioButton(
                                draft.color == hex, { draft = draft.copy(color = hex) },
                                colors = RadioButtonDefaults.colors(selectedColor = parseColor(hex), unselectedColor = parseColor(hex)),
                            )
                        }
                    }
                }
            },
        )
    }
}
