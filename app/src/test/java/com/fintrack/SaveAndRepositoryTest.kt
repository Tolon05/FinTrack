package com.fintrack

import com.fintrack.data.local.dao.TransactionDao
import com.fintrack.data.local.entity.TransactionEntity
import com.fintrack.data.repository.implementation.TransactionRepositoryImpl
import com.fintrack.domain.model.Transaction
import com.fintrack.domain.model.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

private class FakeDao : TransactionDao {
    private val rows = MutableStateFlow(emptyList<TransactionEntity>())
    override fun observeAll() = rows
    override fun observeById(id: Long) = rows.map { list -> list.firstOrNull { it.id == id } }
    override suspend fun upsert(entity: TransactionEntity): Long {
        rows.value = rows.value.filter { it.id != entity.id } + entity
        return entity.id
    }
    override suspend fun delete(id: Long) { rows.value = rows.value.filter { it.id != id } }
    override suspend fun clear() { rows.value = emptyList() }
}

class SaveAndRepositoryTest {
    @Test fun repositorySavesAndDeletes() = runBlocking {
        val repository = TransactionRepositoryImpl(FakeDao())
        val item = Transaction(1, "Обед", 250_00, TransactionType.EXPENSE, 1, null, "KGS", 10, 10)
        repository.save(item)
        assertEquals(listOf(item), repository.observeAll().first())
        repository.delete(1)
        assertEquals(emptyList<Transaction>(), repository.observeAll().first())
    }
}
