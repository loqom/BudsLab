package com.budslab.core.audio.di

import com.budslab.core.audio.SystemAudioController
import com.budslab.domain.repository.SystemAudioRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AudioModule {
    @Binds
    @Singleton
    abstract fun bindSystemAudioRepository(impl: SystemAudioController): SystemAudioRepository
}
