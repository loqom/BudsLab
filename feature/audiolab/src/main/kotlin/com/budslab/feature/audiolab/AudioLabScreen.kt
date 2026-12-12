package com.budslab.feature.audiolab

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.audioengine.analysis.TestSignalType
import com.budslab.core.common.AudioFormatters
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsLabeledSlider
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.components.SpectrumVisualizerCanvas
import com.budslab.core.design.components.StereoLevelMeter
import com.budslab.core.design.theme.BudsColors

@Composable
fun AudioLabScreen(
    onBack: () -> Unit,
    viewModel: AudioLabViewModel = hiltViewModel()
) {
    val metrics by viewModel.liveMetrics.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlayingTone.collectAsStateWithLifecycle()
    val signalType by viewModel.signalType.collectAsStateWithLifecycle()
    val freqHz by viewModel.frequencyHz.collectAsStateWithLifecycle()
    val amp by viewModel.amplitude.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { viewModel.stopTone() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "AUDIO VISUALISER & LAB",
            subtitle = "FFT SPECTRUM, METERS & TEST SIGNALS",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SpectrumVisualizerCanvas(magnitudes = metrics.spectrumMagnitudes)

            BudsCard {
                Text("STEREO PEAK & RMS METERS", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(6.dp))
                StereoLevelMeter(
                    leftDb = metrics.peakLeftDb,
                    rightDb = metrics.peakRightDb,
                    clipping = metrics.isClipping
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("L Peak: ${AudioFormatters.formatDb(metrics.peakLeftDb)}", style = MaterialTheme.typography.labelSmall)
                    Text("R Peak: ${AudioFormatters.formatDb(metrics.peakRightDb)}", style = MaterialTheme.typography.labelSmall)
                    Text("SR: ${metrics.sampleRateHz} Hz", style = MaterialTheme.typography.labelSmall)
                }
            }

            BudsCard(accentBorder = isPlaying) {
                Text("SAFE TEST SIGNAL GENERATOR", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                Text(
                    "Starts at conservative volume (-20 dBFS) and caps output at -9 dBFS for earbud safety.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TestSignalType.entries.forEach { type ->
                        BudsStatusPill(
                            text = type.name.replace('_', ' '),
                            active = signalType == type,
                            onClick = { viewModel.setSignalType(type) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                BudsLabeledSlider(
                    label = "Frequency",
                    valueText = AudioFormatters.formatHz(freqHz),
                    value = freqHz,
                    valueRange = 20f..16000f,
                    onValueChange = { viewModel.setFrequency(it) }
                )
                BudsLabeledSlider(
                    label = "Safe Output Level",
                    valueText = "${(amp * 100 / 0.35f).toInt()}% (Capped)",
                    value = amp,
                    valueRange = 0.02f..0.35f,
                    onValueChange = { viewModel.setAmplitude(it) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { if (isPlaying) viewModel.stopTone() else viewModel.startTone() },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isPlaying) BudsColors.AccentRed else BudsColors.ElevatedSurface
                    )
                ) {
                    Text(if (isPlaying) "STOP TEST SIGNAL IMMEDIATELY" else "START TEST SIGNAL", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
