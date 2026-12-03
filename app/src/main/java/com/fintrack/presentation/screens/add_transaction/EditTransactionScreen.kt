package com.fintrack.presentation.screens.add_transaction

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.domain.model.*
import com.fintrack.domain.usecase.ValidationError
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.EditTransactionViewModel
import java.time.Instant
import java.time.ZoneId

@Composable
fun EditTransactionScreen(onBack: () -> Unit, viewModel: EditTransactionViewModel = hiltViewModel()) {
    val form by viewModel.form.collectAsStateWithLifecycle()
    val categories by viewModel.categories.collectAsStateWithLifecycle()
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    val local = Instant.ofEpochMilli(form.date).atZone(ZoneId.systemDefault())

    LaunchedEffect(form.saved) { if (form.saved) onBack() }

    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TextButton(onClick = onBack) { Text("← Назад") }
        Text(if (viewModel.isEditing) "Редактирование" else "Новая операция", style = MaterialTheme.typography.headlineSmall)
        OutlinedTextField(
            form.title, { v -> viewModel.update { it.copy(title = v) } },
            Modifier.fillMaxWidth().testTag("title"), label = { Text("Название") }, singleLine = true,
            isError = ValidationError.EMPTY_TITLE in form.errors,
        )
        if (ValidationError.EMPTY_TITLE in form.errors) ErrorText("Введите название")
        OutlinedTextField(
            form.amount, { v -> viewModel.update { it.copy(amount = v) } },
            Modifier.fillMaxWidth().testTag("amount"), label = { Text("Сумма") }, singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            isError = ValidationError.INVALID_AMOUNT in form.errors,
        )
        if (ValidationError.INVALID_AMOUNT in form.errors) ErrorText("Сумма должна быть больше нуля")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(TransactionType.INCOME to "Доход", TransactionType.EXPENSE to "Расход").forEach { (type, label) ->
                FilterChip(
                    selected = form.type == type,
                    onClick = { viewModel.update { it.copy(type = type, categoryId = if (it.type == type) it.categoryId else null) } },
                    label = { Text(label) },
                )
            }
        }
        if (ValidationError.NO_TYPE in form.errors) ErrorText("Выберите тип операции")
        Box(Modifier.testTag("category")) {
            Dropdown(
                "Категория", categories.firstOrNull { it.id == form.categoryId }?.name ?: "не выбрана",
                categories.filter { it.type == form.type }.map { c -> c.name to { viewModel.update { it.copy(categoryId = c.id) } } },
            )
        }
        if (ValidationError.NO_CATEGORY in form.errors) ErrorText("Выберите категорию")
        Dropdown("Валюта", form.currency, SUPPORTED_CURRENCIES.map { code -> code to { viewModel.update { it.copy(currency = code) } } })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { pickDate = true }) { Text("Дата: ${formatDateTime(form.date).substringBefore(' ')}") }
            OutlinedButton(onClick = { pickTime = true }) { Text("Время: ${formatDateTime(form.date).substringAfter(' ')}") }
        }
        OutlinedTextField(
            form.description, { v -> viewModel.update { it.copy(description = v) } },
            Modifier.fillMaxWidth(), label = { Text("Описание") }, minLines = 2,
        )
        form.message?.let { ErrorText(it) }
        Button(onClick = viewModel::submit, enabled = !form.saving, modifier = Modifier.fillMaxWidth().testTag("save")) {
            Text("Сохранить")
        }
    }

    if (pickDate) {
        DateDialog(local.toLocalDate(), { pickDate = false }) { day ->
            viewModel.update { it.copy(date = day.atTime(local.toLocalTime()).atZone(local.zone).toInstant().toEpochMilli()) }
        }
    }
    if (pickTime) {
        TimeDialog(local.hour, local.minute, { pickTime = false }) { h, m ->
            viewModel.update { it.copy(date = local.withHour(h).withMinute(m).toInstant().toEpochMilli()) }
        }
    }
}

@Composable
private fun ErrorText(text: String) = Text(text, color = MaterialTheme.colorScheme.error)
