package com.example.data.repository

import android.content.Context
import android.net.Uri
import androidx.core.net.toUri
import com.example.data.local.AppDatabase
import com.example.data.local.CachedSongEntity
import com.example.data.local.CustomEqPresetEntity
import com.example.data.local.FavoriteEntity
import com.example.data.local.PlayHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistSongCrossRef
import com.example.model.Song
import com.example.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

data class PlaylistWithItems(
    val playlist: PlaylistEntity,
    val songIds: List<Long>
)

class MusicRepository(
    private val context: Context,
    private val db: AppDatabase,
    private val scanner: MusicLibraryScanner
) {
    private val playlistDao = db.playlistDao()
    private val favoriteDao = db.favoriteDao()
    private val historyDao = db.playHistoryDao()
    private val eqPresetDao = db.equalizerPresetDao()
    private val cachedSongDao = db.cachedSongDao()

    val cachedSongs: Flow<List<Song>> = cachedSongDao.observeAllSongs().map { list ->
        list.map { it.toDomain() }
    }

    val favoriteSongIds: Flow<Set<Long>> = favoriteDao.getFavoriteSongIds().map { it.toSet() }

    val playHistory: Flow<List<PlayHistoryEntity>> = historyDao.getHistory()

    val customEqPresets: Flow<List<CustomEqPresetEntity>> = eqPresetDao.getAllPresets()

    val playlists: Flow<List<PlaylistWithItems>> =
        kotlinx.coroutines.flow.combine(
            playlistDao.getAllPlaylists(),
            playlistDao.getAllPlaylistSongRefs()
        ) { allPlaylists, allRefs ->
            val refsByPlaylist = allRefs.groupBy { it.playlistId }
            allPlaylists.map { pl ->
                val songIds = refsByPlaylist[pl.id]
                    ?.sortedBy { it.position }
                    ?.map { it.songId }
                    .orEmpty()
                PlaylistWithItems(playlist = pl, songIds = songIds)
            }
        }

    suspend fun scanAndCacheLibrary(prefs: UserPreferences): List<Song> {
        val scanned = scanner.scanDeviceAudio(prefs)
        cachedSongDao.replaceAll(scanned.map { it.toEntity() })
        return scanned
    }

    suspend fun enrichSongDetails(song: Song): Song = scanner.enrichTechnicalDetails(song)

    suspend fun toggleFavorite(songId: Long) {
        if (favoriteDao.isFavorite(songId)) {
            favoriteDao.removeFavorite(songId)
        } else {
            favoriteDao.addFavorite(FavoriteEntity(songId = songId))
        }
    }

    suspend fun setFavorite(songId: Long, isFav: Boolean) {
        if (isFav) {
            favoriteDao.addFavorite(FavoriteEntity(songId = songId))
        } else {
            favoriteDao.removeFavorite(songId)
        }
    }

    suspend fun recordSongPlayed(songId: Long) {
        historyDao.recordPlay(songId)
    }

    suspend fun clearHistory() {
        historyDao.clearHistory()
    }

    suspend fun createPlaylist(name: String, initialSongIds: List<Long> = emptyList()): Long {
        val id = playlistDao.insertPlaylist(PlaylistEntity(name = name.trim()))
        initialSongIds.forEachIndexed { idx, songId ->
            playlistDao.insertPlaylistSong(PlaylistSongCrossRef(playlistId = id, songId = songId, position = idx))
        }
        return id
    }

    suspend fun renamePlaylist(playlistId: Long, newName: String) {
        playlistDao.renamePlaylist(playlistId, newName.trim())
    }

    suspend fun deletePlaylist(playlistId: Long) {
        playlistDao.deletePlaylist(playlistId)
    }

    suspend fun addSongsToPlaylist(playlistId: Long, songIds: List<Long>) {
        var pos = playlistDao.getMaxPosition(playlistId) + 1
        songIds.forEach { songId ->
            playlistDao.insertPlaylistSong(PlaylistSongCrossRef(playlistId = playlistId, songId = songId, position = pos++))
        }
    }

    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long) {
        playlistDao.removeSongFromPlaylist(playlistId, songId)
    }

    suspend fun reorderPlaylistSongs(playlistId: Long, orderedSongIds: List<Long>) {
        playlistDao.replacePlaylistOrder(playlistId, orderedSongIds)
    }

    suspend fun saveCustomEqPreset(name: String, bandLevels: List<Float>, bass: Int, virtualizer: Int) {
        eqPresetDao.insertPreset(
            CustomEqPresetEntity(
                name = name.trim(),
                bandLevelsCsv = bandLevels.joinToString(","),
                bassStrength = bass,
                virtualizerStrength = virtualizer
            )
        )
    }

    suspend fun renameCustomEqPreset(id: Long, newName: String) {
        eqPresetDao.renamePreset(id, newName.trim())
    }

    suspend fun deleteCustomEqPreset(id: Long) {
        eqPresetDao.deletePreset(id)
    }

    suspend fun deleteSongPreApi30(song: Song): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val rows = context.contentResolver.delete(song.contentUri, null, null)
            rows > 0
        }.getOrDefault(false)
    }

    private fun Song.toEntity() = CachedSongEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        contentUri = contentUri.toString(),
        artworkUri = artworkUri?.toString(),
        filePath = filePath,
        fileName = fileName,
        folderName = folderName,
        folderPath = folderPath,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        trackNumber = trackNumber,
        genre = genre,
        mimeType = mimeType,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz
    )

    private fun CachedSongEntity.toDomain() = Song(
        id = id,
        title = title,
        artist = artist,
        album = album,
        albumId = albumId,
        durationMs = durationMs,
        contentUri = contentUri.toUri(),
        artworkUri = artworkUri?.toUri(),
        filePath = filePath,
        fileName = fileName,
        folderName = folderName,
        folderPath = folderPath,
        sizeBytes = sizeBytes,
        dateAddedSec = dateAddedSec,
        trackNumber = trackNumber,
        genre = genre,
        mimeType = mimeType,
        bitrateKbps = bitrateKbps,
        sampleRateHz = sampleRateHz
    )
}
