package com.budslab.feature.presets

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.theme.BudsColors

@Composable
fun PresetLibraryScreen(
    onBack: () -> Unit,
    viewModel: PresetsViewModel = hiltViewModel()
) {
    val presets by viewModel.presets.collectAsStateWithLifecycle()
    val active by viewModel.activeProfile.collectAsStateWithLifecycle()
    val exportedJson by viewModel.exportedJson.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current

    var showSaveDialog by remember { mutableStateOf(false) }
    var showImportDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var importText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "PRESET LIBRARY",
            subtitle = "${presets.size} PROFILES // JSON SCHEMA V1",
            onBack = onBack,
            actions = {
                OutlinedButton(onClick = { showImportDialog = true }) {
                    Text("IMPORT", style = MaterialTheme.typography.labelSmall)
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Button(
                    onClick = { showSaveDialog = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed)
                ) {
                    Text("SAVE CURRENT TUNING AS CUSTOM PRESET", style = MaterialTheme.typography.labelLarge)
                }
            }

            if (message != null) {
                item {
                    BudsCard(elevated = true) {
                        Text(message!!, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            items(presets, key = { it.id }) { preset ->
                val isSelected = active.id == preset.id || active.name == preset.name
                BudsCard(
                    accentBorder = isSelected,
                    onClick = { viewModel.applyPreset(preset) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(preset.name, style = MaterialTheme.typography.titleMedium)
                                BudsStatusPill(
                                    text = if (preset.isBuiltIn) preset.category.name else "CUSTOM",
                                    active = isSelected
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(preset.description, style = MaterialTheme.typography.bodyMedium)
                        }
                        Row {
                            IconButton(onClick = { viewModel.exportPreset(preset) }) {
                                Icon(Icons.Default.Share, contentDescription = "Export JSON", tint = BudsColors.PrimaryText)
                            }
                            if (!preset.isBuiltIn) {
                                IconButton(onClick = { viewModel.deletePreset(preset.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = BudsColors.AccentRed)
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Preset") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Preset Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveCurrentAsCustom(newName)
                    newName = ""
                    showSaveDialog = false
                }) { Text("SAVE") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("CANCEL") }
            }
        )
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Import Preset JSON") },
            text = {
                OutlinedTextField(
                    value = importText,
                    onValueChange = { importText = it },
                    label = { Text("Paste BudsLab JSON") },
                    minLines = 4
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.importJson(importText)
                    importText = ""
                    showImportDialog = false
                }) { Text("IMPORT") }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) { Text("CANCEL") }
            }
        )
    }

    if (exportedJson != null) {
        AlertDialog(
            onDismissRequest = { viewModel.clearExport() },
            title = { Text("Exported Preset JSON") },
            text = {
                Text(exportedJson!!.take(500) + if (exportedJson!!.length > 500) "..." else "", style = MaterialTheme.typography.bodyMedium)
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(exportedJson!!))
                    viewModel.clearExport()
                }) { Text("COPY JSON") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.clearExport() }) { Text("CLOSE") }
            }
        )
    }
}
