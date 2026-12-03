package com.fintrack.presentation.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class SettingsData(val settings: AppSettings, val rates: List<ExchangeRate>)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val rates: ExchangeRateRepository,
    private val transactions: TransactionRepository,
    private val categories: CategoryRepository,
    private val cleaner: DataCleaner,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val retry = MutableStateFlow(0)
    val message = MutableStateFlow<String?>(null)
    val refreshing = MutableStateFlow(false)

    val state = asUiState(retry) {
        combine(settingsRepository.settings, rates.observeRates(), ::SettingsData)
    }

    init {
        viewModelScope.launch {
            if (rates.observeRates().first().isEmpty()) refresh()
        }
    }

    fun update(transform: (AppSettings) -> AppSettings) = viewModelScope.launch { settingsRepository.update(transform) }

    fun refresh() = viewModelScope.launch {
        refreshing.value = true
        message.value = if (rates.refresh().isSuccess) "Курсы обновлены"
        else "Не удалось обновить курсы. Используются сохранённые."
        refreshing.value = false
    }

    fun clearData() = viewModelScope.launch {
        cleaner.clearFinancialData()
        message.value = "Данные удалены"
    }

    fun export(uri: Uri) = viewModelScope.launch {
        val result = runCatching {
            val names = categories.observeAll().first().associate { it.id to it.name }
            val items = transactions.observeAll().first()
            // Quote every field and neutralise spreadsheet formulas.
            fun cell(v: String): String {
                val safe = if (v.firstOrNull() in listOf('=', '+', '-', '@')) "'$v" else v
                return "\"" + safe.replace("\"", "\"\"") + "\""
            }
            val csv = buildString {
                appendLine("date,title,amount,currency,type,category,description")
                items.forEach { t ->
                    appendLine(
                        listOf(
                            Instant.ofEpochMilli(t.transactionDate).toString(), t.title,
                            java.math.BigDecimal.valueOf(t.amountMinor, 2).toPlainString(), t.currencyCode,
                            t.type.name, names[t.categoryId].orEmpty(), t.description.orEmpty(),
                        ).joinToString(",") { cell(it) },
                    )
                }
            }
            withContext(Dispatchers.IO) {
                checkNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(csv.toByteArray()) }
            }
        }
        message.value = if (result.isSuccess) "Файл сохранён" else "Не удалось сохранить файл"
    }
}
