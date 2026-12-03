package com.fintrack.data.mapper

import com.fintrack.data.local.entity.*
import com.fintrack.domain.model.*

fun TransactionEntity.toDomain() =
    Transaction(id, title, amountMinor, type, categoryId, description, currencyCode, transactionDate, createdAt)

fun Transaction.toEntity() =
    TransactionEntity(id, title, amountMinor, type, categoryId, description, currencyCode, transactionDate, createdAt)

fun CategoryEntity.toDomain() = Category(id, name, icon, color, type, isDefault)
fun Category.toEntity() = CategoryEntity(id, name, icon, color, type, isDefault)

fun BudgetEntity.toDomain() = Budget(id, name, amountMinor, currencyCode, categoryId, year, month, createdAt)
fun Budget.toEntity() = BudgetEntity(id, name, amountMinor, currencyCode, categoryId, year, month, createdAt)

fun ExchangeRateEntity.toDomain() = ExchangeRate(baseCurrency, targetCurrency, rate, updatedAt)
