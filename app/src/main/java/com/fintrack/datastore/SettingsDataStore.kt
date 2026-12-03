package com.fintrack.datastore

import android.content.Context
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.fintrack.domain.model.AppSettings
import com.fintrack.domain.model.ThemeMode
import com.fintrack.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("settings")

@Singleton
class SettingsDataStore @Inject constructor(@ApplicationContext private val context: Context) : SettingsRepository {
    private val theme = stringPreferencesKey("theme")
    private val currency = stringPreferencesKey("currency")
    private val notifications = booleanPreferencesKey("notifications")
    private val reminder = booleanPreferencesKey("reminder")
    private val hour = intPreferencesKey("reminder_hour")
    private val sync = booleanPreferencesKey("sync")
    private val sentAlerts = stringSetPreferencesKey("sent_alerts")
    private val reportMonth = stringPreferencesKey("report_month")

    private val data = context.dataStore.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    override val settings = data.map { it.toSettings() }.distinctUntilChanged()

    private fun Preferences.toSettings() = AppSettings(
        theme = ThemeMode.entries.firstOrNull { it.name == this[theme] } ?: ThemeMode.SYSTEM,
        mainCurrency = this[currency] ?: "KGS",
        notificationsEnabled = this[notifications] ?: true,
        dailyReminderEnabled = this[reminder] ?: false,
        reminderHour = this[hour] ?: 20,
        syncEnabled = this[sync] ?: true,
    )

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { p ->
            val s = transform(p.toSettings())
            p[theme] = s.theme.name
            p[currency] = s.mainCurrency
            p[notifications] = s.notificationsEnabled
            p[reminder] = s.dailyReminderEnabled
            p[hour] = s.reminderHour
            p[sync] = s.syncEnabled
        }
    }

    suspend fun sentAlerts(): Set<String> = data.first()[sentAlerts].orEmpty()
    suspend fun addSentAlerts(keys: Set<String>) {
        context.dataStore.edit { it[sentAlerts] = it[sentAlerts].orEmpty() + keys }
    }

    suspend fun lastReportMonth(): String? = data.first()[reportMonth]
    suspend fun setLastReportMonth(value: String) {
        context.dataStore.edit { it[reportMonth] = value }
    }
}
