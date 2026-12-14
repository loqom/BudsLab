package com.budslab.audioengine.dsp

import com.budslab.audioengine.analysis.FftAnalyzer
import com.budslab.audioengine.dynamics.DynamicsProcessor
import com.budslab.audioengine.spatial.SpatialProcessor
import com.budslab.core.common.AudioFormatters
import com.budslab.domain.model.AudioMetricsSnapshot
import com.budslab.domain.model.ProcessingQualityMode
import com.budslab.domain.model.SoundProfile
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Real-time 32-bit float stereo DSP pipeline.
 * Architecture:
 * Input -> EqualizerBank (Preamp + Parametric + 20-Band Graphic)
 *       -> BassLaboratoryProcessor
 *       -> VocalClarityProcessor
 *       -> DynamicsProcessor (Multiband + Compressor + SoftClip + Limiter)
 *       -> SpatialProcessor (M/S + Crossfeed + Ambience + L/R Balance)
 *       -> Metering & FFT -> Output
 */
class DspPipeline(sampleRateHz: Int = 48000) {
    private var currentSampleRate = sampleRateHz
    @Volatile
    private var currentProfile = SoundProfile()

    private val equalizer = EqualizerBank(sampleRateHz)
    private val bassProcessor = BassLaboratoryProcessor(sampleRateHz)
    private val vocalProcessor = VocalClarityProcessor(sampleRateHz)
    private val dynamicsProcessor = DynamicsProcessor(sampleRateHz)
    private val spatialProcessor = SpatialProcessor(sampleRateHz)
    private val fftAnalyzer = FftAnalyzer(1024)
    private val frame = StereoFrame()

    @Volatile
    private var replayGainLinear: Float = 1.0f

    @Volatile
    var latestMetrics: AudioMetricsSnapshot = AudioMetricsSnapshot()
        private set

    init {
        configure(currentProfile, sampleRateHz, immediate = true)
    }

    fun setReplayGainDb(gainDb: Float) {
        val clamped = gainDb.coerceIn(-15.0f, 12.0f)
        replayGainLinear = AudioFormatters.dbToLinear(clamped)
    }

    fun configure(profile: SoundProfile, sampleRateHz: Int = currentSampleRate, immediate: Boolean = false) {
        currentProfile = profile
        currentSampleRate = sampleRateHz.coerceAtLeast(8000)
        equalizer.configure(profile.eq, currentSampleRate, immediate)
        bassProcessor.configure(profile.bass, currentSampleRate)
        vocalProcessor.configure(profile.vocal, currentSampleRate)
        dynamicsProcessor.configure(profile.dynamics, currentSampleRate)
        spatialProcessor.configure(profile.spatial, currentSampleRate)
    }

    fun updateSampleRate(sampleRateHz: Int) {
        if (sampleRateHz > 0 && sampleRateHz != currentSampleRate) {
            configure(currentProfile, sampleRateHz, immediate = true)
        }
    }

    fun reset() {
        equalizer.reset()
        bassProcessor.reset()
        vocalProcessor.reset()
        dynamicsProcessor.reset()
        spatialProcessor.reset()
    }

    /**
     * Processes an interleaved stereo 32-bit float buffer in-place.
     * Zero heap allocations per sample.
     */
    fun processInterleavedStereo(buffer: FloatArray, sampleCount: Int = buffer.size) {
        val startNs = System.nanoTime()
        val profile = currentProfile
        val bypass = profile.masterBypass
        val efficiency = profile.qualityMode == ProcessingQualityMode.EFFICIENCY

        var peakL = 0f
        var peakR = 0f
        var sumSqL = 0.0
        var sumSqR = 0.0
        var dotLR = 0.0
        var clipping = false

        var i = 0
        val limit = sampleCount.coerceAtMost(buffer.size)
        while (i + 1 < limit) {
            var l = buffer[i]
            var r = buffer[i + 1]

            if (!l.isFinite()) l = 0f
            if (!r.isFinite()) r = 0f

            if (!bypass) {
                l *= replayGainLinear
                r *= replayGainLinear

                l = equalizer.processLeft(l)
                r = equalizer.processRight(r)

                frame.left = l
                frame.right = r

                if (!efficiency) {
                    bassProcessor.processFrame(frame)
                    vocalProcessor.processFrame(frame)
                }

                dynamicsProcessor.processFrame(frame)
                spatialProcessor.processFrame(frame)

                l = frame.left
                r = frame.right
            }

            if (abs(l) > 0.999f || abs(r) > 0.999f) clipping = true
            l = l.coerceIn(-1.0f, 1.0f)
            r = r.coerceIn(-1.0f, 1.0f)

            buffer[i] = l
            buffer[i + 1] = r

            val al = abs(l)
            val ar = abs(r)
            if (al > peakL) peakL = al
            if (ar > peakR) peakR = ar
            sumSqL += (l * l).toDouble()
            sumSqR += (r * r).toDouble()
            dotLR += (l * r).toDouble()

            fftAnalyzer.pushSample((l + r) * 0.5f)
            i += 2
        }

        val frames = (limit / 2).coerceAtLeast(1)
        val rmsL = sqrt(sumSqL / frames).toFloat()
        val rmsR = sqrt(sumSqR / frames).toFloat()
        val denom = sqrt(sumSqL * sumSqR).coerceAtLeast(1e-12)
        val corr = (dotLR / denom).toFloat().coerceIn(-1f, 1f)

        val spectrum = fftAnalyzer.computeSpectrum64()
        var bassSum = 0f
        for (b in 0 until 16) bassSum += spectrum[b]
        var trebleSum = 0f
        for (b in 42 until 64) trebleSum += spectrum[b]

        val elapsedMicros = (System.nanoTime() - startNs) / 1000L
        latestMetrics = AudioMetricsSnapshot(
            peakLeftDb = AudioFormatters.linearToDb(peakL),
            peakRightDb = AudioFormatters.linearToDb(peakR),
            rmsLeftDb = AudioFormatters.linearToDb(rmsL),
            rmsRightDb = AudioFormatters.linearToDb(rmsR),
            gainReductionDb = dynamicsProcessor.lastGainReductionDb,
            isClipping = clipping,
            stereoCorrelation = corr,
            spectrumMagnitudes = spectrum,
            bassEnergy = (bassSum / 16f).coerceIn(0f, 1f),
            trebleEnergy = (trebleSum / 22f).coerceIn(0f, 1f),
            sampleRateHz = currentSampleRate,
            processingTimeMicros = elapsedMicros
        )
    }

    fun computeEqResponseCurve(profile: SoundProfile = currentProfile): List<Pair<Float, Float>> =
        equalizer.computeResponseCurve(profile.eq, currentSampleRate)
}
