package com.auria.music.di

import android.content.Context
import androidx.room.Room
import com.auria.music.data.local.db.AuriaDatabase
import com.auria.music.data.local.db.SearchHistoryDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AuriaDatabase =
        Room.databaseBuilder(context, AuriaDatabase::class.java, AuriaDatabase.NAME).build()

    @Provides
    fun provideSearchHistoryDao(database: AuriaDatabase): SearchHistoryDao =
        database.searchHistoryDao()
}
