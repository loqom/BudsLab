package com.budslab.feature.settings

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsLabeledSlider
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsSwitchRow
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.theme.BudsColors
import com.budslab.core.permissions.BudsPermissions
import com.budslab.domain.model.ProcessingQualityMode

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAboutPermissions: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val systemWide by viewModel.systemWideEnabled.collectAsStateWithLifecycle()
    val autoApply by viewModel.autoApplyOnConnect.collectAsStateWithLifecycle()
    val safeLimit by viewModel.safeTestLimit.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "Settings",
            subtitle = "Audio quality, DSP & app info",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard {
                Text("Audio Quality", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProcessingQualityMode.entries.forEach { mode ->
                        BudsStatusPill(
                            text = mode.name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                            active = profile.qualityMode == mode,
                            onClick = { viewModel.setQualityMode(mode) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Maximum quality runs full 32-bit float EQ, harmonic bass synthesis, vocal de-essing, multiband dynamics, and stereo shaping.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            BudsCard {
                Text("DSP Settings", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                BudsSwitchRow(
                    title = "System-Wide AudioEffect Sync",
                    subtitle = "Attempts to sync EQ to Android AudioEffect when permitted by OS",
                    checked = systemWide,
                    onCheckedChange = { viewModel.setSystemWideEnabled(it) }
                )
                BudsSwitchRow(
                    title = "Auto-Apply on Earbuds Connect",
                    subtitle = "Automatically activates your sound profile on A2DP connect",
                    checked = autoApply,
                    onCheckedChange = { viewModel.setAutoApply(it) }
                )
                BudsLabeledSlider(
                    label = "Safe Test Tone Volume Cap",
                    valueText = "${(safeLimit * 100 / 0.35f).toInt()}%",
                    value = safeLimit,
                    valueRange = 0.05f..0.35f,
                    onValueChange = { viewModel.setSafeLimit(it) }
                )
            }

            BudsCard {
                Text("Theme", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Nothing X-Inspired Dark (#000000 / #E53935)", style = MaterialTheme.typography.bodyMedium)
            }

            BudsCard(onClick = onOpenAboutPermissions) {
                Text("About Buds Lab", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Version 1.0.0 • Offline & Privacy-First • Tap for Permissions", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun AboutPermissionsScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var refreshTrigger by remember { mutableIntStateOf(0) }
    val descriptors = remember(refreshTrigger) { BudsPermissions.inspectAll(context) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshTrigger++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "ABOUT & PERMISSIONS",
            subtitle = "PRIVACY-FIRST // ANDROID PERMISSIONS",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BudsCard(accentBorder = true) {
                Text("BUDS LAB v1.0.0", style = MaterialTheme.typography.headlineMedium)
                Text("The Ultimate Sound Laboratory", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "100% offline, open-architecture DSP laboratory. Zero analytics, zero ads, zero cloud telemetry, zero location tracking.",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            BudsSectionHeader(title = "RUNTIME PERMISSIONS")
            descriptors.forEach { perm ->
                BudsCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(perm.title, style = MaterialTheme.typography.titleMedium)
                        BudsStatusPill(if (perm.isGranted) "GRANTED" else "NEEDED", perm.isGranted)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(perm.rationale, style = MaterialTheme.typography.bodyMedium)
                }
            }

            val missing = descriptors.filter { !it.isGranted }.map { it.permission }
            if (missing.isNotEmpty()) {
                Button(
                    onClick = { launcher.launch(missing.toTypedArray()) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed)
                ) {
                    Text("REQUEST MISSING PERMISSIONS")
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
