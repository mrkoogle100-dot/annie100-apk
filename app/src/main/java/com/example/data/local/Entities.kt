package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId"), Index("songId")]
)
data class PlaylistSongCrossRef(
    val playlistId: Long,
    val songId: Long,
    val position: Int
)

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val songId: Long,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey val songId: Long,
    val lastPlayedAt: Long = System.currentTimeMillis(),
    val playCount: Int = 1
)

@Entity(tableName = "song_lyrics")
data class SongLyricsEntity(
    @PrimaryKey val songId: Long,
    val rawLyrics: String,
    val isSynced: Boolean,
    val source: String, // "Imported", "Local LRC", "Embedded", "LRCLIB"
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_eq_presets")
data class CustomEqPresetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bandLevelsCsv: String, // e.g. "3.0,0.0,0.0,6.0,-1.0"
    val bassStrength: Int,
    val virtualizerStrength: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "duplicate_scan_history")
data class DuplicateScanHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val scannedAt: Long = System.currentTimeMillis(),
    val totalFilesScanned: Int,
    val duplicateGroupsFound: Int,
    val duplicateFilesCount: Int,
    val recoverableBytes: Long,
    val deletedBytes: Long = 0L,
    val detailsSummary: String
)

@Entity(tableName = "cached_songs")
data class CachedSongEntity(
    @PrimaryKey val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: String,
    val artworkUri: String?,
    val filePath: String,
    val fileName: String,
    val folderName: String,
    val folderPath: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val trackNumber: Int,
    val genre: String,
    val mimeType: String,
    val bitrateKbps: Int,
    val sampleRateHz: Int
)
