package com.example.ui.screens

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.Song
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ArtworkImage
import com.example.ui.components.DeleteSongConfirmDialog
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SongDetailsDialog
import com.example.ui.components.SongOptionsBottomSheet
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.util.formatDuration
import com.example.ui.util.trySetSongAsRingtone
import com.example.ui.viewmodel.MusicViewModel

@Composable
fun AlbumDetailScreen(
    albumId: Long,
    albumName: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenFullPlayer: () -> Unit
) {
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val albumSongs = remember(allSongs, albumId, albumName) {
        allSongs.filter { it.albumId == albumId || it.album == albumName }
            .sortedBy { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE }
    }
    val artwork = albumSongs.firstNotNullOfOrNull { it.artworkUri }
    val subtitle = "${albumSongs.firstOrNull()?.artist ?: "Unknown"} • ${albumSongs.size} songs"

    SongCollectionDetailScreen(
        title = albumName,
        subtitle = subtitle,
        headerArtwork = artwork,
        songs = albumSongs,
        viewModel = viewModel,
        onBack = onBack,
        onOpenFullPlayer = onOpenFullPlayer
    )
}

@Composable
fun ArtistDetailScreen(
    artistName: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (Long, String) -> Unit,
    onOpenFullPlayer: () -> Unit
) {
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artistSongs = remember(allSongs, artistName) { allSongs.filter { it.artist == artistName } }
    val artistAlbums = remember(albums, artistSongs) {
        val ids = artistSongs.map { it.albumId }.toSet()
        albums.filter { it.id in ids }
    }
    val artwork = artistSongs.firstNotNullOfOrNull { it.artworkUri }

    SongCollectionDetailScreen(
        title = artistName,
        subtitle = "${artistAlbums.size} albums • ${artistSongs.size} songs",
        headerArtwork = artwork,
        songs = artistSongs,
        viewModel = viewModel,
        onBack = onBack,
        onOpenFullPlayer = onOpenFullPlayer,
        extraHeaderContent = {
            if (artistAlbums.isNotEmpty()) {
                Text(
                    "Albums",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(artistAlbums, key = { "${it.id}_${it.name}" }) { alb ->
                        Column(
                            modifier = Modifier
                                .width(116.dp)
                                .clickable { onOpenAlbum(alb.id, alb.name) }
                        ) {
                            ArtworkImage(
                                artworkUri = alb.artworkUri,
                                contentDescription = alb.name,
                                modifier = Modifier
                                    .size(116.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(alb.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    )
}

@Composable
fun FolderDetailScreen(
    folderPath: String,
    folderName: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenFullPlayer: () -> Unit
) {
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val folderSongs = remember(allSongs, folderPath) {
        allSongs.filter { (it.folderPath.ifBlank { it.folderName }) == folderPath }
    }
    SongCollectionDetailScreen(
        title = folderName,
        subtitle = "${folderSongs.size} files • $folderPath",
        headerArtwork = folderSongs.firstNotNullOfOrNull { it.artworkUri },
        songs = folderSongs,
        viewModel = viewModel,
        onBack = onBack,
        onOpenFullPlayer = onOpenFullPlayer
    )
}

@Composable
fun GenreDetailScreen(
    genreName: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenFullPlayer: () -> Unit
) {
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val genreSongs = remember(allSongs, genreName) {
        allSongs.filter { it.genre == genreName }
    }
    SongCollectionDetailScreen(
        title = genreName,
        subtitle = "${genreSongs.size} tracks",
        headerArtwork = genreSongs.firstNotNullOfOrNull { it.artworkUri },
        songs = genreSongs,
        viewModel = viewModel,
        onBack = onBack,
        onOpenFullPlayer = onOpenFullPlayer
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    smartType: String,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenFullPlayer: () -> Unit
) {
    val allSongs by viewModel.allSongs.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val favoriteSongs by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()

    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerController.isPlaying.collectAsStateWithLifecycle()
    val positionMs by viewModel.playerController.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.playerController.durationMs.collectAsStateWithLifecycle()

    val isCustomPlaylist = smartType.isBlank() && playlistId > 0L
    val playlistItem = playlists.firstOrNull { it.playlist.id == playlistId }

    val title = when (smartType) {
        "FAVORITES" -> "Favorites"
        "RECENT" -> "Recently Played"
        else -> playlistItem?.playlist?.name ?: "Playlist"
    }

    val songs = remember(smartType, playlistItem, allSongs, favoriteSongs, recentSongs) {
        when (smartType) {
            "FAVORITES" -> favoriteSongs
            "RECENT" -> recentSongs
            else -> {
                val byId = allSongs.associateBy { it.id }
                playlistItem?.songIds?.mapNotNull { byId[it] }.orEmpty()
            }
        }
    }

    var showAddSongsPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                actions = {
                    if (isCustomPlaylist) {
                        IconButton(onClick = { showAddSongsPicker = true }) {
                            Icon(Icons.Filled.Add, contentDescription = "Add songs to playlist")
                        }
                    }
                }
            )
        },
        bottomBar = {
            currentSong?.let { playing ->
                val progress = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    MiniPlayer(
                        song = playing,
                        isPlaying = isPlaying,
                        progressFraction = progress,
                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                        onPrevious = { viewModel.playerController.skipPrevious() },
                        onNext = { viewModel.playerController.skipNext() },
                        onClick = onOpenFullPlayer
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { if (songs.isNotEmpty()) viewModel.playerController.playSongs(songs, 0) },
                    enabled = songs.isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PlayArrow, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Play All (${songs.size})")
                }
                OutlinedButton(
                    onClick = { if (songs.isNotEmpty()) viewModel.playerController.playSongs(songs.shuffled(), 0) },
                    enabled = songs.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Shuffle, null)
                    Spacer(Modifier.width(6.dp))
                    Text("Shuffle")
                }
            }

            if (songs.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isCustomPlaylist) "No songs in this playlist yet. Tap + to add tracks."
                        else "No tracks recorded here yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                    itemsIndexed(songs, key = { idx, s -> "${s.id}_$idx" }) { idx, song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.playerController.playSongs(songs, idx) }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ArtworkImage(
                                artworkUri = song.artworkUri,
                                contentDescription = song.title,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    song.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (song.id == currentSong?.id) CoralPink else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${song.artist} • ${formatDuration(song.durationMs)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            if (isCustomPlaylist && playlistItem != null) {
                                IconButton(
                                    onClick = {
                                        viewModel.movePlaylistSong(playlistId, playlistItem.songIds, idx, idx - 1)
                                    },
                                    enabled = idx > 0
                                ) {
                                    Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    onClick = {
                                        viewModel.movePlaylistSong(playlistId, playlistItem.songIds, idx, idx + 1)
                                    },
                                    enabled = idx < songs.lastIndex
                                ) {
                                    Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down")
                                }
                                IconButton(onClick = { viewModel.removeSongFromPlaylist(playlistId, song.id) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Remove from playlist")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSongsPicker) {
        var picked by remember { mutableStateOf<Set<Long>>(emptySet()) }
        AlertDialog(
            onDismissRequest = { showAddSongsPicker = false },
            title = { Text("Add Songs to $title") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp)) {
                    items(allSongs, key = { it.id }) { s ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    picked = if (s.id in picked) picked - s.id else picked + s.id
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = s.id in picked,
                                onCheckedChange = {
                                    picked = if (s.id in picked) picked - s.id else picked + s.id
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(s.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(s.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.addSongsToPlaylist(playlistId, picked.toList())
                    showAddSongsPicker = false
                }) { Text("Add (${picked.size})") }
            },
            dismissButton = {
                TextButton(onClick = { showAddSongsPicker = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SongCollectionDetailScreen(
    title: String,
    subtitle: String,
    headerArtwork: android.net.Uri?,
    songs: List<Song>,
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenFullPlayer: () -> Unit,
    extraHeaderContent: @Composable (() -> Unit)? = null
) {
    val context = LocalContext.current
    val favoriteIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerController.isPlaying.collectAsStateWithLifecycle()
    val positionMs by viewModel.playerController.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.playerController.durationMs.collectAsStateWithLifecycle()

    var optionSong by remember { mutableStateOf<Song?>(null) }
    var detailSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistSongs by remember { mutableStateOf<List<Long>?>(null) }
    var deleteConfirmSong by remember { mutableStateOf<Song?>(null) }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            deleteConfirmSong?.let { viewModel.removeDeletedSongsFromLibrary(setOf(it.id)) }
        }
        deleteConfirmSong = null
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        },
        bottomBar = {
            currentSong?.let { playing ->
                val progress = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
                Box(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
                    MiniPlayer(
                        song = playing,
                        isPlaying = isPlaying,
                        progressFraction = progress,
                        onTogglePlayPause = { viewModel.playerController.togglePlayPause() },
                        onPrevious = { viewModel.playerController.skipPrevious() },
                        onNext = { viewModel.playerController.skipNext() },
                        onClick = onOpenFullPlayer
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 18.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(CoralPink.copy(alpha = 0.14f), Color.Transparent)))
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArtworkImage(
                        artworkUri = headerArtwork,
                        contentDescription = title,
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { if (songs.isNotEmpty()) viewModel.playerController.playSongs(songs, 0) },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Play")
                            }
                            OutlinedButton(
                                onClick = { if (songs.isNotEmpty()) viewModel.playerController.playSongs(songs.shuffled(), 0) },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.Shuffle, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Shuffle")
                            }
                        }
                    }
                }
            }

            if (extraHeaderContent != null) {
                item { extraHeaderContent() }
            }

            itemsIndexed(songs, key = { _, item -> item.id }) { idx, song ->
                SongRowItem(
                    song = song,
                    isPlayingCurrent = song.id == currentSong?.id,
                    onClick = { viewModel.playerController.playSongs(songs, idx) },
                    onMenuClick = { optionSong = song }
                )
            }
        }
    }

    optionSong?.let { song ->
        SongOptionsBottomSheet(
            song = song,
            isFavorite = song.id in favoriteIds,
            onDismiss = { optionSong = null },
            onPlay = {
                val idx = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                viewModel.playerController.playSongs(songs, idx)
            },
            onPlayNext = { viewModel.playerController.playNext(song) },
            onAddToQueue = { viewModel.playerController.addToQueue(song) },
            onAddToPlaylist = { addPlaylistSongs = listOf(song.id) },
            onToggleFavorite = { viewModel.toggleFavorite(song.id) },
            onViewDetails = { detailSong = song },
            onSetAsRingtone = {
                val res = trySetSongAsRingtone(context, song)
                viewModel.showMessage(res.getOrElse { it.message ?: "Unable to set ringtone" })
            },
            onDelete = { deleteConfirmSong = song }
        )
    }

    detailSong?.let { song ->
        SongDetailsDialog(song = song, enrichSong = { viewModel.enrichSong(it) }, onDismiss = { detailSong = null })
    }

    addPlaylistSongs?.let { ids ->
        AddToPlaylistDialog(
            playlists = playlists,
            onSelectPlaylist = { plId -> viewModel.addSongsToPlaylist(plId, ids) },
            onCreateAndAdd = { name -> viewModel.createPlaylist(name, ids) },
            onDismiss = { addPlaylistSongs = null }
        )
    }

    deleteConfirmSong?.let { song ->
        DeleteSongConfirmDialog(
            song = song,
            onConfirm = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val pending = MediaStore.createDeleteRequest(context.contentResolver, listOf(song.contentUri))
                    deleteSenderLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else {
                    viewModel.deleteSongLegacy(song)
                    deleteConfirmSong = null
                }
            },
            onDismiss = { deleteConfirmSong = null }
        )
    }
}
