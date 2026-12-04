package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.RepeatModeState
import com.example.model.VisualizerStyle
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioVisualizerCanvas
import com.example.ui.components.CircularSeekRing
import com.example.ui.components.PlayerBackdrop
import com.example.ui.components.SongDetailsDialog
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.PlayerThemes
import com.example.ui.util.formatDuration
import com.example.ui.viewmodel.MusicViewModel

@Composable
fun FullPlayerScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenLyrics: () -> Unit,
    onOpenArtist: (String) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()

    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerController.isPlaying.collectAsStateWithLifecycle()
    val positionMs by viewModel.playerController.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.playerController.durationMs.collectAsStateWithLifecycle()
    val shuffleEnabled by viewModel.playerController.shuffleEnabled.collectAsStateWithLifecycle()
    val repeatMode by viewModel.playerController.repeatMode.collectAsStateWithLifecycle()
    val speed by viewModel.playerController.playbackSpeed.collectAsStateWithLifecycle()
    val sleepMinutesLeft by viewModel.playerController.sleepTimerMinutesLeft.collectAsStateWithLifecycle()
    val volumeFraction by viewModel.playerController.volumeFraction.collectAsStateWithLifecycle()

    val fftBars by viewModel.audioEffectManager.fftBars.collectAsStateWithLifecycle()
    val hasLiveFft by viewModel.audioEffectManager.hasLiveFft.collectAsStateWithLifecycle()

    DisposableEffect(prefs.keepScreenOn) {
        view.keepScreenOn = prefs.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    val recordAudioLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.audioEffectManager.attachVisualizerIfPermitted()
        }
    }

    var menuExpanded by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showVolumeDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showVisualizerDialog by remember { mutableStateOf(false) }
    var showDetailsDialog by remember { mutableStateOf(false) }
    var showAddPlaylistDialog by remember { mutableStateOf(false) }

    val themeSpec = PlayerThemes.byId(prefs.playerThemeId)
    val accent = themeSpec.accentColor
    val accentSecondary = themeSpec.accentSecondary

    val song = currentSong
    val isFav = song?.id in favoriteIds
    val progress = if (durationMs > 0) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val infiniteTransition = rememberInfiniteTransition(label = "artSpin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    PlayerBackdrop(
        themeId = prefs.playerThemeId,
        artworkUri = song?.artworkUri,
        customWallpaperUri = prefs.customWallpaperUri,
        dynamicColors = dynamicColors
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("player_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = stringResource(R.string.music_player_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onOpenQueue, modifier = Modifier.testTag("player_queue_button")) {
                    Icon(Icons.AutoMirrored.Filled.QueueMusic, contentDescription = "Queue", tint = accent)
                }
                IconButton(onClick = onOpenEqualizer, modifier = Modifier.testTag("player_eq_button")) {
                    Icon(Icons.Filled.Equalizer, contentDescription = "Equalizer", tint = Color.White)
                }
                IconButton(onClick = onOpenThemes, modifier = Modifier.testTag("player_theme_button")) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = "Change artwork / theme", tint = Color.White)
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = Color.White)
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text("Add to playlist") },
                            onClick = { menuExpanded = false; showAddPlaylistDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Song details") },
                            onClick = { menuExpanded = false; showDetailsDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Visualizer style") },
                            onClick = { menuExpanded = false; showVisualizerDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text(if (sleepMinutesLeft != null) "Sleep timer (${sleepMinutesLeft}m)" else "Sleep timer") },
                            onClick = { menuExpanded = false; showSleepDialog = true }
                        )
                        DropdownMenuItem(
                            text = { Text("Open lyrics") },
                            onClick = { menuExpanded = false; onOpenLyrics() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Circular Album Art + Circular Progress Ring + Optional Circular Visualizer
            Box(
                modifier = Modifier.size(292.dp),
                contentAlignment = Alignment.Center
            ) {
                if (prefs.visualizerEnabled && prefs.visualizerStyle == VisualizerStyle.CIRCULAR_RGB) {
                    AudioVisualizerCanvas(
                        style = VisualizerStyle.CIRCULAR_RGB,
                        isPlaying = isPlaying,
                        fftBars = fftBars,
                        hasLiveFft = hasLiveFft,
                        accentColor = accent,
                        accentSecondary = accentSecondary,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                CircularSeekRing(
                    progress = progress,
                    accentColor = accent,
                    accentSecondary = accentSecondary,
                    onSeekProgress = { fraction ->
                        if (durationMs > 0L) {
                            viewModel.playerController.seekTo((fraction * durationMs).toLong())
                        }
                    },
                    modifier = Modifier.size(268.dp)
                )

                AnimatedContent(targetState = song?.id, label = "artTransition") { _ ->
                    ArtworkImage(
                        artworkUri = song?.artworkUri,
                        contentDescription = song?.title ?: "Album Artwork",
                        modifier = Modifier
                            .size(226.dp)
                            .clip(CircleShape)
                            .rotate(if (isPlaying && prefs.rotateAlbumArtwork && prefs.animationsEnabled) spinAngle else 0f)
                    )
                }

                // Current & total timestamps positioned near ring bottom edges
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = formatDuration(positionMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = formatDuration(durationMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Pill Action Bar: Speed, Favorite, Volume
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.12f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showSpeedDialog = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("player_speed_button"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Speed, contentDescription = "Playback speed", tint = Color.White, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${speed}x", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }

                    IconButton(
                        onClick = { song?.let { viewModel.toggleFavorite(it.id) } },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("player_favorite_button")
                    ) {
                        Icon(
                            imageVector = if (isFav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = "Toggle favorite",
                            tint = if (isFav) CoralPink else Color.White
                        )
                    }

                    IconButton(
                        onClick = {
                            viewModel.playerController.refreshVolume()
                            showVolumeDialog = true
                        },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("player_volume_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Volume", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Visualizer Strip (Spectrum / Bars / Waveform)
            if (prefs.visualizerEnabled && prefs.visualizerStyle != VisualizerStyle.CIRCULAR_RGB) {
                AudioVisualizerCanvas(
                    style = prefs.visualizerStyle,
                    isPlaying = isPlaying,
                    fftBars = fftBars,
                    hasLiveFft = hasLiveFft,
                    accentColor = accent,
                    accentSecondary = accentSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .padding(horizontal = 10.dp)
                        .clickable { showVisualizerDialog = true }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Song Information & Lyrics Shortcut
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = song?.title ?: "No track selected",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(enabled = song != null) {
                        song?.let { onOpenArtist(it.artist) }
                    }
                ) {
                    Icon(Icons.Filled.Mic, contentDescription = null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = song?.let { "${it.artist} • ${it.album}" } ?: "Select a track from library",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.85f),
                        textDecoration = TextDecoration.Underline,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (prefs.showLyricsButton) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpenLyrics)
                            .padding(vertical = 2.dp)
                            .testTag("player_lyrics_shortcut")
                    ) {
                        Icon(Icons.Filled.Lyrics, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Lyrics",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accent,
                            textDecoration = TextDecoration.Underline,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Playback Controls Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.playerController.toggleShuffle() },
                    modifier = Modifier.testTag("player_shuffle_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) accent else Color.White.copy(alpha = 0.6f)
                    )
                }
                IconButton(
                    onClick = { viewModel.playerController.skipPrevious() },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("player_prev_button")
                ) {
                    Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CoralPink, CoralOrange)))
                        .clickable { viewModel.playerController.togglePlayPause() }
                        .testTag("player_play_pause_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
                IconButton(
                    onClick = { viewModel.playerController.skipNext() },
                    modifier = Modifier
                        .size(52.dp)
                        .testTag("player_next_button")
                ) {
                    Icon(Icons.Filled.SkipNext, contentDescription = "Next", tint = Color.White, modifier = Modifier.size(34.dp))
                }
                IconButton(
                    onClick = { viewModel.playerController.cycleRepeatMode() },
                    modifier = Modifier.testTag("player_repeat_button")
                ) {
                    val icon = if (repeatMode == RepeatModeState.ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat
                    val tint = if (repeatMode == RepeatModeState.OFF) Color.White.copy(alpha = 0.6f) else accent
                    Icon(imageVector = icon, contentDescription = "Repeat mode", tint = tint)
                }
            }

            // Quick Seek Row (-60s, -30s, -5s, Timer/Vis, +5s, +30s, +60s)
            if (prefs.showQuickSeekControls) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.Black.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuickSeekChip("60<") { viewModel.playerController.seekBy(-60_000L) }
                        QuickSeekChip("30<") { viewModel.playerController.seekBy(-30_000L) }
                        QuickSeekChip("5<") { viewModel.playerController.seekBy(-5_000L) }
                        IconButton(
                            onClick = { showSleepDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bedtime,
                                contentDescription = "Sleep timer",
                                tint = if (sleepMinutesLeft != null) accent else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        QuickSeekChip(">5") { viewModel.playerController.seekBy(5_000L) }
                        QuickSeekChip(">30") { viewModel.playerController.seekBy(30_000L) }
                        QuickSeekChip(">60") { viewModel.playerController.seekBy(60_000L) }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showSpeedDialog) {
        val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Playback Speed") },
            text = {
                Column {
                    speeds.forEach { spd ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.playerController.setPlaybackSpeed(spd)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${spd}x", style = MaterialTheme.typography.bodyLarge)
                            if (spd == speed) Text("Active", color = CoralPink, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSpeedDialog = false }) { Text("Close") } }
        )
    }

    if (showVolumeDialog) {
        AlertDialog(
            onDismissRequest = { showVolumeDialog = false },
            title = { Text("Media Volume") },
            text = {
                Column {
                    Text("${(volumeFraction * 100).toInt()}%", style = MaterialTheme.typography.titleMedium, color = CoralPink)
                    Slider(
                        value = volumeFraction,
                        onValueChange = { viewModel.playerController.setMediaVolumeFraction(it) },
                        colors = SliderDefaults.colors(thumbColor = CoralPink, activeTrackColor = CoralPink)
                    )
                }
            },
            confirmButton = { TextButton(onClick = { showVolumeDialog = false }) { Text("Done") } }
        )
    }

    if (showSleepDialog) {
        val options = listOf(null to "Off", 10 to "10 minutes", 20 to "20 minutes", 30 to "30 minutes", 45 to "45 minutes", 60 to "60 minutes")
        AlertDialog(
            onDismissRequest = { showSleepDialog = false },
            title = { Text("Sleep Timer") },
            text = {
                Column {
                    options.forEach { (mins, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.playerController.setSleepTimer(mins)
                                    showSleepDialog = false
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label)
                            if (mins == sleepMinutesLeft) Text("Active", color = CoralPink)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSleepDialog = false }) { Text("Close") } }
        )
    }

    if (showVisualizerDialog) {
        val hasMicPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        AlertDialog(
            onDismissRequest = { showVisualizerDialog = false },
            title = { Text("Music Visualizer") },
            text = {
                Column {
                    VisualizerStyle.entries.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setVisualizerStyle(style)
                                    showVisualizerDialog = false
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.GraphicEq, null, tint = CoralPink, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(style.label)
                            }
                            if (prefs.visualizerEnabled && prefs.visualizerStyle == style) {
                                Text("Active", color = CoralPink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (!hasMicPerm) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { recordAudioLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                            Text("Enable Live Audio FFT Capture")
                        }
                    }
                    TextButton(onClick = {
                        viewModel.updatePreferences { it.copy(visualizerEnabled = !it.visualizerEnabled) }
                        showVisualizerDialog = false
                    }) {
                        Text(if (prefs.visualizerEnabled) "Disable Visualizer" else "Enable Visualizer")
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVisualizerDialog = false }) { Text("Close") } }
        )
    }

    if (showDetailsDialog && song != null) {
        SongDetailsDialog(song = song, enrichSong = { viewModel.enrichSong(it) }, onDismiss = { showDetailsDialog = false })
    }

    if (showAddPlaylistDialog && song != null) {
        AddToPlaylistDialog(
            playlists = playlists,
            onSelectPlaylist = { viewModel.addSongsToPlaylist(it, listOf(song.id)) },
            onCreateAndAdd = { name -> viewModel.createPlaylist(name, listOf(song.id)) },
            onDismiss = { showAddPlaylistDialog = false }
        )
    }
}

@Composable
private fun QuickSeekChip(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.labelSmall
        )
    }
}
