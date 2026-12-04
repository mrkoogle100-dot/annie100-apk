package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.repository.PlaylistWithItems
import com.example.model.Album
import com.example.model.Artist
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.LibraryTab
import com.example.model.Song
import com.example.model.SortOrder
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.ArtworkImage
import com.example.ui.components.DeleteSongConfirmDialog
import com.example.ui.components.MiniPlayer
import com.example.ui.components.SongDetailsDialog
import com.example.ui.components.SongOptionsBottomSheet
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.ElectricViolet
import com.example.ui.util.formatDuration
import com.example.ui.util.trySetSongAsRingtone
import com.example.ui.viewmodel.MusicViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeLibraryScreen(
    viewModel: MusicViewModel,
    onOpenFullPlayer: () -> Unit,
    onOpenAlbum: (Long, String) -> Unit,
    onOpenArtist: (String) -> Unit,
    onOpenPlaylist: (Long, String) -> Unit,
    onOpenFolder: (String, String) -> Unit,
    onOpenGenre: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDuplicateDetector: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionsToRequest = buildList {
        add(audioPermission)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.POST_NOTIFICATIONS)
        }
    }.toTypedArray()

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val audioGranted = grants[audioPermission] == true ||
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED
        hasAudioPermission = audioGranted
        if (audioGranted) {
            viewModel.scanLibrary()
        }
    }

    LaunchedEffect(hasAudioPermission) {
        if (hasAudioPermission) {
            viewModel.scanLibrary()
        } else {
            permLauncher.launch(permissionsToRequest)
        }
    }

    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val albums by viewModel.albums.collectAsStateWithLifecycle()
    val artists by viewModel.artists.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteSongIds.collectAsStateWithLifecycle()
    val recentSongs by viewModel.recentSongs.collectAsStateWithLifecycle()
    val isScanning by viewModel.isScanning.collectAsStateWithLifecycle()

    val isMultiSelect by viewModel.isMultiSelectMode.collectAsStateWithLifecycle()
    val selectedSongIds by viewModel.selectedSongIds.collectAsStateWithLifecycle()

    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()
    val isPlaying by viewModel.playerController.isPlaying.collectAsStateWithLifecycle()
    val positionMs by viewModel.playerController.positionMs.collectAsStateWithLifecycle()
    val durationMs by viewModel.playerController.durationMs.collectAsStateWithLifecycle()

    val snackbarMsg by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    LaunchedEffect(snackbarMsg) {
        snackbarMsg?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearMessage()
        }
    }

    // Dialog / BottomSheet states
    var optionSong by remember { mutableStateOf<Song?>(null) }
    var detailSong by remember { mutableStateOf<Song?>(null) }
    var addPlaylistSongs by remember { mutableStateOf<List<Long>?>(null) }
    var deleteConfirmSong by remember { mutableStateOf<Song?>(null) }
    var showCreatePlaylistDialog by remember { mutableStateOf(false) }
    var renamePlaylistTarget by remember { mutableStateOf<PlaylistWithItems?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            deleteConfirmSong?.let { removed ->
                viewModel.removeDeletedSongsFromLibrary(setOf(removed.id))
                viewModel.showMessage("Deleted \"${removed.title}\"")
            }
        }
        deleteConfirmSong = null
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFF3E1535), Color(0xFF1A1438))))
                        .padding(horizontal = 20.dp, vertical = 28.dp)
                ) {
                    Column {
                        Icon(
                            imageVector = Icons.Filled.LibraryMusic,
                            contentDescription = null,
                            tint = CoralPink,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "HD Music Player",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "${songs.size} tracks • Offline Hi-Fi",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                NavigationDrawerItem(
                    label = { Text("Music Library") },
                    icon = { Icon(Icons.Filled.LibraryMusic, null) },
                    selected = true,
                    onClick = { scope.launch { drawerState.close() } }
                )
                NavigationDrawerItem(
                    label = { Text("Equalizer") },
                    icon = { Icon(Icons.Filled.Equalizer, null) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenEqualizer() }
                )
                NavigationDrawerItem(
                    label = { Text("Themes & Wallpapers") },
                    icon = { Icon(Icons.Filled.Palette, null) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenThemes() }
                )
                NavigationDrawerItem(
                    label = { Text("Duplicate File Detector") },
                    icon = { Icon(Icons.Filled.FindInPage, null, tint = CoralPink) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenDuplicateDetector() }
                )
                NavigationDrawerItem(
                    label = { Text("Favorites (${favoriteIds.size})") },
                    icon = { Icon(Icons.Filled.Favorite, null) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenPlaylist(-1L, "FAVORITES") }
                )
                NavigationDrawerItem(
                    label = { Text("Recently Played (${recentSongs.size})") },
                    icon = { Icon(Icons.Filled.History, null) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenPlaylist(-2L, "RECENT") }
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                NavigationDrawerItem(
                    label = { Text("Settings") },
                    icon = { Icon(Icons.Filled.Settings, null) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenSettings() }
                )
                NavigationDrawerItem(
                    label = { Text("About Application") },
                    icon = { Icon(Icons.Filled.Info, null) },
                    selected = false,
                    onClick = { scope.launch { drawerState.close() }; onOpenAbout() }
                )
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                    ),
                    navigationIcon = {
                        if (isMultiSelect) {
                            IconButton(onClick = { viewModel.toggleMultiSelect(false) }) {
                                Icon(Icons.Filled.Close, contentDescription = "Exit multi-select")
                            }
                        } else {
                            IconButton(
                                onClick = { scope.launch { drawerState.open() } },
                                modifier = Modifier.testTag("drawer_button")
                            ) {
                                Icon(Icons.Filled.Menu, contentDescription = "Open menu")
                            }
                        }
                    },
                    title = {
                        Text(
                            text = if (isMultiSelect) "${selectedSongIds.size} selected" else when (selectedTab) {
                                LibraryTab.SONGS -> "Songs"
                                LibraryTab.ALBUMS -> "Albums"
                                LibraryTab.ARTISTS -> "Artists"
                                LibraryTab.PLAYLISTS -> "Playlists"
                                LibraryTab.FOLDERS -> "Folders"
                                LibraryTab.GENRES -> "Genres"
                            },
                            style = MaterialTheme.typography.titleLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    actions = {
                        if (isMultiSelect) {
                            IconButton(onClick = { viewModel.selectAllSongs(songs) }) {
                                Icon(Icons.Filled.SelectAll, contentDescription = "Select all")
                            }
                            IconButton(onClick = { viewModel.playSelectedSongs() }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Play selected")
                            }
                            IconButton(onClick = {
                                if (selectedSongIds.isNotEmpty()) {
                                    addPlaylistSongs = selectedSongIds.toList()
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Filled.PlaylistAdd, contentDescription = "Add selected to playlist")
                            }
                        } else {
                            IconButton(
                                onClick = onOpenSearch,
                                modifier = Modifier.testTag("search_button")
                            ) {
                                Icon(Icons.Filled.Search, contentDescription = "Search")
                            }
                            IconButton(
                                onClick = { onOpenPlaylist(-2L, "RECENT") },
                                modifier = Modifier.testTag("history_button")
                            ) {
                                Icon(Icons.Filled.History, contentDescription = "Recently played")
                            }
                            IconButton(
                                onClick = {
                                    viewModel.selectTab(LibraryTab.SONGS)
                                    viewModel.toggleMultiSelect(true)
                                },
                                modifier = Modifier.testTag("multi_select_button")
                            ) {
                                Icon(Icons.Filled.Checklist, contentDescription = "Select multiple songs")
                            }
                        }
                    }
                )
            },
            floatingActionButton = {
                if (selectedTab == LibraryTab.PLAYLISTS && hasAudioPermission) {
                    FloatingActionButton(
                        onClick = { showCreatePlaylistDialog = true },
                        containerColor = CoralPink,
                        contentColor = Color.White,
                        modifier = Modifier
                            .padding(bottom = if (currentSong != null) 72.dp else 0.dp)
                            .testTag("create_playlist_fab")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "Create playlist")
                    }
                }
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
                // Navigation Tabs
                val tabs = LibraryTab.entries
                ScrollableTabRow(
                    selectedTabIndex = tabs.indexOf(selectedTab),
                    edgePadding = 12.dp,
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    contentColor = CoralPink,
                    indicator = { tabPositions ->
                        val idx = tabs.indexOf(selectedTab)
                        if (idx in tabPositions.indices) {
                            TabRowDefaults.SecondaryIndicator(
                                modifier = Modifier.tabIndicatorOffset(tabPositions[idx]),
                                color = CoralPink,
                                height = 3.dp
                            )
                        }
                    }
                ) {
                    tabs.forEach { tab ->
                        val selected = tab == selectedTab
                        Tab(
                            selected = selected,
                            onClick = { viewModel.selectTab(tab) },
                            text = {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) CoralPink else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        )
                    }
                }

                if (!hasAudioPermission) {
                    PermissionRequiredCard(
                        onGrant = { permLauncher.launch(permissionsToRequest) }
                    )
                } else {
                    when (selectedTab) {
                        LibraryTab.SONGS -> SongsTabContent(
                            songs = songs,
                            isScanning = isScanning,
                            sortOrder = prefs.sortOrder,
                            sortMenuExpanded = sortMenuExpanded,
                            onSortMenuToggle = { sortMenuExpanded = it },
                            onSelectSort = { viewModel.setSortOrder(it) },
                            isMultiSelect = isMultiSelect,
                            selectedIds = selectedSongIds,
                            currentSongId = currentSong?.id,
                            onPlayAll = { if (songs.isNotEmpty()) viewModel.playerController.playSongs(songs, 0) },
                            onShuffleAll = {
                                if (songs.isNotEmpty()) {
                                    viewModel.playerController.playSongs(songs.shuffled(), 0)
                                }
                            },
                            onRescan = { viewModel.scanLibrary() },
                            onSongClick = { idx, song ->
                                if (isMultiSelect) viewModel.toggleSongSelection(song.id)
                                else viewModel.playerController.playSongs(songs, idx)
                            },
                            onSongMenu = { optionSong = it }
                        )

                        LibraryTab.ALBUMS -> AlbumsTabContent(
                            albums = albums,
                            isGrid = prefs.albumsGridMode,
                            onToggleGrid = { viewModel.toggleAlbumsGridMode() },
                            onAlbumClick = { album -> onOpenAlbum(album.id, album.name) }
                        )

                        LibraryTab.ARTISTS -> ArtistsTabContent(
                            artists = artists,
                            onArtistClick = { artist -> onOpenArtist(artist.name) }
                        )

                        LibraryTab.PLAYLISTS -> PlaylistsTabContent(
                            playlists = playlists,
                            favoritesCount = favoriteIds.size,
                            recentCount = recentSongs.size,
                            onOpenFavorites = { onOpenPlaylist(-1L, "FAVORITES") },
                            onOpenRecent = { onOpenPlaylist(-2L, "RECENT") },
                            onOpenPlaylist = { pl -> onOpenPlaylist(pl.playlist.id, "") },
                            onRenamePlaylist = { renamePlaylistTarget = it },
                            onDeletePlaylist = { viewModel.deletePlaylist(it.playlist.id) },
                            onPlayPlaylist = { pl ->
                                val byId = songs.associateBy { it.id }
                                val list = pl.songIds.mapNotNull { byId[it] }
                                if (list.isNotEmpty()) viewModel.playerController.playSongs(list, 0)
                            }
                        )

                        LibraryTab.FOLDERS -> FoldersTabContent(
                            folders = folders,
                            onFolderClick = { f -> onOpenFolder(f.path, f.name) },
                            onPlayFolder = { f ->
                                val folderSongs = songs.filter {
                                    (it.folderPath.ifBlank { it.folderName }) == f.path
                                }
                                if (folderSongs.isNotEmpty()) viewModel.playerController.playSongs(folderSongs, 0)
                            }
                        )

                        LibraryTab.GENRES -> GenresTabContent(
                            genres = genres,
                            onGenreClick = { g -> onOpenGenre(g.name) }
                        )
                    }
                }
            }
        }
    }

    // Option Bottom Sheet
    optionSong?.let { song ->
        SongOptionsBottomSheet(
            song = song,
            isFavorite = song.id in favoriteIds,
            onDismiss = { optionSong = null },
            onPlay = {
                val idx = songs.indexOfFirst { it.id == song.id }.coerceAtLeast(0)
                viewModel.playerController.playSongs(songs, idx)
            },
            onPlayNext = {
                viewModel.playerController.playNext(song)
                viewModel.showMessage("\"${song.title}\" will play next")
            },
            onAddToQueue = {
                viewModel.playerController.addToQueue(song)
                viewModel.showMessage("Added \"${song.title}\" to queue")
            },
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
        SongDetailsDialog(
            song = song,
            enrichSong = { viewModel.enrichSong(it) },
            onDismiss = { detailSong = null }
        )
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
                    val pending = MediaStore.createDeleteRequest(
                        context.contentResolver,
                        listOf(song.contentUri)
                    )
                    deleteSenderLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                } else {
                    viewModel.deleteSongLegacy(song)
                    deleteConfirmSong = null
                }
            },
            onDismiss = { deleteConfirmSong = null }
        )
    }

    if (showCreatePlaylistDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylistDialog = false },
            title = { Text("Create Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.createPlaylist(name)
                        showCreatePlaylistDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylistDialog = false }) { Text("Cancel") }
            }
        )
    }

    renamePlaylistTarget?.let { pl ->
        var name by remember { mutableStateOf(pl.playlist.name) }
        AlertDialog(
            onDismissRequest = { renamePlaylistTarget = null },
            title = { Text("Rename Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.renamePlaylist(pl.playlist.id, name)
                        renamePlaylistTarget = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamePlaylistTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PermissionRequiredCard(onGrant: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(CoralPink.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                tint = CoralPink,
                modifier = Modifier.size(42.dp)
            )
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = stringResource(R.string.permission_audio_title),
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.permission_audio_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(22.dp))
        Button(
            onClick = onGrant,
            colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
            modifier = Modifier.testTag("grant_permission_button")
        ) {
            Text(stringResource(R.string.grant_permission))
        }
    }
}

@Composable
private fun SongsTabContent(
    songs: List<Song>,
    isScanning: Boolean,
    sortOrder: SortOrder,
    sortMenuExpanded: Boolean,
    onSortMenuToggle: (Boolean) -> Unit,
    onSelectSort: (SortOrder) -> Unit,
    isMultiSelect: Boolean,
    selectedIds: Set<Long>,
    currentSongId: Long?,
    onPlayAll: () -> Unit,
    onShuffleAll: () -> Unit,
    onRescan: () -> Unit,
    onSongClick: (Int, Song) -> Unit,
    onSongMenu: (Song) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${songs.size} tracks • ${sortOrder.label}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            IconButton(onClick = onPlayAll, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.PlayArrow, contentDescription = "Play all", tint = CoralPink)
            }
            IconButton(onClick = onShuffleAll, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Filled.Shuffle, contentDescription = "Shuffle all")
            }
            Box {
                IconButton(onClick = { onSortMenuToggle(true) }, modifier = Modifier.size(40.dp)) {
                    Icon(Icons.AutoMirrored.Filled.Sort, contentDescription = "Sort songs")
                }
                DropdownMenu(
                    expanded = sortMenuExpanded,
                    onDismissRequest = { onSortMenuToggle(false) }
                ) {
                    SortOrder.entries.forEach { order ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = order.label,
                                    color = if (order == sortOrder) CoralPink else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                onSelectSort(order)
                                onSortMenuToggle(false)
                            }
                        )
                    }
                }
            }
        }

        if (isScanning && songs.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CoralPink)
            }
        } else if (songs.isEmpty()) {
            EmptyLibraryState(onRescan = onRescan)
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(songs, key = { _, item -> item.id }) { idx, song ->
                    SongRowItem(
                        song = song,
                        isPlayingCurrent = song.id == currentSongId,
                        isMultiSelect = isMultiSelect,
                        isSelected = song.id in selectedIds,
                        onClick = { onSongClick(idx, song) },
                        onMenuClick = { onSongMenu(song) }
                    )
                }
            }
        }
    }
}

