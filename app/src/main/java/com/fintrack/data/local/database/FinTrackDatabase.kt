package com.fintrack.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fintrack.data.local.converter.Converters
import com.fintrack.data.local.dao.*
import com.fintrack.data.local.entity.*

/** Version 1. Add explicit Migration objects for later versions; never use destructive migration. */
@Database(
    entities = [TransactionEntity::class, CategoryEntity::class, BudgetEntity::class, ExchangeRateEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class FinTrackDatabase : RoomDatabase() {
    abstract fun transactions(): TransactionDao
    abstract fun categories(): CategoryDao
    abstract fun budgets(): BudgetDao
    abstract fun rates(): ExchangeRateDao
}

object SeedCategories : RoomDatabase.Callback() {
    private val expense = listOf(
        Triple("Еда", "food", "#E8710A"), Triple("Транспорт", "transport", "#1A73E8"),
        Triple("Покупки", "shopping", "#9334E6"), Triple("Развлечения", "fun", "#D01884"),
        Triple("Здоровье", "health", "#D93025"), Triple("Образование", "education", "#12857F"),
        Triple("Жильё", "home", "#795548"), Triple("Коммунальные услуги", "utilities", "#B06000"),
        Triple("Другое", "other", "#5F6368"),
    )
    private val income = listOf(
        Triple("Зарплата", "salary", "#188038"), Triple("Стипендия", "education", "#12857F"),
        Triple("Фриланс", "work", "#1A73E8"), Triple("Бизнес", "business", "#9334E6"),
        Triple("Инвестиции", "invest", "#B06000"), Triple("Другое", "other", "#5F6368"),
    )

    override fun onCreate(db: SupportSQLiteDatabase) {
        for ((type, list) in listOf("EXPENSE" to expense, "INCOME" to income)) {
            for ((name, icon, color) in list) {
                db.execSQL(
                    "INSERT INTO categories (name, icon, color, type, isDefault) VALUES (?, ?, ?, ?, 1)",
                    arrayOf<Any>(name, icon, color, type),
                )
            }
        }
    }
}
