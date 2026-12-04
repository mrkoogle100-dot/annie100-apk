package com.example.data.lyrics

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.example.data.local.LyricsDao
import com.example.data.local.SongLyricsEntity
import com.example.model.LyricLine
import com.example.model.Song
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.io.File
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class LrclibResponse(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null
)

interface LrclibApi {
    @GET("api/get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("album_name") albumName: String? = null,
        @Query("duration") durationSec: Int? = null
    ): LrclibResponse
}

data class ResolvedLyrics(
    val lines: List<LyricLine>,
    val isSynced: Boolean,
    val source: String,
    val rawText: String
)

class LyricsRepository(
    private val context: Context,
    private val lyricsDao: LyricsDao
) {
    private val lrclibApi: LrclibApi by lazy {
        val moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        val client = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://lrclib.net/")
            .client(client)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LrclibApi::class.java)
    }

    fun observeLyricsForSong(songId: Long): Flow<ResolvedLyrics?> {
        return lyricsDao.observeLyrics(songId).map { entity ->
            entity?.let {
                val (lines, synced) = LrcParser.parse(it.rawLyrics)
                ResolvedLyrics(
                    lines = lines,
                    isSynced = it.isSynced || synced,
                    source = it.source,
                    rawText = it.rawLyrics
                )
            }
        }
    }

    suspend fun loadLocalOrEmbeddedLyrics(song: Song): ResolvedLyrics? = withContext(Dispatchers.IO) {
        // 1. Check Room cache / imported lyrics first
        lyricsDao.getLyrics(song.id)?.let { entity ->
            val (lines, synced) = LrcParser.parse(entity.rawLyrics)
            if (lines.isNotEmpty()) {
                return@withContext ResolvedLyrics(lines, entity.isSynced || synced, entity.source, entity.rawLyrics)
            }
        }

        // 2. Check sibling .lrc file on storage if readable
        if (song.filePath.isNotBlank()) {
            val lrcPath = song.filePath.substringBeforeLast('.') + ".lrc"
            val lrcFile = File(lrcPath)
            if (lrcFile.exists() && lrcFile.canRead()) {
                val raw = runCatching { lrcFile.readText() }.getOrNull()
                if (!raw.isNullOrBlank()) {
                    val (lines, synced) = LrcParser.parse(raw)
                    if (lines.isNotEmpty()) {
                        lyricsDao.saveLyrics(
                            SongLyricsEntity(
                                songId = song.id,
                                rawLyrics = raw,
                                isSynced = synced,
                                source = "Local LRC"
                            )
                        )
                        return@withContext ResolvedLyrics(lines, synced, "Local LRC", raw)
                    }
                }
            }
        }

        // 3. Attempt reading embedded ID3 USLT/LYRICS frame for MP3/M4A if accessible
        val embedded = extractEmbeddedLyrics(song)
        if (!embedded.isNullOrBlank()) {
            val (lines, synced) = LrcParser.parse(embedded)
            if (lines.isNotEmpty()) {
                lyricsDao.saveLyrics(
                    SongLyricsEntity(
                        songId = song.id,
                        rawLyrics = embedded,
                        isSynced = synced,
                        source = "Embedded"
                    )
                )
                return@withContext ResolvedLyrics(lines, synced, "Embedded", embedded)
            }
        }

        null
    }

    suspend fun saveImportedLyrics(songId: Long, rawText: String, source: String = "Imported"): ResolvedLyrics {
        val (lines, synced) = LrcParser.parse(rawText)
        lyricsDao.saveLyrics(
            SongLyricsEntity(
                songId = songId,
                rawLyrics = rawText,
                isSynced = synced,
                source = source
            )
        )
        return ResolvedLyrics(lines, synced, source, rawText)
    }

    suspend fun importFromUri(songId: Long, uri: Uri): Result<ResolvedLyrics> = withContext(Dispatchers.IO) {
        runCatching {
            val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: error("Unable to read selected file")
            saveImportedLyrics(songId, content, "Imported LRC")
        }
    }

    suspend fun lookupOnlineLyrics(song: Song): Result<ResolvedLyrics> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanArtist = if (song.artist.contains("Unknown", ignoreCase = true)) "" else song.artist
            val durationSec = (song.durationMs / 1000L).toInt().takeIf { it > 0 }
            val resp = lrclibApi.getLyrics(
                trackName = song.title,
                artistName = cleanArtist,
                albumName = song.album.takeUnless { it.contains("Unknown", ignoreCase = true) },
                durationSec = durationSec
            )
            val raw = resp.syncedLyrics?.takeIf { it.isNotBlank() }
                ?: resp.plainLyrics?.takeIf { it.isNotBlank() }
                ?: error("No lyrics found on LRCLIB for this track")
            saveImportedLyrics(song.id, raw, "Online (LRCLIB)")
        }
    }

    suspend fun clearLyrics(songId: Long) {
        lyricsDao.deleteLyrics(songId)
    }

    private fun extractEmbeddedLyrics(song: Song): String? {
        // Basic ID3v2 USLT frame extraction for MP3 files when readable
        return runCatching {
            context.contentResolver.openInputStream(song.contentUri)?.use { stream ->
                val header = ByteArray(10)
                if (stream.read(header) != 10) return null
                if (header[0] != 'I'.code.toByte() || header[1] != 'D'.code.toByte() || header[2] != '3'.code.toByte()) {
                    return null
                }
                val tagSize = ((header[6].toInt() and 0x7F) shl 21) or
                    ((header[7].toInt() and 0x7F) shl 14) or
                    ((header[8].toInt() and 0x7F) shl 7) or
                    (header[9].toInt() and 0x7F)
                val maxRead = tagSize.coerceAtMost(512 * 1024)
                val tagBytes = ByteArray(maxRead)
                var totalRead = 0
                while (totalRead < maxRead) {
                    val r = stream.read(tagBytes, totalRead, maxRead - totalRead)
                    if (r <= 0) break
                    totalRead += r
                }
                parseUsltFrame(tagBytes, totalRead)
            }
        }.getOrNull()
    }

    private fun parseUsltFrame(bytes: ByteArray, length: Int): String? {
        var idx = 0
        while (idx + 10 < length) {
            val frameId = String(bytes, idx, 4, Charsets.ISO_8859_1)
            if (frameId.all { it == '\u0000' }) break
            val size = ((bytes[idx + 4].toInt() and 0xFF) shl 24) or
                ((bytes[idx + 5].toInt() and 0xFF) shl 16) or
                ((bytes[idx + 6].toInt() and 0xFF) shl 8) or
                (bytes[idx + 7].toInt() and 0xFF)
            if (size <= 0 || idx + 10 + size > length) break
            if (frameId == "USLT" && size > 4) {
                val payloadStart = idx + 10
                val encoding = bytes[payloadStart].toInt() and 0xFF
                val charset = when (encoding) {
                    1 -> Charsets.UTF_16
                    2 -> Charsets.UTF_16BE
                    3 -> Charsets.UTF_8
                    else -> Charsets.ISO_8859_1
                }
                // Skip 1 byte encoding + 3 bytes language + descriptor until null terminator
                var textStart = payloadStart + 4
                if (encoding == 1 || encoding == 2) {
                    while (textStart + 1 < payloadStart + size) {
                        if (bytes[textStart] == 0.toByte() && bytes[textStart + 1] == 0.toByte()) {
                            textStart += 2
                            break
                        }
                        textStart += 2
                    }
                } else {
                    while (textStart < payloadStart + size) {
                        if (bytes[textStart] == 0.toByte()) {
                            textStart += 1
                            break
                        }
                        textStart++
                    }
                }
                val textLen = (payloadStart + size) - textStart
                if (textLen > 0) {
                    return String(bytes, textStart, textLen, charset).trim().takeIf { it.isNotEmpty() }
                }
            }
            idx += 10 + size
        }
        return null
    }
}
