package com.budslab.data.di

import com.budslab.data.player.MusicPlayerRepositoryImpl
import com.budslab.data.repository.CalibrationRepositoryImpl
import com.budslab.data.repository.PresetRepositoryImpl
import com.budslab.data.repository.SettingsRepositoryImpl
import com.budslab.data.repository.SoundProfileRepositoryImpl
import com.budslab.domain.repository.CalibrationRepository
import com.budslab.domain.repository.MusicPlayerRepository
import com.budslab.domain.repository.PresetRepository
import com.budslab.domain.repository.SettingsRepository
import com.budslab.domain.repository.SoundProfileRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class DataModule {
    @Binds @Singleton
    abstract fun bindSoundProfileRepository(impl: SoundProfileRepositoryImpl): SoundProfileRepository

    @Binds @Singleton
    abstract fun bindPresetRepository(impl: PresetRepositoryImpl): PresetRepository

    @Binds @Singleton
    abstract fun bindCalibrationRepository(impl: CalibrationRepositoryImpl): CalibrationRepository

    @Binds @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds @Singleton
    abstract fun bindMusicPlayerRepository(impl: MusicPlayerRepositoryImpl): MusicPlayerRepository
}