@Composable
fun SongRowItem(
    song: Song,
    isPlayingCurrent: Boolean,
    isMultiSelect: Boolean = false,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onMenuClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (isMultiSelect) {
            Checkbox(
                checked = isSelected,
                onCheckedChange = { onClick() }
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        ArtworkImage(
            artworkUri = song.artworkUri,
            contentDescription = song.title,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(10.dp))
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isPlayingCurrent) CoralPink else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${song.artist} • ${formatDuration(song.durationMs)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (!isMultiSelect) {
            IconButton(
                onClick = onMenuClick,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MoreVert,
                    contentDescription = "Song options",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AlbumsTabContent(
    albums: List<Album>,
    isGrid: Boolean,
    onToggleGrid: () -> Unit,
    onAlbumClick: (Album) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${albums.size} albums",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onToggleGrid, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (isGrid) Icons.Filled.ViewList else Icons.Filled.GridView,
                    contentDescription = "Toggle grid or list"
                )
            }
        }
        if (albums.isEmpty()) {
            EmptyMessageBox("No albums found on device")
        } else if (isGrid) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(albums, key = { "${it.id}_${it.name}" }) { album ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAlbumClick(album) },
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column {
                            ArtworkImage(
                                artworkUri = album.artworkUri,
                                contentDescription = album.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            )
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = album.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${album.artist} • ${album.songCount} songs",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        } else {
            LazyColumn(contentPadding = PaddingValues(bottom = 16.dp)) {
                items(albums, key = { "${it.id}_${it.name}" }) { album ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onAlbumClick(album) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtworkImage(
                            artworkUri = album.artworkUri,
                            contentDescription = album.name,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(album.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${album.artist} • ${album.songCount} songs",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArtistsTabContent(
    artists: List<Artist>,
    onArtistClick: (Artist) -> Unit
) {
    if (artists.isEmpty()) {
        EmptyMessageBox("No artists found on device")
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(artists, key = { it.name }) { artist ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onArtistClick(artist) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (artist.artworkUri != null) {
                    ArtworkImage(
                        artworkUri = artist.artworkUri,
                        contentDescription = artist.name,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(ElectricViolet.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = CoralPink)
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(artist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${artist.songCount} songs • ${artist.albumCount} albums",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun PlaylistsTabContent(
    playlists: List<PlaylistWithItems>,
    favoritesCount: Int,
    recentCount: Int,
    onOpenFavorites: () -> Unit,
    onOpenRecent: () -> Unit,
    onOpenPlaylist: (PlaylistWithItems) -> Unit,
    onRenamePlaylist: (PlaylistWithItems) -> Unit,
    onDeletePlaylist: (PlaylistWithItems) -> Unit,
    onPlayPlaylist: (PlaylistWithItems) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SmartPlaylistCard(
                    title = "Favorites",
                    count = favoritesCount,
                    icon = Icons.Filled.Favorite,
                    gradient = listOf(Color(0xFF56133B), Color(0xFF2B0E2A)),
                    onClick = onOpenFavorites,
                    modifier = Modifier.weight(1f)
                )
                SmartPlaylistCard(
                    title = "Recently Played",
                    count = recentCount,
                    icon = Icons.Filled.History,
                    gradient = listOf(Color(0xFF1A2552), Color(0xFF10132C)),
                    onClick = onOpenRecent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (playlists.isEmpty()) {
            item {
                Text(
                    text = "Tap + to create a custom playlist.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp)
                )
            }
        } else {
            items(playlists, key = { it.playlist.id }) { pl ->
                var menuOpen by remember { mutableStateOf(false) }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenPlaylist(pl) }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Brush.linearGradient(listOf(CoralPink, ElectricViolet))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.LibraryMusic, null, tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pl.playlist.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${pl.songIds.size} songs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onPlayPlaylist(pl) }) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Play playlist", tint = CoralPink)
                        }
                        Box {
                            IconButton(onClick = { menuOpen = true }) {
                                Icon(Icons.Filled.MoreVert, contentDescription = "Playlist options")
                            }
                            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                DropdownMenuItem(
                                    text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Filled.Edit, null) },
                                    onClick = { menuOpen = false; onRenamePlaylist(pl) }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Filled.DeleteOutline, null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = { menuOpen = false; onDeletePlaylist(pl) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartPlaylistCard(
    title: String,
    count: Int,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    gradient: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .background(Brush.linearGradient(gradient))
                .padding(16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = CoralPink, modifier = Modifier.size(26.dp))
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text("$count tracks", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
        }
    }
}

@Composable
private fun FoldersTabContent(
    folders: List<FolderGroup>,
    onFolderClick: (FolderGroup) -> Unit,
    onPlayFolder: (FolderGroup) -> Unit
) {
    if (folders.isEmpty()) {
        EmptyMessageBox("No music folders found")
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(folders, key = { it.path }) { folder ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onFolderClick(folder) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(CoralOrange.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Folder, contentDescription = null, tint = CoralOrange)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(folder.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${folder.songCount} files • ${folder.path}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = { onPlayFolder(folder) }) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = "Play folder", tint = CoralPink)
                }
            }
        }
    }
}

@Composable
private fun GenresTabContent(
    genres: List<GenreGroup>,
    onGenreClick: (GenreGroup) -> Unit
) {
    if (genres.isEmpty()) {
        EmptyMessageBox("No genre metadata available")
        return
    }
    LazyColumn(contentPadding = PaddingValues(vertical = 8.dp)) {
        items(genres, key = { it.name }) { genre ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onGenreClick(genre) }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ElectricViolet.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Album, contentDescription = null, tint = ElectricViolet)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(genre.name, style = MaterialTheme.typography.titleMedium)
                    Text("${genre.songCount} songs", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(onRescan: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.MusicNote,
            contentDescription = null,
            tint = CoralPink.copy(alpha = 0.7f),
            modifier = Modifier.size(64.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text("No audio tracks detected yet", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            "Add MP3, FLAC, M4A, WAV, or OGG files to your device Music folder, then rescan.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(onClick = onRescan) {
            Icon(Icons.Filled.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Rescan Library")
        }
    }
}

@Composable
private fun EmptyMessageBox(msg: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(msg, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
