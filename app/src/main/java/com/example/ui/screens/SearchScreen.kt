package com.example.ui.screens

import android.app.Activity
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.SearchFilter
import com.example.model.Song
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.DeleteSongConfirmDialog
import com.example.ui.components.SongDetailsDialog
import com.example.ui.components.SongOptionsBottomSheet
import com.example.ui.theme.CoralPink
import com.example.ui.util.trySetSongAsRingtone
import com.example.ui.viewmodel.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenAlbum: (Long, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    onOpenFolder: (String, String) -> Unit
) {
    val context = LocalContext.current
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val activeFilter by viewModel.searchFilter.collectAsStateWithLifecycle()
    val matchedSongs by viewModel.filteredSearchSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()

    val q = query.trim().lowercase()
    val matchedAlbums = remember(albums, q) {
        if (q.isBlank()) emptyList() else albums.filter { it.name.lowercase().contains(q) }.take(6)
    }
    val matchedArtists = remember(artists, q) {
        if (q.isBlank()) emptyList() else artists.filter { it.name.lowercase().contains(q) }.take(6)
    }
    val matchedPlaylists = remember(playlists, q) {
        if (q.isBlank()) emptyList() else playlists.filter { it.playlist.name.lowercase().contains(q) }.take(6)
    }
    val matchedFolders = remember(folders, q) {
        if (q.isBlank()) emptyList() else folders.filter { it.name.lowercase().contains(q) }.take(6)
    }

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
                title = { Text("Search Library") }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { viewModel.updateSearchQuery(it) },
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .testTag("global_search_input")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(SearchFilter.entries) { filter ->
                    FilterChip(
                        selected = filter == activeFilter,
                        onClick = { viewModel.updateSearchFilter(filter) },
                        label = { Text(filter.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralPink.copy(alpha = 0.22f),
                            selectedLabelColor = CoralPink
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                if (matchedAlbums.isNotEmpty() || matchedArtists.isNotEmpty() || matchedPlaylists.isNotEmpty() || matchedFolders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Collections",
                            style = MaterialTheme.typography.labelLarge,
                            color = CoralPink,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(matchedArtists) { art ->
                                SuggestionChip(
                                    onClick = { onOpenArtist(art.name) },
                                    label = { Text(art.name) },
                                    icon = { Icon(Icons.Filled.Person, null) }
                                )
                            }
                            items(matchedAlbums) { alb ->
                                SuggestionChip(
                                    onClick = { onOpenAlbum(alb.id, alb.name) },
                                    label = { Text(alb.name) },
                                    icon = { Icon(Icons.Filled.Album, null) }
                                )
                            }
                            items(matchedPlaylists) { pl ->
                                SuggestionChip(
                                    onClick = { onOpenPlaylist(pl.playlist.id, "") },
                                    label = { Text(pl.playlist.name) },
                                    icon = { Icon(Icons.Filled.LibraryMusic, null) }
                                )
                            }
                            items(matchedFolders) { fld ->
                                SuggestionChip(
                                    onClick = { onOpenFolder(fld.path, fld.name) },
                                    label = { Text(fld.name) },
                                    icon = { Icon(Icons.Filled.Folder, null) }
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }

                item {
                    Text(
                        text = "Tracks (${matchedSongs.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }

                if (matchedSongs.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No matching tracks", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                } else {
                    itemsIndexed(matchedSongs, key = { _, s -> s.id }) { idx, song ->
                        SongRowItem(
                            song = song,
                            isPlayingCurrent = song.id == currentSong?.id,
                            onClick = { viewModel.playerController.playSongs(matchedSongs, idx) },
                            onMenuClick = { optionSong = song }
                        )
                    }
                }
            }
        }
    }

    optionSong?.let { song ->
        SongOptionsBottomSheet(
            song = song,
            isFavorite = song.id in favoriteIds,
            onDismiss = { optionSong = null },
            onPlay = {
                val idx = matchedSongs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                viewModel.playerController.playSongs(matchedSongs, idx)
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
