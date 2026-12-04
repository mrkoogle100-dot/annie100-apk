package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PlaylistDao {
    @Query("SELECT * FROM playlists ORDER BY updatedAt DESC")
    fun getAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY position ASC")
    fun getAllPlaylistSongRefs(): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    fun getSongsForPlaylist(playlistId: Long): Flow<List<PlaylistSongCrossRef>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun getMaxPosition(playlistId: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long

    @Update
    suspend fun updatePlaylist(playlist: PlaylistEntity)

    @Query("UPDATE playlists SET name = :name, updatedAt = :updatedAt WHERE id = :id")
    suspend fun renamePlaylist(id: Long, name: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun deletePlaylist(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistSong(ref: PlaylistSongCrossRef)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    suspend fun clearPlaylistSongs(playlistId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllPlaylistSongs(refs: List<PlaylistSongCrossRef>)

    @Transaction
    suspend fun replacePlaylistOrder(playlistId: Long, orderedSongIds: List<Long>) {
        clearPlaylistSongs(playlistId)
        val refs = orderedSongIds.mapIndexed { idx, songId ->
            PlaylistSongCrossRef(playlistId = playlistId, songId = songId, position = idx)
        }
        insertAllPlaylistSongs(refs)
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT songId FROM favorites ORDER BY addedAt DESC")
    fun getFavoriteSongIds(): Flow<List<Long>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE songId = :songId")
    suspend fun removeFavorite(songId: Long)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE songId = :songId)")
    suspend fun isFavorite(songId: Long): Boolean
}

@Dao
interface PlayHistoryDao {
    @Query("SELECT * FROM play_history ORDER BY lastPlayedAt DESC")
    fun getHistory(): Flow<List<PlayHistoryEntity>>

    @Query("SELECT * FROM play_history WHERE songId = :songId LIMIT 1")
    suspend fun getBySongId(songId: Long): PlayHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: PlayHistoryEntity)

    @Query("DELETE FROM play_history")
    suspend fun clearHistory()

    @Transaction
    suspend fun recordPlay(songId: Long) {
        val existing = getBySongId(songId)
        val count = (existing?.playCount ?: 0) + 1
        upsert(PlayHistoryEntity(songId = songId, lastPlayedAt = System.currentTimeMillis(), playCount = count))
    }
}

@Dao
interface LyricsDao {
    @Query("SELECT * FROM song_lyrics WHERE songId = :songId LIMIT 1")
    fun observeLyrics(songId: Long): Flow<SongLyricsEntity?>

    @Query("SELECT * FROM song_lyrics WHERE songId = :songId LIMIT 1")
    suspend fun getLyrics(songId: Long): SongLyricsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveLyrics(entity: SongLyricsEntity)

    @Query("DELETE FROM song_lyrics WHERE songId = :songId")
    suspend fun deleteLyrics(songId: Long)
}

@Dao
interface EqualizerPresetDao {
    @Query("SELECT * FROM custom_eq_presets ORDER BY createdAt DESC")
    fun getAllPresets(): Flow<List<CustomEqPresetEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPreset(preset: CustomEqPresetEntity): Long

    @Query("UPDATE custom_eq_presets SET name = :newName WHERE id = :id")
    suspend fun renamePreset(id: Long, newName: String)

    @Query("DELETE FROM custom_eq_presets WHERE id = :id")
    suspend fun deletePreset(id: Long)
}

@Dao
interface DuplicateHistoryDao {
    @Query("SELECT * FROM duplicate_scan_history ORDER BY scannedAt DESC")
    fun getAllScans(): Flow<List<DuplicateScanHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertScan(entity: DuplicateScanHistoryEntity): Long

    @Query("UPDATE duplicate_scan_history SET deletedBytes = deletedBytes + :freedBytes WHERE id = :id")
    suspend fun addDeletedBytes(id: Long, freedBytes: Long)

    @Query("DELETE FROM duplicate_scan_history")
    suspend fun clearAll()
}

@Dao
interface CachedSongDao {
    @Query("SELECT * FROM cached_songs ORDER BY title COLLATE NOCASE ASC")
    fun observeAllSongs(): Flow<List<CachedSongEntity>>

    @Query("DELETE FROM cached_songs")
    suspend fun clearAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(songs: List<CachedSongEntity>)

    @Transaction
    suspend fun replaceAll(songs: List<CachedSongEntity>) {
        clearAll()
        insertAll(songs)
    }
}
