package com.fintrack.di

import com.fintrack.data.local.database.FinTrackDatabase
import com.fintrack.data.remote.api.ExchangeRateApi
import com.fintrack.data.repository.implementation.*
import com.fintrack.datastore.SettingsDataStore
import com.fintrack.domain.repository.*
import com.fintrack.notification.BudgetAlertsImpl
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

// Use cases are provided by Hilt through their @Inject constructors.
@Module
@InstallIn(SingletonComponent::class)
object DaoModule {
    @Provides fun transactions(db: FinTrackDatabase) = db.transactions()
    @Provides fun categories(db: FinTrackDatabase) = db.categories()
    @Provides fun budgets(db: FinTrackDatabase) = db.budgets()
    @Provides fun rates(db: FinTrackDatabase) = db.rates()
}

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    @Provides @Singleton
    fun retrofit(): Retrofit {
        val json = Json { ignoreUnknownKeys = true }
        return Retrofit.Builder()
            .baseUrl("https://open.er-api.com/")
            .client(OkHttpClient())
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }

    @Provides @Singleton
    fun api(retrofit: Retrofit): ExchangeRateApi = retrofit.create(ExchangeRateApi::class.java)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds abstract fun transactions(impl: TransactionRepositoryImpl): TransactionRepository
    @Binds abstract fun categories(impl: CategoryRepositoryImpl): CategoryRepository
    @Binds abstract fun budgets(impl: BudgetRepositoryImpl): BudgetRepository
    @Binds abstract fun rates(impl: ExchangeRateRepositoryImpl): ExchangeRateRepository
    @Binds abstract fun settings(impl: SettingsDataStore): SettingsRepository
    @Binds abstract fun alerts(impl: BudgetAlertsImpl): BudgetAlerts
    @Binds abstract fun cleaner(impl: DataCleanerImpl): DataCleaner
}
