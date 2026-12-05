package com.auria.music.di

import com.auria.music.domain.playback.PlayerController
import com.auria.music.playback.SimulatedPlayerController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Phase 8 changes this one binding to the Media3-backed controller. */
@Module
@InstallIn(SingletonComponent::class)
abstract class PlayerModule {

    @Binds
    @Singleton
    abstract fun bindPlayerController(impl: SimulatedPlayerController): PlayerController
}
