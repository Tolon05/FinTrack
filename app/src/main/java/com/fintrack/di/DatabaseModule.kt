package com.fintrack.di

import android.content.Context
import androidx.room.Room
import com.fintrack.data.local.database.FinTrackDatabase
import com.fintrack.data.local.database.SeedCategories
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): FinTrackDatabase =
        Room.databaseBuilder(context, FinTrackDatabase::class.java, "fintrack.db")
            .addCallback(SeedCategories)
            .build()
}
