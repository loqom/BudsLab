package com.budslab.core.bluetooth.di

import com.budslab.core.bluetooth.BudsBluetoothManager
import com.budslab.domain.repository.BudsDeviceRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BluetoothModule {
    @Binds
    @Singleton
    abstract fun bindBudsDeviceRepository(impl: BudsBluetoothManager): BudsDeviceRepository
}
