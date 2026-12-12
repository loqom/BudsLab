package com.budslab.domain.usecase

import com.budslab.domain.model.CalibrationRating
import com.budslab.domain.model.CalibrationStepResponse
import com.budslab.domain.model.EqConfig
import com.budslab.domain.model.GraphicEqBand
import kotlin.math.abs
import kotlin.math.ln

/**
 * Generates an initial personalised 20-band EQ curve from subjective listening responses.
 * Clearly scoped as a subjective preference profile — not a clinical audiogram.
 */
class BuildCalibrationEqUseCase {
    operator fun invoke(responses: List<CalibrationStepResponse>): List<GraphicEqBand> {
        val baseBands = EqConfig.defaultGraphicBands()
        if (responses.isEmpty()) return baseBands

        return baseBands.map { band ->
            var weightedSum = 0f
            var weightTotal = 0f
            val logBand = ln(band.frequencyHz.toDouble()).toFloat()

            for (resp in responses) {
                val logResp = ln(resp.frequencyHz.toDouble()).toFloat()
                val distOctaves = abs(logBand - logResp) / ln(2.0).toFloat()
                if (distOctaves <= 1.5f) {
                    val weight = (1.5f - distOctaves) / 1.5f
                    val deltaDb = when (resp.rating) {
                        CalibrationRating.TOO_WEAK -> 3.0f
                        CalibrationRating.COMFORTABLE -> 0f
                        CalibrationRating.TOO_STRONG -> -3.0f
                    }
                    weightedSum += deltaDb * weight
                    weightTotal += weight
                }
            }

            val gain = if (weightTotal > 0f) (weightedSum / weightTotal).coerceIn(-6f, 6f) else 0f
            band.copy(gainDb = gain)
        }
    }
}
