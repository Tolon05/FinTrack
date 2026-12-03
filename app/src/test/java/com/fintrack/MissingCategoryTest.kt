package com.fintrack

import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class MissingCategoryTest {
    @Test fun doesNotSaveWithUnknownCategory() = runBlocking {
        var saved = 0
        val transactions = object : TransactionRepository {
            override fun observeAll() = flowOf(emptyList<Transaction>())
            override fun observeById(id: Long) = flowOf<Transaction?>(null)
            override suspend fun save(transaction: Transaction): Long { saved++; return 1 }
            override suspend fun delete(id: Long) = Unit
        }
        val categories = object : CategoryRepository {
            override fun observeAll() = flowOf(emptyList<Category>())
            override suspend fun getById(id: Long): Category? = null
            override suspend fun save(category: Category) = 0L
            override suspend fun isUsed(id: Long) = false
            override suspend fun delete(id: Long) = Unit
        }
        val alerts = object : BudgetAlerts { override suspend fun check() = Unit }
        val save = SaveTransactionUseCase(transactions, categories, ValidateTransactionUseCase(), alerts)
        val errors = save(Transaction(0, "Обед", 100, TransactionType.EXPENSE, 99, null, "KGS", 0, 0))
        assertEquals(setOf(ValidationError.NO_CATEGORY), errors)
        assertEquals(0, saved)
    }
}
