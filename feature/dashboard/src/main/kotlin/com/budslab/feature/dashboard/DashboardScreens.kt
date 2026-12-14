package com.budslab.feature.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.common.AudioFormatters
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsLabLogo
import com.budslab.core.design.components.BudsLabeledSlider
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.SpectrumVisualizerCanvas
import com.budslab.core.design.theme.BudsColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: (Boolean) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val onboardingDone by viewModel.onboardingCompleted.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        delay(850L)
        onFinished(onboardingDone)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BudsLabLogo(size = 72.dp)
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "Buds Lab",
                style = MaterialTheme.typography.displayLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "The Ultimate Sound Laboratory",
                style = MaterialTheme.typography.bodyMedium.copy(color = BudsColors.SecondaryText)
            )
        }
    }
}

@Composable
fun OnboardingScreen(
    onContinue: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
            .padding(24.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Spacer(modifier = Modifier.height(20.dp))
            BudsLabLogo(size = 48.dp)
            Text(text = "Welcome to Buds Lab", style = MaterialTheme.typography.displayMedium)
            Text(
                text = "Tuned for Samsung Galaxy Buds Core with a real-time 32-bit float DSP engine, clean presets, and transparent Android compatibility.",
                style = MaterialTheme.typography.bodyLarge.copy(color = BudsColors.SecondaryText)
            )
            BudsCard {
                Text("Bass + Vocal Signature", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Deep controlled bass, crystal-clear vocals, and smooth non-fatiguing treble out of the box.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            BudsCard {
                Text("Honest Audio Architecture", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Full 32-bit DSP runs inside the Buds Lab Music Player. External app compatibility is checked and reported honestly.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Button(
            onClick = {
                viewModel.completeOnboarding()
                onContinue()
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed)
        ) {
            Text("Get Started", style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun DashboardScreen(
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val quickPresets by viewModel.quickPresets.collectAsStateWithLifecycle()
    val buds by viewModel.budsState.collectAsStateWithLifecycle()
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    val metrics by viewModel.liveMetrics.collectAsStateWithLifecycle()
    val sysAudio by viewModel.systemAudio.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshDevices()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        // 1. Header: Buds Lab Logo + App Name + Bypass + Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BudsLabLogo(size = 30.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Buds Lab",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            BudsStatusPill(
                text = if (profile.masterBypass) "Bypassed" else "DSP On",
                active = !profile.masterBypass,
                onClick = { viewModel.toggleMasterBypass() }
            )
            IconButton(onClick = { onNavigate("settings") }) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = BudsColors.PrimaryText)
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 2. Earbud Connection Status
            BudsCard(
                accentBorder = buds.isConnected,
                onClick = { onNavigate("buds_panel") }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (buds.isConnected) "Connected" else "No earbuds connected",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = if (buds.isConnected) BudsColors.AccentRed else BudsColors.SecondaryText
                            )
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(buds.deviceName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (buds.isConnected) "${buds.modelCode} • ${buds.codecName}" else "Tap to check Bluetooth devices",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    buds.overallBatteryPercent?.let { bat ->
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$bat%", style = MaterialTheme.typography.displayMedium)
                            Text("Battery", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            // 3. Current Sound Profile + 4. Simple Preset Selector
            BudsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Sound Profile", style = MaterialTheme.typography.labelSmall)
                        Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    }
                    OutlinedButton(onClick = { onNavigate("presets") }) {
                        Text("All Presets", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickPresets.forEach { preset ->
                        val selected = profile.id == preset.id
                        BudsStatusPill(
                            text = preset.name,
                            active = selected,
                            onClick = { viewModel.selectPreset(preset) }
                        )
                    }
                    BudsStatusPill(
                        text = "Custom",
                        active = profile.id == "custom" || quickPresets.none { it.id == profile.id },
                        onClick = { onNavigate("sound_studio") }
                    )
                }
            }

            // 5. Bass, Vocal & Treble Controls
            BudsCard {
                BudsSectionHeader(title = "Tone Controls", trailing = if (profile.masterBypass) "Bypassed" else "Live DSP")
                Spacer(modifier = Modifier.height(6.dp))
                BudsLabeledSlider(
                    label = "Bass",
                    valueText = AudioFormatters.formatDb(profile.bass.bassDepthDb),
                    value = profile.bass.bassDepthDb,
                    valueRange = 0f..12f,
                    onValueChange = { viewModel.setQuickBassDepth(it) }
                )
                BudsLabeledSlider(
                    label = "Vocal",
                    valueText = "${(profile.vocal.femaleVocalPresence * 100).toInt()}%",
                    value = profile.vocal.femaleVocalPresence,
                    valueRange = 0f..1f,
                    onValueChange = { viewModel.setQuickVocalClarity(it) }
                )
                BudsLabeledSlider(
                    label = "Treble",
                    valueText = "${(profile.vocal.trebleBrightness * 100).toInt()}%",
                    value = profile.vocal.trebleBrightness,
                    valueRange = 0f..1f,
                    onValueChange = { viewModel.setQuickTrebleBrightness(it) }
                )
            }

            // Real-time Processed Audio Visualization (when playing or active)
            BudsCard(onClick = { onNavigate("audio_lab") }) {
                BudsSectionHeader(
                    title = "Live Audio Spectrum",
                    trailing = if (player.isPlaying) "${metrics.sampleRateHz} Hz" else "Idle"
                )
                Spacer(modifier = Modifier.height(8.dp))
                SpectrumVisualizerCanvas(
                    magnitudes = metrics.spectrumMagnitudes,
                    modifier = Modifier.height(96.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bass Energy", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { metrics.bassEnergy },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = BudsColors.AccentRed,
                            trackColor = BudsColors.Divider
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Treble Energy", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { metrics.trebleEnergy },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                            color = BudsColors.PrimaryText,
                            trackColor = BudsColors.Divider
                        )
                    }
                }
            }

            // 6. Compact Music Player Section
            BudsCard(onClick = { onNavigate("music_player") }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (player.isPlaying) "Now Playing (32-bit DSP)" else "Buds Lab Player",
                            style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed)
                        )
                        Text(
                            text = player.currentTrack?.title ?: "Select local music to play",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = player.currentTrack?.artist ?: "FLAC, WAV, MP3, AAC",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Row {
                        IconButton(onClick = { viewModel.togglePlayPause() }) {
                            Icon(
                                imageVector = if (player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play or Pause",
                                tint = BudsColors.PrimaryText,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.skipNext() }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = BudsColors.PrimaryText)
                        }
                    }
                }
            }

            // Honest External-App Compatibility Card
            BudsCard(elevated = true, onClick = { onNavigate("diagnostics") }) {
                Text(
                    text = if (sysAudio.globalMixProcessingAvailable) "System AudioEffect Active"
                    else "External Apps (Apple Music / YT Music)",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = sysAudio.limitationSummary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
