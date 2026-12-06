package com.auria.music.di

import com.auria.music.domain.playback.AudioEffectsController
import com.auria.music.domain.playback.PlayerController
import com.auria.music.playback.EqualizerManager
import com.auria.music.playback.Media3PlayerController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Binds the playback controller the UI talks to (Media3, backed by PlaybackService). */
@Module
@InstallIn(SingletonComponent::class)
abstract class PlayerModule {

    @Binds
    @Singleton
    abstract fun bindPlayerController(impl: Media3PlayerController): PlayerController

    /** The same singleton that PlaybackService attaches to the player. */
    @Binds
    @Singleton
    abstract fun bindAudioEffects(impl: EqualizerManager): AudioEffectsController
}
