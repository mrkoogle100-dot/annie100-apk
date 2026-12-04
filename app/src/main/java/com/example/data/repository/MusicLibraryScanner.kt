package com.example.data.repository

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.core.net.toUri
import com.example.model.Album
import com.example.model.Artist
import com.example.model.FolderGroup
import com.example.model.GenreGroup
import com.example.model.Song
import com.example.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class MusicLibraryScanner(private val context: Context) {

    private val albumArtBaseUri: Uri = "content://media/external/audio/albumart".toUri()

    suspend fun scanDeviceAudio(prefs: UserPreferences): List<Song> = withContext(Dispatchers.IO) {
        val songs = mutableListOf<Song>()
        val genreMap = loadGenreMap()

        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = buildList {
            add(MediaStore.Audio.Media._ID)
            add(MediaStore.Audio.Media.TITLE)
            add(MediaStore.Audio.Media.ARTIST)
            add(MediaStore.Audio.Media.ALBUM)
            add(MediaStore.Audio.Media.ALBUM_ID)
            add(MediaStore.Audio.Media.DURATION)
            add(MediaStore.Audio.Media.DATA)
            add(MediaStore.Audio.Media.DISPLAY_NAME)
            add(MediaStore.Audio.Media.SIZE)
            add(MediaStore.Audio.Media.DATE_ADDED)
            add(MediaStore.Audio.Media.TRACK)
            add(MediaStore.Audio.Media.MIME_TYPE)
            add(MediaStore.Audio.Media.IS_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                add(MediaStore.Audio.Media.GENRE)
                add(MediaStore.Audio.Media.BITRATE)
            }
        }.toTypedArray()

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.MIME_TYPE} LIKE 'audio/%'"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC"

        runCatching {
            context.contentResolver.query(
                collection,
                projection,
                selection,
                null,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
                val displayNameCol = cursor.getColumnIndex(MediaStore.Audio.Media.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
                val dateAddedCol = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
                val trackCol = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
                val mimeCol = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
                val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.GENRE)
                } else -1
                val bitrateCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    cursor.getColumnIndex(MediaStore.Audio.Media.BITRATE)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val duration = cursor.getLong(durationCol).coerceAtLeast(0L)
                    if (prefs.hideShortAudio && duration in 1..29_999L) continue

                    val filePath = if (dataCol >= 0) cursor.getString(dataCol).orEmpty() else ""
                    val fileName = if (displayNameCol >= 0) {
                        cursor.getString(displayNameCol) ?: filePath.substringAfterLast('/')
                    } else {
                        filePath.substringAfterLast('/')
                    }

                    val folderPath = filePath.substringBeforeLast('/', "")
                    val folderName = folderPath.substringAfterLast('/', "Music").ifBlank { "Music" }

                    if (prefs.excludedFolders.any { folderPath.startsWith(it, ignoreCase = true) }) {
                        continue
                    }
                    if (prefs.includedFolders.isNotEmpty() &&
                        prefs.includedFolders.none { folderPath.startsWith(it, ignoreCase = true) }
                    ) {
                        continue
                    }

                    val sizeBytes = if (sizeCol >= 0) cursor.getLong(sizeCol).coerceAtLeast(0L) else 0L
                    if (sizeBytes == 0L && filePath.isNotBlank() && !File(filePath).exists()) continue

                    val titleRaw = cursor.getString(titleCol).orEmpty().trim()
                    val title = titleRaw.ifBlank { fileName.substringBeforeLast('.') }.ifBlank { "Untitled Track" }
                    val artistRaw = cursor.getString(artistCol).orEmpty().trim()
                    val artist = if (artistRaw.isBlank() || artistRaw == "<unknown>") "Unknown Artist" else artistRaw
                    val albumRaw = cursor.getString(albumCol).orEmpty().trim()
                    val album = if (albumRaw.isBlank() || albumRaw == "<unknown>") "Unknown Album" else albumRaw
                    val albumId = cursor.getLong(albumIdCol)

                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    val artworkUri = if (albumId > 0L) ContentUris.withAppendedId(albumArtBaseUri, albumId) else null

                    val dateAdded = if (dateAddedCol >= 0) cursor.getLong(dateAddedCol) else 0L
                    val trackNum = if (trackCol >= 0) cursor.getInt(trackCol) % 1000 else 0
                    val mimeType = if (mimeCol >= 0) cursor.getString(mimeCol).orEmpty() else "audio/*"
                    val genreFromMedia = if (genreCol >= 0) cursor.getString(genreCol).orEmpty().trim() else ""
                    val genre = genreFromMedia.ifBlank { genreMap[id] ?: "Unknown Genre" }
                    val bitrateRaw = if (bitrateCol >= 0) cursor.getInt(bitrateCol) else 0
                    val bitrateKbps = when {
                        bitrateRaw > 1000 -> bitrateRaw / 1000
                        bitrateRaw > 0 -> bitrateRaw
                        duration > 0 && sizeBytes > 0 -> ((sizeBytes * 8L) / duration).toInt()
                        else -> 0
                    }

                    songs.add(
                        Song(
                            id = id,
                            title = title,
                            artist = artist,
                            album = album,
                            albumId = albumId,
                            durationMs = duration,
                            contentUri = contentUri,
                            artworkUri = artworkUri,
                            filePath = filePath,
                            fileName = fileName,
                            folderName = folderName,
                            folderPath = folderPath,
                            sizeBytes = sizeBytes,
                            dateAddedSec = dateAdded,
                            trackNumber = trackNum,
                            genre = genre,
                            mimeType = mimeType,
                            bitrateKbps = bitrateKbps
                        )
                    )
                }
            }
        }

        songs
    }

    suspend fun enrichTechnicalDetails(song: Song): Song = withContext(Dispatchers.IO) {
        if (song.bitrateKbps > 0 && song.sampleRateHz > 0) return@withContext song
        val retriever = MediaMetadataRetriever()
        var bitrate = song.bitrateKbps
        var sampleRate = song.sampleRateHz
        var genre = song.genre
        runCatching {
            retriever.setDataSource(context, song.contentUri)
            if (bitrate <= 0) {
                bitrate = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_BITRATE)?.toIntOrNull() ?: 0) / 1000
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                sampleRate = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_SAMPLERATE)?.toIntOrNull() ?: 0
            }
            if (genre == "Unknown Genre") {
                val g = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)?.trim()
                if (!g.isNullOrBlank()) genre = g
            }
        }
        runCatching { retriever.release() }
        song.copy(bitrateKbps = bitrate, sampleRateHz = sampleRate, genre = genre)
    }

    private fun loadGenreMap(): Map<Long, String> {
        val map = mutableMapOf<Long, String>()
        runCatching {
            val genresUri = MediaStore.Audio.Genres.EXTERNAL_CONTENT_URI
            context.contentResolver.query(
                genresUri,
                arrayOf(MediaStore.Audio.Genres._ID, MediaStore.Audio.Genres.NAME),
                null,
                null,
                null
            )?.use { gCursor ->
                val gidCol = gCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres._ID)
                val gNameCol = gCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.NAME)
                while (gCursor.moveToNext()) {
                    val genreId = gCursor.getLong(gidCol)
                    val genreName = gCursor.getString(gNameCol)?.trim().orEmpty()
                    if (genreName.isBlank()) continue
                    val membersUri = MediaStore.Audio.Genres.Members.getContentUri("external", genreId)
                    context.contentResolver.query(
                        membersUri,
                        arrayOf(MediaStore.Audio.Genres.Members.AUDIO_ID),
                        null,
                        null,
                        null
                    )?.use { mCursor ->
                        val audioIdCol = mCursor.getColumnIndexOrThrow(MediaStore.Audio.Genres.Members.AUDIO_ID)
                        while (mCursor.moveToNext()) {
                            map[mCursor.getLong(audioIdCol)] = genreName
                        }
                    }
                }
            }
        }
        return map
    }

    fun buildAlbums(songs: List<Song>): List<Album> =
        songs.groupBy { it.albumId to it.album }
            .map { (key, group) ->
                val first = group.first()
                Album(
                    id = key.first,
                    name = key.second,
                    artist = first.artist,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri },
                    songCount = group.size,
                    totalDurationMs = group.sumOf { it.durationMs }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun buildArtists(songs: List<Song>): List<Artist> =
        songs.groupBy { it.artist }
            .map { (artistName, group) ->
                Artist(
                    name = artistName,
                    songCount = group.size,
                    albumCount = group.map { it.album }.distinct().size,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun buildFolders(songs: List<Song>): List<FolderGroup> =
        songs.groupBy { it.folderPath.ifBlank { it.folderName } }
            .map { (path, group) ->
                val first = group.first()
                FolderGroup(
                    name = first.folderName,
                    path = path,
                    songCount = group.size,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedBy { it.name.lowercase() }

    fun buildGenres(songs: List<Song>): List<GenreGroup> =
        songs.groupBy { it.genre }
            .map { (genre, group) ->
                GenreGroup(
                    name = genre,
                    songCount = group.size,
                    artworkUri = group.firstNotNullOfOrNull { it.artworkUri }
                )
            }
            .sortedBy { it.name.lowercase() }
}
