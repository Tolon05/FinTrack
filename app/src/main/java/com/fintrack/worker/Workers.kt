package com.fintrack.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.fintrack.datastore.SettingsDataStore
import com.fintrack.domain.repository.*
import com.fintrack.domain.usecase.*
import com.fintrack.notification.Notifier
import com.fintrack.utils.Money
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.first

@HiltWorker
class SyncRatesWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val repository: ExchangeRateRepository,
    private val alerts: BudgetAlerts,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (repository.refresh().isFailure) return if (runAttemptCount < 3) Result.retry() else Result.failure()
        alerts.check()
        return Result.success()
    }
}

@HiltWorker
class DailyReminderWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val notifier: Notifier,
    private val settings: SettingsRepository,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val s = settings.settings.first()
        if (s.notificationsEnabled && s.dailyReminderEnabled) {
            notifier.show(1, "FinTrack", "Не забудьте записать сегодняшние расходы")
        }
        return Result.success()
    }
}

/** Runs daily: checks budgets and sends the previous month's report once. */
@HiltWorker
class FinanceCheckWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted params: WorkerParameters,
    private val alerts: BudgetAlerts,
    private val store: SettingsDataStore,
    private val transactions: TransactionRepository,
    private val rates: ExchangeRateRepository,
    private val totals: CalculateTotalsUseCase,
    private val notifier: Notifier,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        alerts.check()
        val s = store.settings.first()
        val previous = YearMonth.now().minusMonths(1)
        if (!s.notificationsEnabled || store.lastReportMonth() == previous.toString()) return Result.success()
        val range = DateRange.month(previous, ZoneId.systemDefault())
        val items = transactions.observeAll().first().filter { it.transactionDate in range }
        if (items.isNotEmpty()) {
            val t = totals(items, s.mainCurrency, rates.observeRates().first())
            val text = "Доходы ${Money.format(t.income, s.mainCurrency)}, расходы ${Money.format(t.expense, s.mainCurrency)}"
            if (notifier.show(2, "Отчёт за месяц $previous", text)) store.setLastReportMonth(previous.toString())
        }
        return Result.success()
    }
}
