package com.fintrack.presentation.screens.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fintrack.BuildConfig
import com.fintrack.domain.model.*
import com.fintrack.domain.usecase.ConvertCurrencyUseCase
import com.fintrack.presentation.components.*
import com.fintrack.presentation.viewmodel.SettingsViewModel
import com.fintrack.utils.Money

@Composable
fun SettingsScreen(onCategories: () -> Unit, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val refreshing by viewModel.refreshing.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) viewModel.message.value = "Разрешите уведомления в настройках Android"
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        uri?.let(viewModel::export)
    }
    fun askPermission() {
        if (Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    StateContent(state, { viewModel.retry.value++ }) { data ->
        val s = data.settings
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Настройки", style = MaterialTheme.typography.headlineSmall)
            message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }

            Section("Тема")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(ThemeMode.LIGHT to "Светлая", ThemeMode.DARK to "Тёмная", ThemeMode.SYSTEM to "Системная").forEach { (mode, name) ->
                    FilterChip(
                        s.theme == mode, { viewModel.update { it.copy(theme = mode) } }, { Text(name) },
                        Modifier.testTag("theme_${mode.name}"),
                    )
                }
            }

            Section("Валюта")
            Dropdown("Основная валюта", s.mainCurrency, SUPPORTED_CURRENCIES.map { c -> c to { viewModel.update { it.copy(mainCurrency = c) }; Unit } })
            Converter(data.rates, s.mainCurrency)
            OutlinedButton(onClick = { viewModel.refresh() }, enabled = !refreshing) { Text("Обновить курсы") }

            Section("Уведомления и синхронизация")
            Toggle("Уведомления", s.notificationsEnabled) { on ->
                if (on) askPermission()
                viewModel.update { it.copy(notificationsEnabled = on) }
            }
            Toggle("Ежедневное напоминание", s.dailyReminderEnabled) { on ->
                if (on) askPermission()
                viewModel.update { it.copy(dailyReminderEnabled = on) }
            }
            Dropdown("Время напоминания", "${s.reminderHour}:00", (0..23).map { h -> "$h:00" to { viewModel.update { it.copy(reminderHour = h) }; Unit } })
            Toggle("Фоновое обновление курсов", s.syncEnabled) { on -> viewModel.update { it.copy(syncEnabled = on) } }

            Section("Управление данными")
            OutlinedButton(onClick = onCategories) { Text("Категории") }
            OutlinedButton(onClick = { export.launch("fintrack.csv") }) { Text("Экспорт операций в CSV") }
            OutlinedButton(onClick = { confirm = true }) { Text("Удалить все финансовые данные") }

            Section("О приложении")
            Text("FinTrack ${BuildConfig.VERSION_NAME} — учёт личных финансов")
            Text("Курсы валют: Rates By Exchange Rate API (exchangerate-api.com)")
        }
    }
    if (confirm) {
        ConfirmDialog("Удалить все операции, бюджеты и свои категории? Это необратимо.", { confirm = false }) { viewModel.clearData() }
    }
}

@Composable
private fun Section(title: String) {
    HorizontalDivider()
    Text(title, style = MaterialTheme.typography.titleMedium)
}

@Composable
private fun Toggle(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(title)
        Switch(checked, onChange)
    }
}

@Composable
private fun Converter(rates: List<ExchangeRate>, main: String) {
    val convert = remember { ConvertCurrencyUseCase() }
    var amount by remember { mutableStateOf("1") }
    var from by remember { mutableStateOf("USD") }
    var to by remember(main) { mutableStateOf(main) }

    OutlinedTextField(
        amount, { amount = it }, label = { Text("Конвертер: сумма") }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Dropdown("Из", from, SUPPORTED_CURRENCIES.map { c -> c to { from = c } })
        Dropdown("В", to, SUPPORTED_CURRENCIES.map { c -> c to { to = c } })
    }
    val result = Money.parse(amount)?.let { convert(it, from, to, rates) }
    Text(result?.let { "Результат: ${Money.format(it, to)}" } ?: "Нет курса или неверная сумма")
    val unit = convert(100_00, from, to, rates)
    if (unit != null && from != to) Text("100 $from = ${Money.format(unit, to)}")
    rates.maxOfOrNull { it.updatedAt }?.let { Text("Курс от ${formatDateTime(it)}") }
}
