package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.lyrics.LrcParser
import com.example.model.RepeatModeState
import com.example.ui.components.PlayerBackdrop
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.NeonCyan
import com.example.ui.util.formatDuration
import com.example.ui.viewmodel.MusicViewModel
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LyricsScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()
    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerController.isPlaying.collectAsStateWithLifecycle()
    val positionMs by viewModel.playerController.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.playerController.durationMs.collectAsStateWithLifecycle()
    val shuffleEnabled by viewModel.playerController.shuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.playerController.repeatMode.collectAsStateWithLifecycle()

    val resolvedLyrics by viewModel.currentLyrics.collectAsStateWithLifecycle()
    val isLoadingLyrics by viewModel.isLoadingLyrics.collectAsStateWithLifecycle()
    val statusMsg by viewModel.lyricsStatusMessage.collectAsStateWithLifecycle()

    var fullScreenMode by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showPasteDialog by remember { mutableStateOf(false) }
    var userScrolledManually by remember { mutableStateOf(false) }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importLyricsFromUri(it) }
    }

    val lyricColors = listOf(Color.White, CoralPink, NeonCyan, EmeraldMint, Color(0xFFFFD54F))
    val activeColor = lyricColors.getOrElse(prefs.lyricsAccentColorIndex) { Color.White }

    val lines = resolvedLyrics?.lines.orEmpty()
    val activeIdx = remember(lines, positionMs) {
        LrcParser.findActiveLineIndex(lines, positionMs)
    }

    val listState = rememberLazyListState()

    LaunchedEffect(activeIdx, prefs.lyricsCenterActive) {
        if (activeIdx >= 0 && !userScrolledManually && lines.isNotEmpty()) {
            val targetIdx = if (prefs.lyricsCenterActive) (activeIdx - 2).coerceAtLeast(0) else activeIdx
            runCatching { listState.animateScrollToItem(targetIdx) }
        }
    }

    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            userScrolledManually = true
        }
    }

    PlayerBackdrop(
        themeId = prefs.playerThemeId,
        artworkUri = currentSong?.artworkUri,
        customWallpaperUri = prefs.customWallpaperUri,
        dynamicColors = dynamicColors
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (!fullScreenMode) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                    },
                    title = {
                        Column {
                            Text(
                                text = currentSong?.title ?: stringResource(R.string.lyrics_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            resolvedLyrics?.let {
                                Text(
                                    text = "${it.source} • ${if (it.isSynced) "Synced" else "Plain"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.65f)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { fullScreenMode = true }) {
                            Icon(Icons.Filled.Fullscreen, contentDescription = "Full-screen lyrics", tint = Color.White)
                        }
                        IconButton(
                            onClick = { showSettingsSheet = true },
                            modifier = Modifier.testTag("lyrics_settings_button")
                        ) {
                            Icon(Icons.Filled.Settings, contentDescription = "Lyrics settings", tint = Color.White)
                        }
                    }
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = { fullScreenMode = false }) {
                        Icon(Icons.Filled.FullscreenExit, contentDescription = "Exit full-screen", tint = Color.White)
                    }
                }
            }

            // Center Lyrics Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (isLoadingLyrics) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = CoralPink)
                        Spacer(Modifier.height(10.dp))
                        Text("Loading lyrics…", color = Color.White.copy(alpha = 0.8f))
                    }
                } else if (lines.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lyrics,
                            contentDescription = null,
                            tint = CoralPink.copy(alpha = 0.8f),
                            modifier = Modifier.size(58.dp)
                        )
                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = stringResource(R.string.no_lyrics_available),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        statusMsg?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, style = MaterialTheme.typography.bodyMedium, color = CoralOrange, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = { importLauncher.launch(arrayOf("text/*", "*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            Icon(Icons.Filled.FileOpen, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Import .LRC / .TXT File")
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { showPasteDialog = true },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            Icon(Icons.Filled.EditNote, null, tint = Color.White)
                            Spacer(Modifier.width(8.dp))
                            Text("Paste or Edit Lyrics", color = Color.White)
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { viewModel.searchOnlineLyrics() },
                            enabled = currentSong != null,
                            modifier = Modifier.fillMaxWidth(0.8f)
                        ) {
                            Icon(Icons.Filled.CloudDownload, null, tint = NeonCyan)
                            Spacer(Modifier.width(8.dp))
                            Text("Lookup Online (LRCLIB)", color = Color.White)
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (userScrolledManually && activeIdx >= 0) {
                            TextButton(
                                onClick = { userScrolledManually = false },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text("Re-sync to active lyric", color = CoralPink)
                            }
                        }
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 48.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            itemsIndexed(lines) { idx, line ->
                                val isActive = idx == activeIdx
                                val distance = if (activeIdx >= 0) abs(idx - activeIdx) else 1
                                val lineAlpha = when {
                                    activeIdx < 0 -> 0.85f
                                    isActive -> 1f
                                    distance <= 2 -> 0.65f
                                    else -> 0.32f
                                }
                                Text(
                                    text = line.text,
                                    fontSize = (if (isActive) prefs.lyricsFontSizeSp + 2f else prefs.lyricsFontSizeSp).sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isActive) activeColor else Color.White.copy(alpha = lineAlpha),
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = line.timestampMs != null) {
                                            line.timestampMs?.let { ts ->
                                                userScrolledManually = false
                                                viewModel.playerController.seekTo(ts)
                                            }
                                        }
                                        .padding(vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Mini Scrubber + Controls
            if (!fullScreenMode) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    val progress = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Slider(
                            value = progress.coerceIn(0f, 1f),
                            onValueChange = { f ->
                                if (durationMs > 0) viewModel.playerController.seekTo((f * durationMs).toLong())
                            },
                            colors = SliderDefaults.colors(thumbColor = CoralPink, activeTrackColor = CoralPink),
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp)
                        )
                        Text(formatDuration(durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.playerController.toggleShuffle() }) {
                            Icon(
                                Icons.Filled.Shuffle,
                                contentDescription = "Shuffle",
                                tint = if (shuffleEnabled) CoralPink else Color.White.copy(alpha = 0.65f)
                            )
                        }
                        IconButton(onClick = { viewModel.playerController.skipPrevious() }) {
                            Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CoralPink, CoralOrange)))
                                .clickable { viewModel.playerController.togglePlayPause() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.playerController.skipNext() }) {
                            Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        IconButton(onClick = { viewModel.playerController.cycleRepeatMode() }) {
                            Icon(
                                if (repeatMode == RepeatModeState.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                                contentDescription = "Repeat",
                                tint = if (repeatMode == RepeatModeState.OFF) Color.White.copy(alpha = 0.65f) else CoralPink
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ModalBottomSheet(onDismissRequest = { showSettingsSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Lyrics Display & Import", style = MaterialTheme.typography.titleLarge)

                Text("Font Size: ${prefs.lyricsFontSizeSp.toInt()}sp", style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = prefs.lyricsFontSizeSp,
                    onValueChange = { sz -> viewModel.updatePreferences { it.copy(lyricsFontSizeSp = sz) } },
                    valueRange = 14f..28f
                )

                Text("Active Lyric Color", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    lyricColors.forEachIndexed { index, color ->
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (prefs.lyricsAccentColorIndex == index) 3.dp else 1.dp,
                                    color = if (prefs.lyricsAccentColorIndex == index) CoralPink else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable {
                                    viewModel.updatePreferences { it.copy(lyricsAccentColorIndex = index) }
                                }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Center active lyric")
                    Switch(
                        checked = prefs.lyricsCenterActive,
                        onCheckedChange = { c -> viewModel.updatePreferences { it.copy(lyricsCenterActive = c) } }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showSettingsSheet = false; importLauncher.launch(arrayOf("text/*", "*/*")) },
                        modifier = Modifier.weight(1f)
                    ) { Text("Import LRC") }
                    OutlinedButton(
                        onClick = { showSettingsSheet = false; showPasteDialog = true },
                        modifier = Modifier.weight(1f)
                    ) { Text("Edit / Paste") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { showSettingsSheet = false; viewModel.searchOnlineLyrics() },
                        modifier = Modifier.weight(1f)
                    ) { Text("Search Online") }
                    if (lines.isNotEmpty()) {
                        TextButton(
                            onClick = { showSettingsSheet = false; viewModel.clearSongLyrics() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Clear Lyrics", color = MaterialTheme.colorScheme.error) }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showPasteDialog) {
        var text by remember { mutableStateOf(resolvedLyrics?.rawText ?: "") }
        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Paste or Edit Lyrics (.LRC supported)") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text("[00:12.00] First lyric line...") },
                    minLines = 6,
                    maxLines = 12,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (text.isNotBlank()) viewModel.saveManualLyrics(text)
                    showPasteDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancel") }
            }
        )
    }
}
