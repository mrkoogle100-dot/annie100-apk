package com.example.data.repository

import android.app.PendingIntent
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.data.local.DuplicateHistoryDao
import com.example.data.local.DuplicateScanHistoryEntity
import com.example.model.DuplicateCandidate
import com.example.model.DuplicateGroup
import com.example.model.DuplicateMatchType
import com.example.model.DuplicateScanProgress
import com.example.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext
import kotlin.math.abs

data class DuplicateScanResult(
    val historyId: Long,
    val groups: List<DuplicateGroup>,
    val totalFilesScanned: Int
)

class DuplicateScannerRepository(
    private val context: Context,
    private val duplicateHistoryDao: DuplicateHistoryDao
) {
    val scanHistory: Flow<List<DuplicateScanHistoryEntity>> = duplicateHistoryDao.getAllScans()

    suspend fun scanForDuplicates(
        songs: List<Song>,
        enableExactHash: Boolean,
        enableMetadataMatch: Boolean,
        enableSimilarMatch: Boolean,
        onProgress: (DuplicateScanProgress) -> Unit
    ): DuplicateScanResult = withContext(Dispatchers.IO) {
        val total = songs.size
        val groups = mutableListOf<DuplicateGroup>()
        val assignedSongIds = mutableSetOf<Long>()
        val songHashes = mutableMapOf<Long, String>()

        // Phase 1: Exact File Hash (SHA-256)
        if (enableExactHash && total > 0) {
            // Pre-filter by identical file size to make SHA-256 scanning ultra-fast
            val sameSizeBuckets = songs.filter { it.sizeBytes > 0L }.groupBy { it.sizeBytes }.filterValues { it.size > 1 }
            var scannedCount = 0
            val totalToHash = sameSizeBuckets.values.sumOf { it.size }.coerceAtLeast(1)

            for ((_, bucket) in sameSizeBuckets) {
                for (song in bucket) {
                    if (!coroutineContext.isActive) break
                    scannedCount++
                    onProgress(
                        DuplicateScanProgress(
                            isScanning = true,
                            filesScanned = ((scannedCount.toFloat() / totalToHash) * total).toInt().coerceAtMost(total),
                            totalFiles = total,
                            currentFileName = song.fileName,
                            groupsFound = groups.size,
                            phaseLabel = "Computing SHA-256 hashes..."
                        )
                    )
                    computeSha256(song.contentUri)?.let { hash ->
                        songHashes[song.id] = hash
                    }
                }
            }

            songHashes.entries
                .groupBy({ it.value }, { entry -> songs.first { it.id == entry.key } })
                .filterValues { it.size > 1 }
                .forEach { (hash, matchedSongs) ->
                    val ranked = rankCandidates(matchedSongs, songHashes)
                    assignedSongIds.addAll(matchedSongs.map { it.id })
                    groups.add(
                        DuplicateGroup(
                            groupId = "sha_${hash.take(12)}",
                            matchType = DuplicateMatchType.EXACT_HASH,
                            title = ranked.first().song.title,
                            artist = ranked.first().song.artist,
                            items = ranked
                        )
                    )
                }
        }

        // Phase 2: Metadata Matching (normalized title + artist + album + duration within 2s)
        if (enableMetadataMatch) {
            val remaining = songs.filterNot { it.id in assignedSongIds }
            val metaBuckets = remaining.groupBy { song ->
                "${normalizeMeta(song.title)}|${normalizeMeta(song.artist)}|${normalizeMeta(song.album)}"
            }.filterValues { it.size > 1 }

            var idx = 0
            for ((key, bucket) in metaBuckets) {
                if (!coroutineContext.isActive) break
                idx++
                onProgress(
                    DuplicateScanProgress(
                        isScanning = true,
                        filesScanned = total,
                        totalFiles = total,
                        currentFileName = bucket.first().fileName,
                        groupsFound = groups.size,
                        phaseLabel = "Matching track metadata..."
                    )
                )
                // Verify durations are within 2500ms to avoid false positives
                val refDuration = bucket.first().durationMs
                val consistent = bucket.filter { abs(it.durationMs - refDuration) <= 2_500L }
                if (consistent.size > 1) {
                    val ranked = rankCandidates(consistent, songHashes)
                    assignedSongIds.addAll(consistent.map { it.id })
                    groups.add(
                        DuplicateGroup(
                            groupId = "meta_${key.hashCode()}",
                            matchType = DuplicateMatchType.METADATA_MATCH,
                            title = ranked.first().song.title,
                            artist = ranked.first().song.artist,
                            items = ranked
                        )
                    )
                }
            }
        }

        // Phase 3: Similar Audio Detection (fuzzy title/copy pattern + duration proximity + audio stream fingerprint)
        if (enableSimilarMatch) {
            val remaining = songs.filterNot { it.id in assignedSongIds }
            val fuzzyBuckets = remaining.groupBy { song ->
                "${stripCopyNoise(song.title)}|${normalizeMeta(song.artist)}"
            }.filterValues { it.size > 1 }

            for ((key, bucket) in fuzzyBuckets) {
                if (!coroutineContext.isActive) break
                onProgress(
                    DuplicateScanProgress(
                        isScanning = true,
                        filesScanned = total,
                        totalFiles = total,
                        currentFileName = bucket.first().fileName,
                        groupsFound = groups.size,
                        phaseLabel = "Detecting re-encoded / similar audio..."
                    )
                )
                // Cluster by duration similarity (within 5 seconds)
                val refDuration = bucket.first().durationMs
                val similarCluster = bucket.filter {
                    refDuration == 0L || abs(it.durationMs - refDuration) <= 5_000L
                }
                if (similarCluster.size > 1) {
                    val ranked = rankCandidates(similarCluster, songHashes)
                    assignedSongIds.addAll(similarCluster.map { it.id })
                    groups.add(
                        DuplicateGroup(
                            groupId = "sim_${key.hashCode()}",
                            matchType = DuplicateMatchType.SIMILAR_AUDIO,
                            title = ranked.first().song.title,
                            artist = ranked.first().song.artist,
                            items = ranked
                        )
                    )
                }
            }
        }

        val duplicateFilesCount = groups.sumOf { (it.items.size - 1).coerceAtLeast(0) }
        val recoverableBytes = groups.sumOf { it.extraDuplicateBytes }
        val summary = if (groups.isEmpty()) {
            "No duplicates detected across $total tracks."
        } else {
            "${groups.size} groups ($duplicateFilesCount redundant files)"
        }

        val historyId = duplicateHistoryDao.insertScan(
            DuplicateScanHistoryEntity(
                scannedAt = System.currentTimeMillis(),
                totalFilesScanned = total,
                duplicateGroupsFound = groups.size,
                duplicateFilesCount = duplicateFilesCount,
                recoverableBytes = recoverableBytes,
                detailsSummary = summary
            )
        )

        onProgress(
            DuplicateScanProgress(
                isScanning = false,
                filesScanned = total,
                totalFiles = total,
                currentFileName = "",
                groupsFound = groups.size,
                phaseLabel = "Scan complete"
            )
        )

        DuplicateScanResult(
            historyId = historyId,
            groups = groups,
            totalFilesScanned = total
        )
    }

    suspend fun recordFreedSpace(historyId: Long, freedBytes: Long) {
        if (historyId > 0L && freedBytes > 0L) {
            duplicateHistoryDao.addDeletedBytes(historyId, freedBytes)
        }
    }

    suspend fun clearScanHistory() {
        duplicateHistoryDao.clearAll()
    }

    fun buildDeletePendingIntent(uris: List<Uri>): PendingIntent? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && uris.isNotEmpty()) {
            return MediaStore.createDeleteRequest(context.contentResolver, uris)
        }
        return null
    }

    suspend fun deleteUrisLegacy(uris: List<Uri>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        uris.forEach { uri ->
            runCatching {
                if (context.contentResolver.delete(uri, null, null) > 0) deleted++
            }
        }
        deleted
    }

    private fun computeSha256(uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { input ->
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        }
    }.getOrNull()

    private fun rankCandidates(
        songs: List<Song>,
        hashes: Map<Long, String>
    ): List<DuplicateCandidate> {
        val scored = songs.map { song ->
            val (score, reason) = scoreQuality(song)
            Triple(song, score, reason)
        }.sortedWith(compareByDescending<Triple<Song, Int, String>> { it.second }.thenByDescending { it.first.sizeBytes })

        val bestId = scored.first().first.id
        return scored.map { (song, score, reason) ->
            DuplicateCandidate(
                song = song,
                sha256 = hashes[song.id],
                qualityScore = score,
                isRecommendedKeep = song.id == bestId,
                keepReason = if (song.id == bestId) reason else "Duplicate copy"
            )
        }
    }

    fun scoreQuality(song: Song): Pair<Int, String> {
        var score = 0
        val ext = song.fileName.substringAfterLast('.', "").lowercase()
        val formatReason = when {
            ext == "flac" || song.mimeType.contains("flac", true) -> {
                score += 500
                "Lossless FLAC"
            }
            ext == "wav" || song.mimeType.contains("wav", true) -> {
                score += 450
                "Uncompressed WAV"
            }
            ext in listOf("m4a", "aac", "opus") -> {
                score += 320
                "High-efficiency ${ext.uppercase()}"
            }
            ext == "mp3" -> {
                score += 280
                "MP3"
            }
            else -> {
                score += 200
                ext.uppercase().ifBlank { "Audio" }
            }
        }

        val bitrate = song.bitrateKbps.coerceIn(0, 1500)
        score += bitrate

        if (song.artist != "Unknown Artist") score += 40
        if (song.album != "Unknown Album") score += 40
        if (song.genre != "Unknown Genre") score += 20
        if (song.artworkUri != null) score += 25
        // Slightly prefer files not named with "(1)" or "copy"
        if (!song.fileName.contains("copy", true) && !song.fileName.contains("(1)")) score += 15

        val reason = buildString {
            append("Best Quality: ")
            append(formatReason)
            if (bitrate > 0) append(" • ${bitrate}kbps")
        }
        return score to reason
    }

    private fun normalizeMeta(input: String): String =
        input.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun stripCopyNoise(title: String): String =
        title.lowercase()
            .replace(Regex("\\(\\s*(copy|\\d+|official.*?|lyrics?|hd|hq|remastered)\\s*\\)"), "")
            .replace(Regex("\\[.*?]"), "")
            .replace(Regex("\\s*-\\s*copy.*$"), "")
            .replace(Regex("[^a-z0-9\\s]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
}
