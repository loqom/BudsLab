package com.budslab.feature.soundstudio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.budslab.audioengine.dsp.EqualizerBank
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.FilterType
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.repository.MusicPlayerRepository
import com.budslab.domain.repository.SoundProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SoundStudioViewModel @Inject constructor(
    private val soundProfileRepository: SoundProfileRepository,
    musicPlayerRepository: MusicPlayerRepository
) : ViewModel() {

    val activeProfile: StateFlow<SoundProfile> = soundProfileRepository.activeProfile
    val activeSlot: StateFlow<String> = soundProfileRepository.activeSlot
    val liveMetrics: StateFlow<AudioMetricsSnapshot> = musicPlayerRepository.liveMetrics

    private val eqCalculator = EqualizerBank(48000)

    fun computeResponseCurve(profile: SoundProfile): List<Pair<Float, Float>> =
        eqCalculator.computeResponseCurve(profile.eq, 48000, 96)

    fun updateProfile(transform: (SoundProfile) -> SoundProfile) {
        viewModelScope.launch {
            soundProfileRepository.updateProfile(transform)
        }
    }

    fun updateGraphicBand(index: Int, gainDb: Float, rightChannel: Boolean = false) {
        updateProfile { profile ->
            if (rightChannel) {
                val updated = profile.eq.rightGraphicBands.mapIndexed { idx, b ->
                    if (idx == index) b.copy(gainDb = gainDb) else b
                }
                profile.copy(eq = profile.eq.copy(rightGraphicBands = updated))
            } else {
                val updated = profile.eq.graphicBands.mapIndexed { idx, b ->
                    if (idx == index) b.copy(gainDb = gainDb) else b
                }
                profile.copy(
                    eq = profile.eq.copy(
                        graphicBands = updated,
                        rightGraphicBands = if (profile.eq.independentChannels) profile.eq.rightGraphicBands else updated
                    )
                )
            }
        }
    }

    fun updateParametricFilter(
        id: Int,
        freqHz: Float? = null,
        gainDb: Float? = null,
        q: Float? = null,
        type: FilterType? = null,
        enabled: Boolean? = null
    ) {
        updateProfile { profile ->
            val updated = profile.eq.parametricFilters.map { f ->
                if (f.id == id) {
                    f.copy(
                        frequencyHz = freqHz ?: f.frequencyHz,
                        gainDb = gainDb ?: f.gainDb,
                        q = q ?: f.q,
                        type = type ?: f.type,
                        enabled = enabled ?: f.enabled
                    )
                } else f
            }
            profile.copy(eq = profile.eq.copy(parametricFilters = updated))
        }
    }

    fun switchSlot(slot: String) {
        viewModelScope.launch { soundProfileRepository.switchComparisonSlot(slot) }
    }

    fun copyToOtherSlot() {
        viewModelScope.launch { soundProfileRepository.copyActiveToOtherSlot() }
    }

    fun resetEq() {
        viewModelScope.launch { soundProfileRepository.resetEqToFlat() }
    }
}
