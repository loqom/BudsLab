package com.budslab.feature.musicplayer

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.budslab.core.common.AudioFormatters
import com.budslab.core.design.components.BudsCard
import com.budslab.core.design.components.BudsSectionHeader
import com.budslab.core.design.components.BudsStatusPill
import com.budslab.core.design.components.BudsTopBar
import com.budslab.core.design.components.SpectrumVisualizerCanvas
import com.budslab.core.design.theme.BudsColors
import com.budslab.core.permissions.BudsPermissions
import com.budslab.domain.model.RepeatMode

@Composable
fun MusicPlayerScreen(
    onBack: () -> Unit,
    viewModel: MusicPlayerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    val tracks by viewModel.tracks.collectAsStateWithLifecycle()
    val metrics by viewModel.liveMetrics.collectAsStateWithLifecycle()

    var hasMediaPerm by remember { mutableStateOf(BudsPermissions.hasMediaPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasMediaPerm = results.values.all { it }
        if (hasMediaPerm) viewModel.scanLibrary()
    }

    LaunchedEffect(hasMediaPerm) {
        if (hasMediaPerm) viewModel.scanLibrary()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BudsColors.Background)
    ) {
        BudsTopBar(
            title = "MUSIC PLAYER",
            subtitle = "MEDIA3 + 32-BIT FLOAT DSP",
            onBack = onBack,
            actions = {
                BudsStatusPill(
                    text = if (player.dspBypassed) "RAW" else "DSP ON",
                    active = !player.dspBypassed,
                    onClick = { viewModel.toggleBypass() }
                )
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SpectrumVisualizerCanvas(magnitudes = metrics.spectrumMagnitudes)
            }

            item {
                BudsCard(accentBorder = player.isPlaying) {
                    Text(
                        text = player.currentTrack?.title ?: "Select a Local Track",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = player.currentTrack?.let { "${it.artist} • ${it.album}" } ?: "FLAC, WAV, MP3, AAC supported",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    val dur = player.durationMs.coerceAtLeast(1L).toFloat()
                    Slider(
                        value = player.positionMs.toFloat().coerceIn(0f, dur),
                        onValueChange = { viewModel.seekTo(it.toLong()) },
                        valueRange = 0f..dur,
                        colors = SliderDefaults.colors(
                            thumbColor = BudsColors.PrimaryText,
                            activeTrackColor = BudsColors.AccentRed,
                            inactiveTrackColor = BudsColors.Divider
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(AudioFormatters.formatDuration(player.positionMs), style = MaterialTheme.typography.labelSmall)
                        Text(AudioFormatters.formatDuration(player.durationMs), style = MaterialTheme.typography.labelSmall)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.toggleShuffle() }) {
                            Icon(
                                Icons.Default.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (player.shuffleEnabled) BudsColors.AccentRed else BudsColors.SecondaryText
                            )
                        }
                        IconButton(onClick = { viewModel.previous() }) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = BudsColors.PrimaryText)
                        }
                        IconButton(onClick = { viewModel.togglePlayPause() }, modifier = Modifier.size(56.dp)) {
                            Icon(
                                imageVector = if (player.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Play/Pause",
                                tint = BudsColors.AccentRed,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.next() }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = BudsColors.PrimaryText)
                        }
                        IconButton(onClick = { viewModel.cycleRepeat() }) {
                            Icon(
                                Icons.Default.Repeat,
                                contentDescription = "Repeat",
                                tint = if (player.repeatMode != RepeatMode.OFF) BudsColors.AccentRed else BudsColors.SecondaryText
                            )
                        }
                    }
                }
            }

            if (!hasMediaPerm) {
                item {
                    BudsCard {
                        Text("LOCAL AUDIO PERMISSION REQUIRED", style = MaterialTheme.typography.labelLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Grant audio library permission to browse and play your local FLAC, WAV, MP3, and AAC files.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { permLauncher.launch(BudsPermissions.requiredMediaPermissions().toTypedArray()) },
                            colors = ButtonDefaults.buttonColors(containerColor = BudsColors.AccentRed)
                        ) {
                            Text("GRANT AUDIO ACCESS")
                        }
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BudsSectionHeader(title = "LOCAL LIBRARY (${tracks.size} TRACKS)")
                        OutlinedButton(onClick = { viewModel.scanLibrary() }) {
                            Text("RESCAN", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                if (tracks.isEmpty()) {
                    item {
                        BudsCard {
                            Text("No local audio files found on device.", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                } else {
                    items(tracks, key = { it.id }) { track ->
                        val isCurrent = player.currentTrack?.id == track.id
                        BudsCard(
                            accentBorder = isCurrent,
                            onClick = { viewModel.playTrack(track) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(track.artist, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Text(AudioFormatters.formatDuration(track.durationMs), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(20.dp)) }
        }
    }
}
