package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HdMusicApplication
import com.example.data.lyrics.ResolvedLyrics
import com.example.data.repository.PlaylistWithItems
import com.example.model.Album
import com.example.model.AppThemeMode
import com.example.model.Artist
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.LibraryTab
import com.example.model.PlayerThemeId
import com.example.model.SearchFilter
import com.example.model.Song
import com.example.model.SortOrder
import com.example.model.UserPreferences
import com.example.model.VisualizerStyle
import com.example.ui.util.extractArtworkGradientColors
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MusicViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HdMusicApplication
    private val prefsManager = app.preferencesManager
    private val repo = app.musicRepository
    private val scanner = app.libraryScanner
    private val lyricsRepo = app.lyricsRepository
    val playerController = app.playerController
    val audioEffectManager = app.audioEffectManager

    val preferences: StateFlow<UserPreferences> = prefsManager.userPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _allSongs = MutableStateFlow<List<Song>>(emptyList())
    val allSongs: StateFlow<List<Song>> = _allSongs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _selectedTab = MutableStateFlow(LibraryTab.SONGS)
    val selectedTab: StateFlow<LibraryTab> = _selectedTab.asStateFlow()

    private val _selectedSongIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedSongIds: StateFlow<Set<Long>> = _selectedSongIds.asStateFlow()

    private val _isMultiSelectMode = MutableStateFlow(false)
    val isMultiSelectMode: StateFlow<Boolean> = _isMultiSelectMode.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilter.ALL)
    val searchFilter: StateFlow<SearchFilter> = _searchFilter.asStateFlow()

    private val _dynamicColors = MutableStateFlow<List<Color>?>(null)
    val dynamicColors: StateFlow<List<Color>?> = _dynamicColors.asStateFlow()

    private val _lyricsStatusMessage = MutableStateFlow<String?>(null)
    val lyricsStatusMessage: StateFlow<String?> = _lyricsStatusMessage.asStateFlow()

    private val _isLoadingLyrics = MutableStateFlow(false)
    val isLoadingLyrics: StateFlow<Boolean> = _isLoadingLyrics.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    val favoriteSongIds: StateFlow<Set<Long>> = repo.favoriteSongIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val playlists: StateFlow<List<PlaylistWithItems>> = repo.playlists
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val playHistory = repo.playHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sortedSongs: StateFlow<List<Song>> = combine(_allSongs, preferences) { songs, prefs ->
        when (prefs.sortOrder) {
            SortOrder.TITLE_ASC -> songs.sortedBy { it.title.lowercase() }
            SortOrder.DATE_ADDED_DESC -> songs.sortedByDescending { it.dateAddedSec }
            SortOrder.DURATION_DESC -> songs.sortedByDescending { it.durationMs }
            SortOrder.ARTIST_ASC -> songs.sortedBy { it.artist.lowercase() }
            SortOrder.SIZE_DESC -> songs.sortedByDescending { it.sizeBytes }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val albums: StateFlow<List<Album>> = _allSongs
        .map { scanner.buildAlbums(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val artists: StateFlow<List<Artist>> = _allSongs
        .map { scanner.buildArtists(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val folders: StateFlow<List<FolderGroup>> = _allSongs
        .map { scanner.buildFolders(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val genres: StateFlow<List<GenreGroup>> = _allSongs
        .map { scanner.buildGenres(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recentSongs: StateFlow<List<Song>> = combine(_allSongs, playHistory) { songs, history ->
        val byId = songs.associateBy { it.id }
        history.mapNotNull { byId[it.songId] }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favoriteSongs: StateFlow<List<Song>> = combine(_allSongs, favoriteSongIds) { songs, favIds ->
        songs.filter { it.id in favIds }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val currentLyrics: StateFlow<ResolvedLyrics?> = playerController.currentSong
        .flatMapLatest { song ->
            if (song == null) flowOf(null) else lyricsRepo.observeLyricsForSong(song.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val filteredSearchSongs: StateFlow<List<Song>> = combine(
        _allSongs,
        _searchQuery,
        _searchFilter,
        favoriteSongIds,
        playHistory
    ) { songs, query, filter, favs, history ->
        val historyMap = history.associateBy { it.songId }
        val base = when (filter) {
            SearchFilter.ALL -> songs
            SearchFilter.FAVORITES -> songs.filter { it.id in favs }
            SearchFilter.RECENTLY_ADDED -> songs.sortedByDescending { it.dateAddedSec }
            SearchFilter.RECENTLY_PLAYED -> songs.filter { historyMap.containsKey(it.id) }
                .sortedByDescending { historyMap[it.id]?.lastPlayedAt ?: 0L }
            SearchFilter.MOST_PLAYED -> songs.filter { (historyMap[it.id]?.playCount ?: 0) > 0 }
                .sortedByDescending { historyMap[it.id]?.playCount ?: 0 }
            SearchFilter.DURATION_LONG -> songs.filter { it.durationMs >= 180_000L }
            SearchFilter.MP3 -> songs.filter { it.fileName.endsWith(".mp3", true) || it.mimeType.contains("mpeg", true) }
            SearchFilter.FLAC -> songs.filter { it.fileName.endsWith(".flac", true) || it.mimeType.contains("flac", true) }
            SearchFilter.M4A_AAC -> songs.filter {
                it.fileName.endsWith(".m4a", true) || it.fileName.endsWith(".aac", true) || it.mimeType.contains("mp4", true)
            }
            SearchFilter.WAV_OGG -> songs.filter {
                it.fileName.endsWith(".wav", true) || it.fileName.endsWith(".ogg", true) || it.fileName.endsWith(".opus", true)
            }
        }
        if (query.isBlank()) base
        else {
            val q = query.trim().lowercase()
            base.filter {
                it.title.lowercase().contains(q) ||
                    it.artist.lowercase().contains(q) ||
                    it.album.lowercase().contains(q) ||
                    it.folderName.lowercase().contains(q)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        playerController.connect()
        viewModelScope.launch {
            repo.cachedSongs.collect { cached ->
                if (_allSongs.value.isEmpty() && cached.isNotEmpty()) {
                    _allSongs.value = cached
                    playerController.updateLibraryLookup(cached)
                }
            }
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                _selectedTab.value = prefs.defaultStartupTab
                return@collect
            }
        }
        viewModelScope.launch {
            playerController.currentSong.collect { song ->
                _lyricsStatusMessage.value = null
                if (song != null) {
                    _dynamicColors.value = extractArtworkGradientColors(app, song.artworkUri)
                    lyricsRepo.loadLocalOrEmbeddedLyrics(song)
                } else {
                    _dynamicColors.value = null
                }
            }
        }
    }

    fun scanLibrary() {
        if (_isScanning.value) return
        viewModelScope.launch {
            _isScanning.value = true
            runCatching {
                val scanned = repo.scanAndCacheLibrary(preferences.value)
                _allSongs.value = scanned
                playerController.updateLibraryLookup(scanned)
            }
            _isScanning.value = false
        }
    }

    fun selectTab(tab: LibraryTab) {
        _selectedTab.value = tab
    }

    fun toggleMultiSelect(enabled: Boolean? = null) {
        val next = enabled ?: !_isMultiSelectMode.value
        _isMultiSelectMode.value = next
        if (!next) _selectedSongIds.value = emptySet()
    }

    fun toggleSongSelection(songId: Long) {
        val current = _selectedSongIds.value.toMutableSet()
        if (songId in current) current.remove(songId) else current.add(songId)
        _selectedSongIds.value = current
    }

    fun selectAllSongs(songs: List<Song>) {
        _selectedSongIds.value = songs.map { it.id }.toSet()
    }

    fun clearSelection() {
        _selectedSongIds.value = emptySet()
    }

    fun playSelectedSongs() {
        val selected = _allSongs.value.filter { it.id in _selectedSongIds.value }
        if (selected.isNotEmpty()) {
            playerController.playSongs(selected, 0)
            toggleMultiSelect(false)
        }
    }

    fun toggleFavorite(songId: Long) {
        viewModelScope.launch {
            repo.toggleFavorite(songId)
        }
    }

    fun createPlaylist(name: String, songIds: List<Long> = emptyList()) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.createPlaylist(name, songIds)
            showMessage("Playlist \"$name\" created")
        }
    }

    fun renamePlaylist(playlistId: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repo.renamePlaylist(playlistId, newName)
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            repo.deletePlaylist(playlistId)
        }
    }

    fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        if (songIds.isEmpty()) return
        viewModelScope.launch {
            repo.addSongsToPlaylist(playlistId, songIds)
            showMessage("Added ${songIds.size} track(s) to playlist")
        }
    }

    fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        viewModelScope.launch {
            repo.removeSongFromPlaylist(playlistId, songId)
        }
    }

    fun movePlaylistSong(playlistId: Long, orderedIds: List<Long>, from: Int, to: Int) {
        if (from !in orderedIds.indices || to !in orderedIds.indices) return
        val mutable = orderedIds.toMutableList()
        val moved = mutable.removeAt(from)
        mutable.add(to, moved)
        viewModelScope.launch {
            repo.reorderPlaylistSongs(playlistId, mutable)
        }
    }

    fun clearPlayHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            showMessage("Playback history cleared")
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateSearchFilter(filter: SearchFilter) {
        _searchFilter.value = filter
    }

    fun importLyricsFromUri(uri: Uri) {
        val song = playerController.currentSong.value ?: return
        viewModelScope.launch {
            _isLoadingLyrics.value = true
            val result = lyricsRepo.importFromUri(song.id, uri)
            _isLoadingLyrics.value = false
            _lyricsStatusMessage.value = result.fold(
                onSuccess = { "Imported ${it.lines.size} lyric lines" },
                onFailure = { it.message ?: "Failed to import lyrics" }
            )
        }
    }

    fun saveManualLyrics(rawText: String) {
        val song = playerController.currentSong.value ?: return
        viewModelScope.launch {
            lyricsRepo.saveImportedLyrics(song.id, rawText, "Manual")
            _lyricsStatusMessage.value = "Lyrics saved"
        }
    }

    fun searchOnlineLyrics() {
        val song = playerController.currentSong.value ?: return
        viewModelScope.launch {
            _isLoadingLyrics.value = true
            _lyricsStatusMessage.value = null
            val result = lyricsRepo.lookupOnlineLyrics(song)
            _isLoadingLyrics.value = false
            _lyricsStatusMessage.value = result.fold(
                onSuccess = { "Loaded ${it.lines.size} lines from LRCLIB" },
                onFailure = { it.message ?: "Could not find lyrics online" }
            )
        }
    }

    fun clearSongLyrics() {
        val song = playerController.currentSong.value ?: return
        viewModelScope.launch {
            lyricsRepo.clearLyrics(song.id)
        }
    }

    fun removeDeletedSongsFromLibrary(deletedIds: Set<Long>) {
        _allSongs.value = _allSongs.value.filterNot { it.id in deletedIds }
        playerController.updateLibraryLookup(_allSongs.value)
        scanLibrary()
    }

    fun deleteSongLegacy(song: Song) {
        viewModelScope.launch {
            val ok = repo.deleteSongPreApi30(song)
            if (ok) {
                removeDeletedSongsFromLibrary(setOf(song.id))
                showMessage("Deleted \"${song.title}\"")
            } else {
                showMessage("Unable to delete file")
            }
        }
    }

    suspend fun enrichSong(song: Song): Song = repo.enrichSongDetails(song)

    // Preferences mutations
    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { prefsManager.updatePreferences { it.copy(sortOrder = order) } }
    }

    fun toggleAlbumsGridMode() {
        viewModelScope.launch { prefsManager.updatePreferences { it.copy(albumsGridMode = !it.albumsGridMode) } }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { prefsManager.updatePreferences { it.copy(appThemeMode = mode) } }
    }

    fun setPlayerTheme(themeId: PlayerThemeId) {
        viewModelScope.launch { prefsManager.updatePreferences { it.copy(playerThemeId = themeId) } }
    }

    fun setCustomWallpaper(uri: Uri) {
        runCatching {
            app.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        viewModelScope.launch {
            prefsManager.updatePreferences {
                it.copy(
                    playerThemeId = PlayerThemeId.CUSTOM_WALLPAPER,
                    customWallpaperUri = uri.toString()
                )
            }
        }
    }

    fun restoreDefaultTheme() {
        viewModelScope.launch {
            prefsManager.updatePreferences {
                it.copy(
                    playerThemeId = PlayerThemeId.DYNAMIC_ARTWORK,
                    customWallpaperUri = null
                )
            }
        }
    }

    fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        viewModelScope.launch {
            prefsManager.updatePreferences(transform)
            val updated = preferences.value
            if (updated.hideShortAudio) {
                scanLibrary()
            }
        }
    }

    fun setVisualizerStyle(style: VisualizerStyle) {
        viewModelScope.launch {
            prefsManager.updatePreferences { it.copy(visualizerStyle = style, visualizerEnabled = true) }
        }
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }
}
