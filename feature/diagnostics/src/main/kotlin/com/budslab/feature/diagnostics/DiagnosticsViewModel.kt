package com.budslab.feature.diagnostics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.core.common.AppResult
import com.budslab.domain.model.SystemAudioCapabilities
import com.budslab.domain.repository.SystemAudioRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DiagnosticsViewModel @Inject constructor(
    private val systemAudioRepo: SystemAudioRepository
) : ViewModel() {
    val capabilities: StateFlow<SystemAudioCapabilities> = systemAudioRepo.capabilities

    private val _attachResult = MutableStateFlow<String?>(null)
    val attachResult: StateFlow<String?> = _attachResult.asStateFlow()

    fun refresh() {
        viewModelScope.launch { systemAudioRepo.refreshCapabilities() }
    }

    fun tryAttachGlobalMix() {
        viewModelScope.launch {
            when (val res = systemAudioRepo.attachSystemEffectToSession(0)) {
                is AppResult.Success -> _attachResult.value = "System AudioEffect attached to session 0."
                is AppResult.Error -> _attachResult.value = res.message
            }
        }
    }
}
