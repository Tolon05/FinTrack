package com.fintrack

import android.content.Context
import androidx.room.Room
import com.fintrack.data.local.database.FinTrackDatabase
import com.fintrack.data.local.database.SeedCategories
import com.fintrack.di.DatabaseModule
import dagger.Module
import dagger.Provides
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import javax.inject.Singleton

/** Tests use an in-memory database and never touch real data. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [DatabaseModule::class])
object TestDatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): FinTrackDatabase =
        Room.inMemoryDatabaseBuilder(context, FinTrackDatabase::class.java).addCallback(SeedCategories).build()
}
