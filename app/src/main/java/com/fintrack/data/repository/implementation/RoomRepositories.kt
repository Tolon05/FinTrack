package com.fintrack.data.repository.implementation

import androidx.room.withTransaction
import com.fintrack.data.local.dao.*
import com.fintrack.data.local.database.FinTrackDatabase
import com.fintrack.data.local.entity.ExchangeRateEntity
import com.fintrack.data.mapper.toDomain
import com.fintrack.data.mapper.toEntity
import com.fintrack.data.remote.api.ExchangeRateApi
import com.fintrack.domain.model.*
import com.fintrack.domain.repository.*
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.map

class TransactionRepositoryImpl @Inject constructor(private val dao: TransactionDao) : TransactionRepository {
    override fun observeAll() = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override fun observeById(id: Long) = dao.observeById(id).map { it?.toDomain() }
    override suspend fun save(transaction: Transaction) = dao.upsert(transaction.toEntity())
    override suspend fun delete(id: Long) = dao.delete(id)
}

class CategoryRepositoryImpl @Inject constructor(private val dao: CategoryDao) : CategoryRepository {
    override fun observeAll() = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun getById(id: Long) = dao.getById(id)?.toDomain()
    override suspend fun save(category: Category) = dao.upsert(category.toEntity())
    override suspend fun isUsed(id: Long) = dao.isUsed(id)
    override suspend fun delete(id: Long) = dao.delete(id)
}

class BudgetRepositoryImpl @Inject constructor(private val dao: BudgetDao) : BudgetRepository {
    override fun observeAll() = dao.observeAll().map { list -> list.map { it.toDomain() } }
    override suspend fun save(budget: Budget) = dao.upsert(budget.toEntity())
    override suspend fun delete(id: Long) = dao.delete(id)
}

class ExchangeRateRepositoryImpl @Inject constructor(
    private val api: ExchangeRateApi,
    private val dao: ExchangeRateDao,
) : ExchangeRateRepository {
    override fun observeRates() = dao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun refresh(): Result<Unit> = try {
        val response = api.latest(BASE)
        check(response.result == "success" && response.rates.isNotEmpty()) { "API error" }
        val updated = if (response.timeLastUpdateUnix > 0) response.timeLastUpdateUnix * 1000
        else System.currentTimeMillis()
        dao.insertAll(
            response.rates.filterKeys { it in SUPPORTED_CURRENCIES }.map { (code, rate) ->
                ExchangeRateEntity(baseCurrency = response.baseCode, targetCurrency = code, rate = rate, updatedAt = updated)
            },
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    private companion object {
        const val BASE = "USD"
    }
}

class DataCleanerImpl @Inject constructor(private val db: FinTrackDatabase) : DataCleaner {
    override suspend fun clearFinancialData() = db.withTransaction {
        db.transactions().clear()
        db.budgets().clear()
        db.categories().clearCustom()
    }
}
