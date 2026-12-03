package com.fintrack.domain.model

enum class TransactionType { INCOME, EXPENSE }

data class Transaction(
    val id: Long = 0,
    val title: String,
    val amountMinor: Long,
    val type: TransactionType,
    val categoryId: Long,
    val description: String? = null,
    val currencyCode: String,
    val transactionDate: Long,
    val createdAt: Long,
)

data class Category(
    val id: Long = 0,
    val name: String,
    val icon: String,
    val color: String,
    val type: TransactionType,
    val isDefault: Boolean = false,
)

data class Budget(
    val id: Long = 0,
    val name: String,
    val amountMinor: Long,
    val currencyCode: String,
    val categoryId: Long?,
    val year: Int,
    val month: Int,
    val createdAt: Long,
)

data class ExchangeRate(
    val baseCurrency: String,
    val targetCurrency: String,
    val rate: Double,
    val updatedAt: Long,
)

enum class ThemeMode { LIGHT, DARK, SYSTEM }

data class AppSettings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val mainCurrency: String = "KGS",
    val notificationsEnabled: Boolean = true,
    val dailyReminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val syncEnabled: Boolean = true,
)

val SUPPORTED_CURRENCIES = listOf("KGS", "USD", "EUR", "RUB", "KZT", "CNY", "GBP", "TRY")
