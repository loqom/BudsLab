package com.budslab.feature.dashboard

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.common.AudioFormatters
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsLabeledSlider
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.theme.BudsColors
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    onFinished: (Boolean) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val onboardingDone by viewModel.onboardingCompleted.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        delay(900L)
        onFinished(onboardingDone)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "BUDS LAB",
                style = MaterialTheme.typography.displayLarge
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "THE ULTIMATE SOUND LABORATORY",
                style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed)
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
            Spacer(modifier = Modifier.height(24.dp))
            Text(text = "BUDS LAB // 01", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
            Text(text = "MAXIMUM-QUALITY AUDIO LABORATORY", style = MaterialTheme.typography.displayMedium)
            Text(
                text = "Engineered for Samsung Galaxy Buds Core (SM-R410) on Nothing Phone 3a, with full 32-bit float DSP inside the local player and honest Android AudioEffect diagnostics.",
                style = MaterialTheme.typography.bodyLarge
            )
            BudsCard {
                Text("DEFAULT SIGNATURE", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Bass + Crystal Vocals", style = MaterialTheme.typography.titleLarge)
                Text("Deep controlled sub-bass, clean mids, crystal vocals, and non-fatiguing treble.", style = MaterialTheme.typography.bodyMedium)
            }
            BudsCard {
                Text("TRANSPARENT ARCHITECTURE", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                Spacer(modifier = Modifier.height(6.dp))
                Text("Offline & Privacy-First", style = MaterialTheme.typography.titleLarge)
                Text("Zero analytics, zero cloud backends, and zero fabricated Bluetooth or system-wide claims.", style = MaterialTheme.typography.bodyMedium)
            }
        }

        Button(
            onClick = {
                viewModel.completeOnboarding()
                onContinue()
            },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed)
        ) {
            Text("ENTER LABORATORY", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun DashboardScreen(
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val buds by viewModel.budsState.collectAsStateWithLifecycle()
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    val sysAudio by viewModel.systemAudio.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshDevices()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "BUDS LAB",
            subtitle = "NOTHING OS // SOUND LABORATORY",
            actions = {
                BudsStatusPill(
                    text = if (profile.masterBypass) "BYPASS" else "DSP ON",
                    active = !profile.masterBypass,
                    onClick = { viewModel.toggleMasterBypass() }
                )
                IconButton(onClick = { onNavigate("settings") }) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = BudsColors.PrimaryText)
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Buds Connection Card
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
                        Text("HARDWARE LINK", style = MaterialTheme.typography.labelSmall)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(buds.deviceName, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = if (buds.isConnected) "${buds.modelCode} • ${buds.codecName}" else "Tap to manage Bluetooth devices",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = buds.overallBatteryPercent?.let { "$it%" } ?: "--%",
                            style = MaterialTheme.typography.displayMedium.copy(
                                color = if (buds.isConnected) BudsColors.AccentRed else BudsColors.SecondaryText
                            )
                        )
                        Text("BATTERY", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            // Active Profile & Quick Controls
            BudsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("ACTIVE SOUND PROFILE", style = MaterialTheme.typography.labelSmall)
                        Text(profile.name, style = MaterialTheme.typography.titleLarge)
                        Text("Mode: ${profile.qualityMode.name.replace('_', ' ')}", style = MaterialTheme.typography.bodyMedium)
                    }
                    OutlinedButton(onClick = { onNavigate("presets") }) {
                        Text("PRESETS", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                BudsLabeledSlider(
                    label = "Bass Depth",
                    valueText = AudioFormatters.formatDb(profile.bass.bassDepthDb),
                    value = profile.bass.bassDepthDb,
                    valueRange = 0f..12f,
                    onValueChange = { viewModel.setQuickBassDepth(it) }
                )
                BudsLabeledSlider(
                    label = "Vocal Clarity",
                    valueText = "${(profile.vocal.femaleVocalPresence * 100).toInt()}%",
                    value = profile.vocal.femaleVocalPresence,
                    valueRange = 0f..1f,
                    onValueChange = { viewModel.setQuickVocalClarity(it) }
                )
            }

            // Mini Music Player Card
            BudsCard(onClick = { onNavigate("music_player") }) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("32-BIT FLOAT PLAYER", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                        Text(
                            text = player.currentTrack?.title ?: "No track playing",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = player.currentTrack?.artist ?: "Open Music Player to browse local tracks",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Row {
                        IconButton(onClick = { viewModel.togglePlayPause() }) {
                            Icon(
                                imageVector = if (player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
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

            // Quick Module Shortcuts
            BudsSectionHeader(title = "LABORATORY MODULES", trailing = "18 SCREENS")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile("SOUND STUDIO", "20-Band EQ", Icons.Default.Equalizer, Modifier.weight(1f)) { onNavigate("sound_studio") }
                ModuleTile("PARAMETRIC", "8-Node Biquad", Icons.Default.Tune, Modifier.weight(1f)) { onNavigate("parametric_eq") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile("BASS LAB", "Harmonic Sub", Icons.Default.GraphicEq, Modifier.weight(1f)) { onNavigate("bass_lab") }
                ModuleTile("VOCAL LAB", "Clarity & De-Ess", Icons.Default.Hearing, Modifier.weight(1f)) { onNavigate("vocal_lab") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile("SPATIAL LAB", "M/S & Crossfeed", Icons.Default.GraphicEq, Modifier.weight(1f)) { onNavigate("spatial_lab") }
                ModuleTile("DYNAMICS", "Comp & Limiter", Icons.Default.Tune, Modifier.weight(1f)) { onNavigate("dynamics") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile("AUDIO LAB", "FFT & Tones", Icons.Default.GraphicEq, Modifier.weight(1f)) { onNavigate("audio_lab") }
                ModuleTile("CALIBRATION", "Personal Fit", Icons.Default.Hearing, Modifier.weight(1f)) { onNavigate("calibration") }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ModuleTile("BT MANAGER", "Paired Devices", Icons.Default.Bluetooth, Modifier.weight(1f)) { onNavigate("bt_manager") }
                ModuleTile("DIAGNOSTICS", "System Audio", Icons.Default.LibraryMusic, Modifier.weight(1f)) { onNavigate("diagnostics") }
            }

            // System Audio Honest Status Footer
            BudsCard(elevated = true, onClick = { onNavigate("diagnostics") }) {
                Text("SYSTEM AUDIO STATUS", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (sysAudio.sessionEffectActive) "Session AudioEffect Active (ID ${sysAudio.activeSessionId})"
                    else "In-App 32-Bit DSP Active • Tap for Android System Compatibility",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
private fun ModuleTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    BudsCard(modifier = modifier, onClick = onClick) {
        Icon(icon, contentDescription = title, tint = BudsColors.AccentRed, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.labelLarge)
        Text(subtitle, style = MaterialTheme.typography.bodyMedium)
    }
}
