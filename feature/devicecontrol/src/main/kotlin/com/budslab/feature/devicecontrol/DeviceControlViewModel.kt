package com.budslab.feature.devicecontrol

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.core.common.AppResult
import com.budslab.domain.model.AncMode
import com.budslab.domain.model.BudsDeviceState
import com.budslab.domain.repository.BudsDeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeviceControlViewModel @Inject constructor(
    private val budsRepo: BudsDeviceRepository
) : ViewModel() {
    val deviceState: StateFlow<BudsDeviceState> = budsRepo.deviceState
    val pairedDevices: StateFlow<List<BudsDeviceState>> = budsRepo.pairedDevices

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    fun refresh() {
        viewModelScope.launch { budsRepo.refreshPairedDevices() }
    }

    fun inspectDevice(mac: String) {
        viewModelScope.launch {
            when (val res = budsRepo.connectToDevice(mac)) {
                is AppResult.Success -> _statusMessage.value = "SDP service discovery refreshed for $mac."
                is AppResult.Error -> _statusMessage.value = res.message
            }
        }
    }

    fun probeSpp() {
        viewModelScope.launch {
            when (val res = budsRepo.probeSppCapabilities()) {
                is AppResult.Success -> _statusMessage.value = "RFCOMM SPP channel reachable."
                is AppResult.Error -> _statusMessage.value = res.message
            }
        }
    }

    fun requestAncMode(mode: AncMode) {
        viewModelScope.launch {
            when (val res = budsRepo.setAncMode(mode)) {
                is AppResult.Success -> _statusMessage.value = "ANC mode updated to $mode."
                is AppResult.Error -> _statusMessage.value = res.message
            }
        }
    }
}
