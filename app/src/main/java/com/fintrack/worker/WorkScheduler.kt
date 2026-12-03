package com.fintrack.worker

import android.content.Context
import androidx.work.*
import com.fintrack.domain.model.AppSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class WorkScheduler @Inject constructor(@ApplicationContext private val context: Context) {
    fun apply(settings: AppSettings) {
        val manager = WorkManager.getInstance(context)

        if (settings.syncEnabled) {
            val request = PeriodicWorkRequestBuilder<SyncRatesWorker>(12, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            manager.enqueueUniquePeriodicWork("sync_rates", ExistingPeriodicWorkPolicy.KEEP, request)
        } else {
            manager.cancelUniqueWork("sync_rates")
        }

        manager.enqueueUniquePeriodicWork(
            "finance_check", ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<FinanceCheckWorker>(1, TimeUnit.DAYS).build(),
        )

        if (settings.notificationsEnabled && settings.dailyReminderEnabled) {
            val now = LocalDateTime.now()
            var next = now.toLocalDate().atTime(settings.reminderHour, 0)
            if (!next.isAfter(now)) next = next.plusDays(1)
            val request = PeriodicWorkRequestBuilder<DailyReminderWorker>(1, TimeUnit.DAYS)
                .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS)
                .addTag("hour_${settings.reminderHour}")
                .build()
            manager.enqueueUniquePeriodicWork("reminder_${settings.reminderHour}", ExistingPeriodicWorkPolicy.KEEP, request)
        }
        for (hour in 0..23) {
            val active = settings.notificationsEnabled && settings.dailyReminderEnabled && hour == settings.reminderHour
            if (!active) manager.cancelUniqueWork("reminder_$hour")
        }
    }
}
