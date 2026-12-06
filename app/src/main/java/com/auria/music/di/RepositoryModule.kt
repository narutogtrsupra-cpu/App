package com.auria.music.di

import com.auria.music.data.account.AccountRepositoryImpl
import com.auria.music.data.local.media.LocalMusicRepositoryImpl
import com.auria.music.data.repository.CatalogRepositoryImpl
import com.auria.music.data.repository.LibraryRepositoryImpl
import com.auria.music.data.repository.LyricsRepositoryImpl
import com.auria.music.data.repository.SearchHistoryRepositoryImpl
import com.auria.music.data.repository.SettingsRepositoryImpl
import com.auria.music.data.repository.YouTubeRepositoryImpl
import com.auria.music.domain.repository.AccountRepository
import com.auria.music.domain.repository.CatalogRepository
import com.auria.music.domain.repository.LibraryRepository
import com.auria.music.domain.repository.LocalMusicRepository
import com.auria.music.domain.repository.LyricsRepository
import com.auria.music.domain.repository.SearchHistoryRepository
import com.auria.music.domain.repository.SettingsRepository
import com.auria.music.domain.repository.YouTubeRepository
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

    @Binds
    @Singleton
    abstract fun bindAccountRepository(impl: AccountRepositoryImpl): AccountRepository

    @Binds
    @Singleton
    abstract fun bindYouTubeRepository(impl: YouTubeRepositoryImpl): YouTubeRepository

    @Binds
    @Singleton
    abstract fun bindLocalMusicRepository(impl: LocalMusicRepositoryImpl): LocalMusicRepository

    @Binds
    @Singleton
    abstract fun bindLibraryRepository(impl: LibraryRepositoryImpl): LibraryRepository

    @Binds
    @Singleton
    abstract fun bindLyricsRepository(impl: LyricsRepositoryImpl): LyricsRepository
}
