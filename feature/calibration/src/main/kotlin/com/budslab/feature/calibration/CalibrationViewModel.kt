package com.budslab.feature.calibration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.audioengine.analysis.TestSignalType
import com.budslab.core.audio.AudioTestTonePlayer
import com.budslab.domain.model.CalibrationProfile
import com.budslab.domain.model.CalibrationRating
import com.budslab.domain.model.CalibrationStepResponse
import com.budslab.domain.repository.CalibrationRepository
import com.budslab.domain.repository.SoundProfileRepository
import com.budslab.domain.usecase.BuildCalibrationEqUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CalibrationViewModel @Inject constructor(
    private val testTonePlayer: AudioTestTonePlayer,
    private val calibrationRepo: CalibrationRepository,
    private val soundProfileRepo: SoundProfileRepository
) : ViewModel() {

    val testFrequencies = listOf(60f, 150f, 400f, 1000f, 2500f, 6000f, 10000f)

    private val _stepIndex = MutableStateFlow(0)
    val stepIndex: StateFlow<Int> = _stepIndex.asStateFlow()

    private val _isPlayingTone = MutableStateFlow(false)
    val isPlayingTone: StateFlow<Boolean> = _isPlayingTone.asStateFlow()

    private val _responses = MutableStateFlow<List<CalibrationStepResponse>>(emptyList())
    val responses: StateFlow<List<CalibrationStepResponse>> = _responses.asStateFlow()

    private val _completedProfile = MutableStateFlow<CalibrationProfile?>(null)
    val completedProfile: StateFlow<CalibrationProfile?> = _completedProfile.asStateFlow()

    val savedProfiles: StateFlow<List<CalibrationProfile>> = calibrationRepo.observeCalibrations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val buildEqUseCase = BuildCalibrationEqUseCase()

    fun toggleTone() {
        if (_isPlayingTone.value) {
            stopTone()
        } else {
            val freq = testFrequencies.getOrElse(_stepIndex.value) { 1000f }
            _isPlayingTone.value = true
            testTonePlayer.start(TestSignalType.SINE, freq, 0.10f)
        }
    }

    fun stopTone() {
        _isPlayingTone.value = false
        testTonePlayer.stop()
    }

    fun recordRating(rating: CalibrationRating) {
        val freq = testFrequencies.getOrElse(_stepIndex.value) { return }
        val updated = _responses.value + CalibrationStepResponse(freq, rating)
        _responses.value = updated

        if (_stepIndex.value + 1 < testFrequencies.size) {
            val nextIdx = _stepIndex.value + 1
            _stepIndex.value = nextIdx
            if (_isPlayingTone.value) {
                testTonePlayer.start(TestSignalType.SINE, testFrequencies[nextIdx], 0.10f)
            }
        } else {
            stopTone()
            val generated = buildEqUseCase(updated)
            val profile = CalibrationProfile(
                id = "cal_${System.currentTimeMillis()}",
                name = "Personal Buds Core Profile",
                createdAtEpochMs = System.currentTimeMillis(),
                lrBalanceOffset = 0f,
                sealQualityNote = "Subjective listening preference calibration",
                responses = updated,
                generatedEqBands = generated
            )
            _completedProfile.value = profile
            viewModelScope.launch { calibrationRepo.saveCalibration(profile) }
        }
    }

    fun applyCalibration(profile: CalibrationProfile) {
        viewModelScope.launch {
            soundProfileRepo.updateProfile { current ->
                current.copy(
                    name = profile.name,
                    eq = current.eq.copy(
                        enabled = true,
                        graphicBands = profile.generatedEqBands,
                        rightGraphicBands = profile.generatedEqBands
                    )
                )
            }
        }
    }

    fun restart() {
        stopTone()
        _stepIndex.value = 0
        _responses.value = emptyList()
        _completedProfile.value = null
    }

    override fun onCleared() {
        super.onCleared()
        testTonePlayer.stop()
    }
}
