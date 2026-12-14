package com.budslab.feature.devicecontrol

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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.theme.BudsColors
import com.budslab.core.permissions.BudsPermissions
import com.budslab.domain.model.AncMode
import com.budslab.domain.model.CapabilitySupport

@Composable
fun BluetoothManagerScreen(
    onBack: () -> Unit,
    onOpenBudsPanel: () -> Unit,
    viewModel: DeviceControlViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val paired by viewModel.pairedDevices.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()
    var hasBtPerm by remember { mutableStateOf(BudsPermissions.hasBluetoothConnect(context)) }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { res ->
        hasBtPerm = res.values.all { it }
        if (hasBtPerm) viewModel.refresh()
    }

    LaunchedEffect(hasBtPerm) {
        if (hasBtPerm) viewModel.refresh()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "BLUETOOTH MANAGER",
            subtitle = "PAIRED AUDIO DEVICES & SDP",
            onBack = onBack,
            actions = {
                OutlinedButton(onClick = { viewModel.refresh() }) {
                    Text("SCAN", style = MaterialTheme.typography.labelSmall)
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
            if (!hasBtPerm) {
                BudsCard(accentBorder = true) {
                    Text("BLUETOOTH PERMISSION REQUIRED", style = MaterialTheme.typography.labelLarge)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Buds Lab needs BLUETOOTH_CONNECT & BLUETOOTH_SCAN to detect paired Galaxy Buds Core without requesting location access.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { launcher.launch(BudsPermissions.requiredBluetoothPermissions().toTypedArray()) },
                        colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed)
                    ) {
                        Text("GRANT BLUETOOTH PERMISSIONS")
                    }
                }
            }

            if (statusMsg != null) {
                BudsCard(elevated = true) {
                    Text(statusMsg!!, style = MaterialTheme.typography.bodyMedium)
                }
            }

            BudsSectionHeader(title = "BONDED DEVICES (${paired.size})")
            if (paired.isEmpty()) {
                BudsCard {
                    Text("No paired Bluetooth devices found. Pair Galaxy Buds Core in Android Bluetooth Settings.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                paired.forEach { dev ->
                    BudsCard(
                        accentBorder = dev.isConnected,
                        onClick = {
                            viewModel.inspectDevice(dev.macAddress)
                            onOpenBudsPanel()
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.deviceName, style = MaterialTheme.typography.titleMedium)
                                Text("${dev.macAddress} • ${dev.modelCode}", style = MaterialTheme.typography.bodyMedium)
                            }
                            BudsStatusPill(
                                text = if (dev.isConnected) "A2DP" else "PAIRED",
                                active = dev.isConnected
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@Composable
fun GalaxyBudsPanelScreen(
    onBack: () -> Unit,
    onOpenBtManager: () -> Unit = {},
    onOpenDiagnostics: () -> Unit = {},
    viewModel: DeviceControlViewModel = hiltViewModel()
) {
    val state by viewModel.deviceState.collectAsStateWithLifecycle()
    val statusMsg by viewModel.statusMessage.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "Devices",
            subtitle = "Samsung Galaxy Buds Core & Audio Compatibility",
            onBack = onBack,
            actions = {
                OutlinedButton(onClick = onOpenBtManager) {
                    Text("Paired", style = MaterialTheme.typography.labelSmall)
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
            BudsCard(accentBorder = state.isConnected) {
                Text(
                    text = if (state.isConnected) "Connected" else "Disconnected",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (state.isConnected) BudsColors.AccentRed else BudsColors.SecondaryText
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(state.deviceName, style = MaterialTheme.typography.headlineMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (state.isConnected) {
                        "${state.modelCode} • Codec: ${state.codecName} • ${state.sampleRateHz} Hz"
                    } else {
                        "Buds Lab's 32-bit DSP player remains available even without earbuds connected."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Battery", style = MaterialTheme.typography.labelSmall)
                        Text(state.overallBatteryPercent?.let { "$it%" } ?: "Unavailable", style = MaterialTheme.typography.titleLarge)
                    }
                    Column {
                        Text("Codec", style = MaterialTheme.typography.labelSmall)
                        Text(if (state.isConnected) state.codecName else "—", style = MaterialTheme.typography.titleMedium)
                    }
                    Column {
                        Text("Sample Rate", style = MaterialTheme.typography.labelSmall)
                        Text(if (state.sampleRateHz > 0) "${state.sampleRateHz} Hz" else "—", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { viewModel.probeSpp() }, modifier = Modifier.weight(1f)) {
                    Text("Probe SPP")
                }
                OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.weight(1f)) {
                    Text("Audio Compatibility")
                }
            }

            if (statusMsg != null) {
                BudsCard(elevated = true) {
                    Text(statusMsg!!, style = MaterialTheme.typography.bodyMedium)
                }
            }

            BudsCard {
                Text("NOISE CONTROL (CLEAN-ROOM GUARD)", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BudsStatusPill("OFF", state.ancMode == AncMode.OFF) { viewModel.requestAncMode(AncMode.OFF) }
                    BudsStatusPill("ANC", state.ancMode == AncMode.ANC) { viewModel.requestAncMode(AncMode.ANC) }
                    BudsStatusPill("AMBIENT", state.ancMode == AncMode.AMBIENT) { viewModel.requestAncMode(AncMode.AMBIENT) }
                }
            }

            BudsSectionHeader(title = "CAPABILITY REPORT")
            state.capabilities.forEach { cap ->
                BudsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(cap.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        BudsStatusPill(
                            text = cap.support.name.replace('_', ' '),
                            active = cap.support == CapabilitySupport.SUPPORTED
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(cap.detail, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (state.diagnosticLog.isNotEmpty()) {
                BudsSectionHeader(title = "PROTOCOL LOG")
                BudsCard(elevated = true) {
                    state.diagnosticLog.take(8).forEach { line ->
                        Text("• $line", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
