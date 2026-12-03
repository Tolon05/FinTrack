package com.fintrack.domain.repository

import com.fintrack.domain.model.*
import kotlinx.coroutines.flow.Flow

interface TransactionRepository {
    fun observeAll(): Flow<List<Transaction>>
    fun observeById(id: Long): Flow<Transaction?>
    suspend fun save(transaction: Transaction): Long
    suspend fun delete(id: Long)
}

interface CategoryRepository {
    fun observeAll(): Flow<List<Category>>
    suspend fun getById(id: Long): Category?
    suspend fun save(category: Category): Long
    suspend fun isUsed(id: Long): Boolean
    suspend fun delete(id: Long)
}

interface BudgetRepository {
    fun observeAll(): Flow<List<Budget>>
    suspend fun save(budget: Budget): Long
    suspend fun delete(id: Long)
}

interface ExchangeRateRepository {
    fun observeRates(): Flow<List<ExchangeRate>>
    suspend fun refresh(): Result<Unit>
}

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun update(transform: (AppSettings) -> AppSettings)
}

/** Sends budget alerts after financial data changes. */
interface BudgetAlerts {
    suspend fun check()
}

interface DataCleaner {
    suspend fun clearFinancialData()
}
