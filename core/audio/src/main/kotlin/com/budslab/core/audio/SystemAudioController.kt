package com.budslab.core.audio

import android.media.audiofx.AudioEffect
import android.media.audiofx.DynamicsProcessing
import android.media.audiofx.Equalizer
import android.os.Build
import com.budslab.core.common.AppResult
import com.budslab.domain.model.SoundProfile
import com.budslab.domain.model.SystemAudioCapabilities
import com.budslab.domain.repository.SystemAudioRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Legitimate Android AudioEffect & DynamicsProcessing inspector and session controller.
 * Never claims universal system-wide DSP if Android/OEM restricts audio session 0.
 */
@Singleton
class SystemAudioController @Inject constructor() : SystemAudioRepository {

    private val _capabilities = MutableStateFlow(inspectDeviceCapabilities(0, false))
    override val capabilities: StateFlow<SystemAudioCapabilities> = _capabilities.asStateFlow()

    private var equalizerEffect: Equalizer? = null
    private var dynamicsEffect: DynamicsProcessing? = null
    private var attachedSessionId: Int = -1

    override suspend fun refreshCapabilities() {
        _capabilities.value = inspectDeviceCapabilities(
            sessionId = attachedSessionId.coerceAtLeast(0),
            active = equalizerEffect?.enabled == true || (Build.VERSION.SDK_INT >= 28 && dynamicsEffect?.enabled == true)
        )
    }

    override suspend fun attachSystemEffectToSession(sessionId: Int): AppResult<Unit> {
        releaseEffects()
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val config = DynamicsProcessing.Config.Builder(
                    DynamicsProcessing.VARIANT_FAVOR_FREQUENCY_RESOLUTION,
                    2,
                    true, 10,
                    true, 3,
                    true, 10,
                    true
                ).build()
                dynamicsEffect = DynamicsProcessing(0, sessionId, config).apply {
                    enabled = true
                }
            } else {
                equalizerEffect = Equalizer(0, sessionId).apply {
                    enabled = true
                }
            }
            attachedSessionId = sessionId
            refreshCapabilities()
            AppResult.Success(Unit)
        } catch (e: Exception) {
            // Note: Android 9+ restricts session 0 (global output mix) for third-party apps on most OEMs including Nothing OS.
            refreshCapabilities()
            AppResult.Error(
                "Could not attach system AudioEffect to session $sessionId: ${e.message}. " +
                    "Buds Lab's full 32-bit float DSP engine remains active inside the Buds Lab Music Player."
            )
        }
    }

    override suspend fun syncProfileToSystemEffect(profile: SoundProfile) {
        if (profile.masterBypass) {
            equalizerEffect?.enabled = false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dynamicsEffect?.enabled = false
            }
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val dp = dynamicsEffect ?: return
            try {
                dp.enabled = true
                val bands = profile.eq.graphicBands
                for (i in 0 until minOf(10, bands.size / 2)) {
                    val b = bands[i * 2]
                    val dpBand = DynamicsProcessing.EqBand(true, b.frequencyHz, b.gainDb.coerceIn(-12f, 12f))
                    dp.setPostEqBandAllChannelsTo(i, dpBand)
                }
            } catch (_: Exception) {
                // Ignore if OEM effect engine rejects runtime band update
            }
        } else {
            val eq = equalizerEffect ?: return
            try {
                eq.enabled = true
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minMb = range[0].toFloat()
                val maxMb = range[1].toFloat()
                for (b in 0 until numBands) {
                    val mappedIdx = (b * profile.eq.graphicBands.size) / numBands.coerceAtLeast(1)
                    val gainDb = profile.eq.graphicBands.getOrNull(mappedIdx)?.gainDb ?: 0f
                    val mb = (gainDb * 100f).coerceIn(minMb, maxMb).toInt().toShort()
                    eq.setBandLevel(b.toShort(), mb)
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun inspectDeviceCapabilities(sessionId: Int, active: Boolean): SystemAudioCapabilities {
        val descriptors = try {
            AudioEffect.queryEffects()?.map { "${it.name} (${it.type})" }.orEmpty()
        } catch (_: Exception) {
            emptyList()
        }

        val hasEq = descriptors.any { it.contains("Equalizer", ignoreCase = true) }
        val hasDp = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            descriptors.any { it.contains("Dynamics", ignoreCase = true) }

        val summary = buildString {
            append("Android API ${Build.VERSION.SDK_INT} (${Build.MODEL}). ")
            append("Standard third-party apps cannot intercept arbitrary external app audio streams without root/privileged permissions. ")
            if (hasDp) {
                append("DynamicsProcessing API is present for attached audio sessions. ")
            } else if (hasEq) {
                append("Standard Equalizer AudioEffect is available for attached sessions. ")
            }
            append("For guaranteed 32-bit float DSP (20-band EQ, Bass Synthesis, Vocal Clarity, Multiband), use the built-in Buds Lab Player.")
        }

        return SystemAudioCapabilities(
            androidApiLevel = Build.VERSION.SDK_INT,
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            globalMixProcessingAvailable = false, // Honest default until explicitly attached to session 0 without error
            dynamicsProcessingSupported = hasDp,
            equalizerEffectSupported = hasEq,
            sessionEffectActive = active,
            activeSessionId = sessionId,
            availableEffectDescriptors = descriptors,
            limitationSummary = summary
        )
    }

    private fun releaseEffects() {
        try {
            equalizerEffect?.release()
            equalizerEffect = null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                dynamicsEffect?.release()
                dynamicsEffect = null
            }
        } catch (_: Exception) {
        }
    }
}
