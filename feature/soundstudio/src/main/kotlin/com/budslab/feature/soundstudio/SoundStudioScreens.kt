package com.budslab.feature.soundstudio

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.common.AudioFormatters
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsLabeledSlider
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsSwitchRow
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.components.FrequencyResponseGraph
import com.budslab.core.design.theme.BudsColors
import com.budslab.domain.model.FilterType

@Composable
fun SoundStudioScreen(
    onBack: () -> Unit,
    onNavigateParametric: () -> Unit,
    onNavigateSubLab: (String) -> Unit = {},
    viewModel: SoundStudioViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val slot by viewModel.activeSlot.collectAsStateWithLifecycle()
    val quickPresets by viewModel.quickPresets.collectAsStateWithLifecycle()
    var editRightChannel by remember { mutableStateOf(false) }

    val responseCurve = remember(profile.eq) {
        viewModel.computeResponseCurve(profile)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "Equalizer",
            subtitle = "20-band graphic EQ & advanced DSP",
            onBack = onBack,
            actions = {
                BudsStatusPill(
                    text = if (!profile.masterBypass) "Master On" else "Bypassed",
                    active = !profile.masterBypass,
                    onClick = { viewModel.updateProfile { it.copy(masterBypass = !it.masterBypass) } }
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FrequencyResponseGraph(responsePointsDb = responseCurve)

            // Preset selector strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPresets.forEach { preset ->
                    BudsStatusPill(
                        text = preset.name,
                        active = profile.id == preset.id,
                        onClick = { viewModel.applyPreset(preset) }
                    )
                }
            }

            // A/B & Channel Controls
            BudsCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BudsStatusPill(text = "Slot A", active = slot == "A", onClick = { viewModel.switchSlot("A") })
                    BudsStatusPill(text = "Slot B", active = slot == "B", onClick = { viewModel.switchSlot("B") })
                    Spacer(modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = { viewModel.copyToOtherSlot() }) {
                        Text("Copy A↔B", style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(onClick = { viewModel.resetEq() }) {
                        Text("Reset", style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                BudsSwitchRow(
                    title = "Enable 20-Band Equalizer",
                    checked = profile.eq.enabled,
                    onCheckedChange = { en -> viewModel.updateProfile { it.copy(eq = it.eq.copy(enabled = en)) } }
                )
                BudsLabeledSlider(
                    label = "Preamp Gain",
                    valueText = AudioFormatters.formatDb(profile.eq.preampDb),
                    value = profile.eq.preampDb,
                    valueRange = -12f..6f,
                    onValueChange = { g -> viewModel.updateProfile { it.copy(eq = it.eq.copy(preampDb = g)) } }
                )
                BudsSwitchRow(
                    title = "Auto Headroom Management",
                    subtitle = "Prevents digital clipping when boosting frequencies",
                    checked = profile.eq.autoHeadroom,
                    onCheckedChange = { v -> viewModel.updateProfile { it.copy(eq = it.eq.copy(autoHeadroom = v)) } }
                )
                BudsSwitchRow(
                    title = "Independent L/R Channel EQ",
                    subtitle = "Tune Left and Right earbuds separately",
                    checked = profile.eq.independentChannels,
                    onCheckedChange = { v -> viewModel.updateProfile { it.copy(eq = it.eq.copy(independentChannels = v)) } }
                )
                if (profile.eq.independentChannels) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BudsStatusPill(text = "Edit Left", active = !editRightChannel, onClick = { editRightChannel = false })
                        BudsStatusPill(text = "Edit Right", active = editRightChannel, onClick = { editRightChannel = true })
                    }
                }
            }

            // Sub-labs quick navigation strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onNavigateParametric) { Text("Parametric EQ") }
                OutlinedButton(onClick = { onNavigateSubLab("bass_lab") }) { Text("Bass Lab") }
                OutlinedButton(onClick = { onNavigateSubLab("vocal_lab") }) { Text("Vocal Lab") }
                OutlinedButton(onClick = { onNavigateSubLab("dynamics") }) { Text("Dynamics") }
                OutlinedButton(onClick = { onNavigateSubLab("spatial_lab") }) { Text("Spatial") }
            }

            BudsSectionHeader(
                title = "20-Band Equalizer",
                trailing = if (editRightChannel && profile.eq.independentChannels) "Right Channel" else "Stereo"
            )

            val bands = if (editRightChannel && profile.eq.independentChannels) {
                profile.eq.rightGraphicBands
            } else {
                profile.eq.graphicBands
            }

            BudsCard {
                bands.forEach { band ->
                    BudsLabeledSlider(
                        label = AudioFormatters.formatHz(band.frequencyHz),
                        valueText = AudioFormatters.formatDb(band.gainDb),
                        value = band.gainDb,
                        valueRange = -12f..12f,
                        onValueChange = { newGain ->
                            viewModel.updateGraphicBand(
                                index = band.index,
                                gainDb = newGain,
                                rightChannel = editRightChannel && profile.eq.independentChannels
                            )
                        }
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun ParametricEqScreen(
    onBack: () -> Unit,
    viewModel: SoundStudioViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    var selectedNodeId by remember { mutableIntStateOf(0) }
    val responseCurve = remember(profile.eq) { viewModel.computeResponseCurve(profile) }
    val selectedFilter = profile.eq.parametricFilters.firstOrNull { it.id == selectedNodeId }
        ?: profile.eq.parametricFilters.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "PARAMETRIC EQ",
            subtitle = "BIQUAD FILTER BANK // 8 NODES",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            FrequencyResponseGraph(responsePointsDb = responseCurve)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                profile.eq.parametricFilters.forEach { f ->
                    FilterChip(
                        selected = f.id == selectedFilter.id,
                        onClick = { selectedNodeId = f.id },
                        label = {
                            Text(
                                text = "F${f.id + 1} ${AudioFormatters.formatHz(f.frequencyHz)}",
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BudsColors.AccentRed,
                            selectedLabelColor = BudsColors.PrimaryText
                        )
                    )
                }
            }

            BudsCard(accentBorder = selectedFilter.enabled) {
                BudsSwitchRow(
                    title = "Enable Node F${selectedFilter.id + 1}",
                    checked = selectedFilter.enabled,
                    onCheckedChange = { en -> viewModel.updateParametricFilter(selectedFilter.id, enabled = en) }
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("FILTER TYPE", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterType.entries.forEach { type ->
                        BudsStatusPill(
                            text = type.name.replace('_', ' '),
                            active = selectedFilter.type == type,
                            onClick = { viewModel.updateParametricFilter(selectedFilter.id, type = type) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                BudsLabeledSlider(
                    label = "Center / Cutoff Frequency",
                    valueText = AudioFormatters.formatHz(selectedFilter.frequencyHz),
                    value = selectedFilter.frequencyHz,
                    valueRange = 20f..18000f,
                    onValueChange = { viewModel.updateParametricFilter(selectedFilter.id, freqHz = it) }
                )
                BudsLabeledSlider(
                    label = "Gain",
                    valueText = AudioFormatters.formatDb(selectedFilter.gainDb),
                    value = selectedFilter.gainDb,
                    valueRange = -15f..15f,
                    onValueChange = { viewModel.updateParametricFilter(selectedFilter.id, gainDb = it) }
                )
                BudsLabeledSlider(
                    label = "Q Factor (Bandwidth)",
                    valueText = String.format("%.2f", selectedFilter.q),
                    value = selectedFilter.q,
                    valueRange = 0.2f..10.0f,
                    onValueChange = { viewModel.updateParametricFilter(selectedFilter.id, q = it) }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun BassLabScreen(
    onBack: () -> Unit,
    viewModel: SoundStudioViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val bass = profile.bass

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "BASS LABORATORY",
            subtitle = "SUB-BASS & HARMONIC SYNTHESIS",
            onBack = onBack,
            actions = {
                BudsStatusPill(
                    text = if (bass.enabled) "ON" else "OFF",
                    active = bass.enabled,
                    onClick = { viewModel.updateProfile { it.copy(bass = it.bass.copy(enabled = !it.bass.enabled)) } }
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard {
                BudsLabeledSlider(
                    label = "Sub-Bass Intensity",
                    valueText = "${(bass.subBassIntensity * 100).toInt()}%",
                    value = bass.subBassIntensity,
                    valueRange = 0f..1f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(subBassIntensity = v)) } }
                )
                BudsLabeledSlider(
                    label = "Bass Depth",
                    valueText = AudioFormatters.formatDb(bass.bassDepthDb),
                    value = bass.bassDepthDb,
                    valueRange = 0f..12f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(bassDepthDb = v)) } }
                )
                BudsLabeledSlider(
                    label = "Bass Punch (Transients)",
                    valueText = "${(bass.punch * 100).toInt()}%",
                    value = bass.punch,
                    valueRange = 0f..1f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(punch = v)) } }
                )
                BudsLabeledSlider(
                    label = "Warmth (Saturation)",
                    valueText = "${(bass.warmth * 100).toInt()}%",
                    value = bass.warmth,
                    valueRange = 0f..1f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(warmth = v)) } }
                )
            }

            BudsCard {
                BudsLabeledSlider(
                    label = "Mid-Bass Mud Reduction (215 Hz)",
                    valueText = "-${String.format("%.1f", bass.midBassReductionDb)} dB",
                    value = bass.midBassReductionDb,
                    valueRange = 0f..8f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(midBassReductionDb = v)) } }
                )
                BudsLabeledSlider(
                    label = "Harmonic Bass Synthesis",
                    valueText = "${(bass.harmonicIntensity * 100).toInt()}%",
                    value = bass.harmonicIntensity,
                    valueRange = 0f..1f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(harmonicIntensity = v)) } }
                )
                BudsLabeledSlider(
                    label = "Dynamic Bass Response",
                    valueText = "${(bass.dynamicResponse * 100).toInt()}%",
                    value = bass.dynamicResponse,
                    valueRange = 0f..1f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(dynamicResponse = v)) } }
                )
                BudsLabeledSlider(
                    label = "Bass Crossover Frequency",
                    valueText = AudioFormatters.formatHz(bass.crossoverHz),
                    value = bass.crossoverHz,
                    valueRange = 60f..200f,
                    onValueChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(crossoverHz = v)) } }
                )
                BudsSwitchRow(
                    title = "Bass Safety Limiter",
                    subtitle = "Prevents low-frequency excursion overload and intermodulation",
                    checked = bass.bassSafetyLimiter,
                    onCheckedChange = { v -> viewModel.updateProfile { it.copy(bass = it.bass.copy(bassSafetyLimiter = v)) } }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun VocalLabScreen(
    onBack: () -> Unit,
    viewModel: SoundStudioViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val vocal = profile.vocal

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "VOCAL & CLARITY LAB",
            subtitle = "PRESENCE, DE-ESSER & AIR",
            onBack = onBack,
            actions = {
                BudsStatusPill(
                    text = if (vocal.enabled) "ON" else "OFF",
                    active = vocal.enabled,
                    onClick = { viewModel.updateProfile { it.copy(vocal = it.vocal.copy(enabled = !it.vocal.enabled)) } }
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard {
                BudsLabeledSlider("Male Vocal Presence (1.6 kHz)", "${(vocal.maleVocalPresence * 100).toInt()}%", vocal.maleVocalPresence, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(maleVocalPresence = v)) }
                }
                BudsLabeledSlider("Female Vocal Presence (3.2 kHz)", "${(vocal.femaleVocalPresence * 100).toInt()}%", vocal.femaleVocalPresence, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(femaleVocalPresence = v)) }
                }
                BudsLabeledSlider("Acoustic Instrument Clarity", "${(vocal.acousticClarity * 100).toInt()}%", vocal.acousticClarity, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(acousticClarity = v)) }
                }
                BudsLabeledSlider("Dialogue Clarity", "${(vocal.dialogueClarity * 100).toInt()}%", vocal.dialogueClarity, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(dialogueClarity = v)) }
                }
            }
            BudsCard {
                BudsLabeledSlider("Treble Brightness (7.5 kHz)", "${(vocal.trebleBrightness * 100).toInt()}%", vocal.trebleBrightness, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(trebleBrightness = v)) }
                }
                BudsLabeledSlider("Air Enhancement (12.5 kHz)", "${(vocal.airEnhancement * 100).toInt()}%", vocal.airEnhancement, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(airEnhancement = v)) }
                }
                BudsLabeledSlider("Dynamic De-Esser (6.8 kHz)", "${(vocal.deEsserAmount * 100).toInt()}%", vocal.deEsserAmount, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(deEsserAmount = v)) }
                }
                BudsLabeledSlider("Harshness Reduction (4.3 kHz)", "${(vocal.harshnessReduction * 100).toInt()}%", vocal.harshnessReduction, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(vocal = it.vocal.copy(harshnessReduction = v)) }
                }
                BudsSwitchRow(
                    title = "High-Frequency Fatigue Protection",
                    checked = vocal.highFreqProtection,
                    onCheckedChange = { v -> viewModel.updateProfile { it.copy(vocal = it.vocal.copy(highFreqProtection = v)) } }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun SpatialLabScreen(
    onBack: () -> Unit,
    viewModel: SoundStudioViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val metrics by viewModel.liveMetrics.collectAsStateWithLifecycle()
    val spatial = profile.spatial

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "SPATIAL AUDIO LAB",
            subtitle = "MID-SIDE, CROSSFEED & STAGE",
            onBack = onBack,
            actions = {
                BudsStatusPill(
                    text = if (spatial.enabled) "ON" else "OFF",
                    active = spatial.enabled,
                    onClick = { viewModel.updateProfile { it.copy(spatial = it.spatial.copy(enabled = !it.spatial.enabled)) } }
                )
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard(elevated = true) {
                Text("STEREO CORRELATION", style = MaterialTheme.typography.labelSmall)
                Text(String.format("%.2f", metrics.stereoCorrelation), style = MaterialTheme.typography.displayMedium)
                Text(
                    "Note: Buds Lab uses transparent Mid-Side stereo shaping and headphone crossfeed—not simulated object-based Dolby/360 claims.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            BudsCard {
                BudsLabeledSlider("Stereo Width (0 = Mono)", String.format("%.2fx", spatial.stereoWidth), spatial.stereoWidth, 0f..2f) { v ->
                    viewModel.updateProfile { it.copy(spatial = it.spatial.copy(stereoWidth = v)) }
                }
                BudsLabeledSlider("Mid / Side Balance", String.format("%+.2f", spatial.midSideBalance), spatial.midSideBalance, -1f..1f) { v ->
                    viewModel.updateProfile { it.copy(spatial = it.spatial.copy(midSideBalance = v)) }
                }
                BudsLabeledSlider("Headphone Crossfeed", "${(spatial.crossfeedAmount * 100).toInt()}%", spatial.crossfeedAmount, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(spatial = it.spatial.copy(crossfeedAmount = v)) }
                }
                BudsLabeledSlider("L / R Channel Balance", String.format("%+.2f", spatial.lrBalance), spatial.lrBalance, -1f..1f) { v ->
                    viewModel.updateProfile { it.copy(spatial = it.spatial.copy(lrBalance = v)) }
                }
                BudsLabeledSlider("Virtual Ambience", "${(spatial.virtualAmbience * 100).toInt()}%", spatial.virtualAmbience, 0f..1f) { v ->
                    viewModel.updateProfile { it.copy(spatial = it.spatial.copy(virtualAmbience = v)) }
                }
                BudsSwitchRow(
                    title = "Optional Room Reverb",
                    checked = spatial.reverbEnabled,
                    onCheckedChange = { v -> viewModel.updateProfile { it.copy(spatial = it.spatial.copy(reverbEnabled = v)) } }
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun DynamicsScreen(
    onBack: () -> Unit,
    viewModel: SoundStudioViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val metrics by viewModel.liveMetrics.collectAsStateWithLifecycle()
    val dyn = profile.dynamics

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "DYNAMICS PROCESSING",
            subtitle = "COMPRESSOR, MULTIBAND & LIMITER",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard(accentBorder = metrics.gainReductionDb < -0.5f) {
                Text("GAIN REDUCTION", style = MaterialTheme.typography.labelSmall)
                Text(
                    text = AudioFormatters.formatDb(metrics.gainReductionDb),
                    style = MaterialTheme.typography.displayMedium.copy(color = BudsColors.AccentRed)
                )
            }

            BudsCard {
                BudsSwitchRow("Broadband Compressor", checked = dyn.compressorEnabled, onCheckedChange = { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(compressorEnabled = v)) }
                })
                BudsLabeledSlider("Threshold", AudioFormatters.formatDb(dyn.thresholdDb), dyn.thresholdDb, -40f..0f) { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(thresholdDb = v)) }
                }
                BudsLabeledSlider("Ratio", String.format("%.1f:1", dyn.ratio), dyn.ratio, 1f..10f) { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(ratio = v)) }
                }
                BudsLabeledSlider("Attack", "${dyn.attackMs.toInt()} ms", dyn.attackMs, 1f..80f) { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(attackMs = v)) }
                }
                BudsLabeledSlider("Release", "${dyn.releaseMs.toInt()} ms", dyn.releaseMs, 20f..500f) { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(releaseMs = v)) }
                }
                BudsLabeledSlider("Makeup Gain", AudioFormatters.formatDb(dyn.makeupGainDb), dyn.makeupGainDb, 0f..12f) { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(makeupGainDb = v)) }
                }
            }

            BudsCard {
                BudsSwitchRow("3-Band Multiband Compressor", checked = dyn.multibandEnabled, onCheckedChange = { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(multibandEnabled = v)) }
                })
                BudsSwitchRow("Peak Safety Limiter", checked = dyn.limiterEnabled, onCheckedChange = { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(limiterEnabled = v)) }
                })
                BudsLabeledSlider("Limiter Ceiling", AudioFormatters.formatDb(dyn.limiterCeilingDb), dyn.limiterCeilingDb, -6f..-0.05f) { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(limiterCeilingDb = v)) }
                }
                BudsSwitchRow("Soft Clipper", checked = dyn.softClipperEnabled, onCheckedChange = { v ->
                    viewModel.updateProfile { it.copy(dynamics = it.dynamics.copy(softClipperEnabled = v)) }
                })
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
