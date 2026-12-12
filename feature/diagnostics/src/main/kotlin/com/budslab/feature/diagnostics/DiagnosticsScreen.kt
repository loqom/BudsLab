package com.budslab.feature.diagnostics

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.theme.BudsColors

@Composable
fun DiagnosticsScreen(
    onBack: () -> Unit,
    viewModel: DiagnosticsViewModel = hiltViewModel()
) {
    val cap by viewModel.capabilities.collectAsStateWithLifecycle()
    val attachMsg by viewModel.attachResult.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "AUDIO DIAGNOSTICS",
            subtitle = "ANDROID SYSTEM-WIDE COMPATIBILITY",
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
                Text("HONEST SYSTEM-WIDE REPORT", style = MaterialTheme.typography.labelSmall.copy(color = BudsColors.AccentRed))
                Spacer(modifier = Modifier.height(6.dp))
                Text(cap.limitationSummary, style = MaterialTheme.typography.bodyLarge)
            }

            BudsCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Device", style = MaterialTheme.typography.bodyMedium)
                    Text("${cap.deviceModel} (API ${cap.androidApiLevel})", style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DynamicsProcessing API", style = MaterialTheme.typography.bodyMedium)
                    BudsStatusPill(if (cap.dynamicsProcessingSupported) "AVAILABLE" else "NO", cap.dynamicsProcessingSupported)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Equalizer AudioEffect", style = MaterialTheme.typography.bodyMedium)
                    BudsStatusPill(if (cap.equalizerEffectSupported) "AVAILABLE" else "NO", cap.equalizerEffectSupported)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Session Effect Active", style = MaterialTheme.typography.bodyMedium)
                    BudsStatusPill(if (cap.sessionEffectActive) "SESSION ${cap.activeSessionId}" else "INACTIVE", cap.sessionEffectActive)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.tryAttachGlobalMix() },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = BudsColors.ElevatedSurface)
                ) {
                    Text("TEST GLOBAL MIX (SESSION 0) ATTACHMENT", style = MaterialTheme.typography.labelLarge)
                }
                if (attachMsg != null) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(attachMsg!!, style = MaterialTheme.typography.bodyMedium)
                }
            }

            BudsSectionHeader(title = "DISCOVERED OEM AUDIO EFFECTS (${cap.availableEffectDescriptors.size})")
            BudsCard {
                if (cap.availableEffectDescriptors.isEmpty()) {
                    Text("No AudioEffect descriptors returned by OS.", style = MaterialTheme.typography.bodyMedium)
                } else {
                    cap.availableEffectDescriptors.take(15).forEach { desc ->
                        Text("• $desc", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
