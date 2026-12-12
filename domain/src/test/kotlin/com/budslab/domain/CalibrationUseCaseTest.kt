package com.budslab.domain

import com.budslab.domain.model.CalibrationRating
import com.budslab.domain.model.CalibrationStepResponse
import com.budslab.domain.usecase.BuildCalibrationEqUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CalibrationUseCaseTest {
    @Test
    fun `calibration boosts weak bands and cuts strong bands`() {
        val useCase = BuildCalibrationEqUseCase()
        val bands = useCase(
            listOf(
                CalibrationStepResponse(60f, CalibrationRating.TOO_WEAK),
                CalibrationStepResponse(6000f, CalibrationRating.TOO_STRONG)
            )
        )
        assertEquals(20, bands.size)
        val subBand = bands.first { it.frequencyHz == 56f }
        val trebleBand = bands.first { it.frequencyHz == 5000f }
        assertTrue("Expected positive gain at 56 Hz, got ${subBand.gainDb}", subBand.gainDb > 0f)
        assertTrue("Expected negative gain at 5000 Hz, got ${trebleBand.gainDb}", trebleBand.gainDb < 0f)
    }
}
