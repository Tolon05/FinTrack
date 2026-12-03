package com.fintrack.notification

import com.fintrack.datastore.SettingsDataStore
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.CalculateBudgetProgressUseCase
import com.fintrack.domain.usecase.FindBudgetAlertsUseCase
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Singleton
class BudgetAlertsImpl @Inject constructor(
    private val budgets: BudgetRepository,
    private val transactions: TransactionRepository,
    private val rates: ExchangeRateRepository,
    private val store: SettingsDataStore,
    private val progress: CalculateBudgetProgressUseCase,
    private val find: FindBudgetAlertsUseCase,
    private val notifier: Notifier,
) : BudgetAlerts {
    private val mutex = Mutex()

    override suspend fun check() = mutex.withLock {
        if (!store.settings.first().notificationsEnabled || !notifier.canNotify()) return@withLock
        val now = YearMonth.now()
        val items = transactions.observeAll().first()
        val currentRates = rates.observeRates().first()
        val list = budgets.observeAll().first()
            .filter { it.year == now.year && it.month == now.monthValue }
            .map { progress(it, items, currentRates) }
        val (alerts, keys) = find(list, store.sentAlerts())
        alerts.forEach {
            val title = if (it.threshold >= 100) "Бюджет превышен или израсходован" else "Использовано 80% бюджета"
            notifier.show(it.key.hashCode(), title, "${it.progress.budget.name}: ${it.progress.percent.toInt()}%")
        }
        store.addSentAlerts(keys)
    }
}
