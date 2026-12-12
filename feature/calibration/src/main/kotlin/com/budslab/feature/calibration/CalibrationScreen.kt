package com.budslab.feature.calibration

import androidx.compose.foundation.background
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.common.AudioFormatters
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.theme.BudsColors
import com.budslab.domain.model.CalibrationRating

@Composable
fun CalibrationScreen(
    onBack: () -> Unit,
    viewModel: CalibrationViewModel = hiltViewModel()
) {
    val stepIdx by viewModel.stepIndex.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlayingTone.collectAsStateWithLifecycle()
    val completed by viewModel.completedProfile.collectAsStateWithLifecycle()
    val saved by viewModel.savedProfiles.collectAsStateWithLifecycle()

    DisposableEffect(Unit) {
        onDispose { viewModel.stopTone() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "SOUND CALIBRATION",
            subtitle = "SUBJECTIVE PREFERENCE PROFILER",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard(elevated = true) {
                Text(
                    "Note: This is a subjective listening preference calibration—not a clinical hearing test or medical audiogram.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (completed == null) {
                val freq = viewModel.testFrequencies.getOrElse(stepIdx) { 1000f }
                BudsCard(accentBorder = isPlaying) {
                    Text("STEP ${stepIdx + 1} OF ${viewModel.testFrequencies.size}", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(AudioFormatters.formatHz(freq), style = MaterialTheme.typography.displayMedium)
                    Text("Play the safe reference tone and rate how this frequency sounds in your Galaxy Buds Core.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.toggleTone() },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPlaying) BudsColors.AccentRed else BudsColors.ElevatedSurface
                        )
                    ) {
                        Text(if (isPlaying) "STOP REFERENCE TONE" else "PLAY REFERENCE TONE")
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.recordRating(CalibrationRating.TOO_WEAK) }, modifier = Modifier.weight(1f)) {
                            Text("WEAK", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { viewModel.recordRating(CalibrationRating.COMFORTABLE) }, modifier = Modifier.weight(1f)) {
                            Text("GOOD", style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(onClick = { viewModel.recordRating(CalibrationRating.TOO_STRONG) }, modifier = Modifier.weight(1f)) {
                            Text("STRONG", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            } else {
                BudsCard(accentBorder = true) {
                    Text("CALIBRATION COMPLETE", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(completed!!.name, style = MaterialTheme.typography.titleLarge)
                    Text("Generated 20-band EQ curve saved to database.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.applyCalibration(completed!!) },
                            colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("APPLY PROFILE")
                        }
                        OutlinedButton(onClick = { viewModel.restart() }, modifier = Modifier.weight(1f)) {
                            Text("RE-RUN")
                        }
                    }
                }
            }

            if (saved.isNotEmpty()) {
                BudsSectionHeader(title = "SAVED CALIBRATIONS (${saved.size})")
                saved.forEach { cal ->
                    BudsCard(onClick = { viewModel.applyCalibration(cal) }) {
                        Text(cal.name, style = MaterialTheme.typography.titleMedium)
                        Text("Tap to apply generated EQ curve", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
