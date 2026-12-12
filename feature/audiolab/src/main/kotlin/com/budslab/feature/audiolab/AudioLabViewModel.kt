package com.budslab.feature.audiolab

import androidx.lifecycle.ViewModel
import com.budslab.audioengine.analysis.TestSignalType
import com.budslab.core.audio.AudioTestTonePlayer
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.repository.MusicPlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject

@HiltViewModel
class AudioLabViewModel @Inject constructor(
    musicPlayerRepository: MusicPlayerRepository,
    private val testTonePlayer: AudioTestTonePlayer
) : ViewModel() {

    val liveMetrics: StateFlow<AudioMetricsSnapshot> = musicPlayerRepository.liveMetrics

    private val _isPlayingTone = MutableStateFlow(false)
    val isPlayingTone: StateFlow<Boolean> = _isPlayingTone.asStateFlow()

    private val _signalType = MutableStateFlow(TestSignalType.SINE)
    val signalType: StateFlow<TestSignalType> = _signalType.asStateFlow()

    private val _frequencyHz = MutableStateFlow(440f)
    val frequencyHz: StateFlow<Float> = _frequencyHz.asStateFlow()

    private val _amplitude = MutableStateFlow(0.10f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    fun setSignalType(type: TestSignalType) {
        _signalType.value = type
        if (_isPlayingTone.value) {
            testTonePlayer.start(type, _frequencyHz.value, _amplitude.value)
        }
    }

    fun setFrequency(hz: Float) {
        _frequencyHz.value = hz
        testTonePlayer.updateParameters(hz, _amplitude.value)
    }

    fun setAmplitude(amp: Float) {
        val safe = amp.coerceIn(0.02f, 0.35f)
        _amplitude.value = safe
        testTonePlayer.updateParameters(_frequencyHz.value, safe)
    }

    fun startTone() {
        _isPlayingTone.value = true
        testTonePlayer.start(_signalType.value, _frequencyHz.value, _amplitude.value)
    }

    fun stopTone() {
        _isPlayingTone.value = false
        testTonePlayer.stop()
    }

    override fun onCleared() {
        super.onCleared()
        testTonePlayer.stop()
    }
}
