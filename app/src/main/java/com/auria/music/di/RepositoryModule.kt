package com.auria.music.di

import com.auria.music.data.repository.CatalogRepositoryImpl
import com.auria.music.data.repository.SearchHistoryRepositoryImpl
import com.auria.music.data.repository.SettingsRepositoryImpl
import com.auria.music.domain.repository.CatalogRepository
import com.auria.music.domain.repository.SearchHistoryRepository
import com.auria.music.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds repository interfaces (domain) to their implementations (data). New repositories are added here. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @Singleton
    abstract fun bindSearchHistoryRepository(impl: SearchHistoryRepositoryImpl): SearchHistoryRepository
}
