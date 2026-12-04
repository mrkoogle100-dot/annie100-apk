package com.example.model

import android.net.Uri
import kotlinx.serialization.Serializable

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val contentUri: Uri,
    val artworkUri: Uri?,
    val filePath: String,
    val fileName: String,
    val folderName: String,
    val folderPath: String,
    val sizeBytes: Long,
    val dateAddedSec: Long,
    val trackNumber: Int,
    val genre: String,
    val mimeType: String,
    val bitrateKbps: Int = 0,
    val sampleRateHz: Int = 0
)

data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val artworkUri: Uri?,
    val songCount: Int,
    val totalDurationMs: Long
)

data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int,
    val artworkUri: Uri?
)

data class FolderGroup(
    val name: String,
    val path: String,
    val songCount: Int,
    val artworkUri: Uri?
)

data class GenreGroup(
    val name: String,
    val songCount: Int,
    val artworkUri: Uri?
)

enum class LibraryTab(val label: String) {
    SONGS("SONGS"),
    ALBUMS("ALBUMS"),
    ARTISTS("ARTISTS"),
    PLAYLISTS("PLAYLIST"),
    FOLDERS("FOLDERS"),
    GENRES("GENRES")
}

enum class SortOrder(val label: String) {
    TITLE_ASC("Alphabetical (A-Z)"),
    DATE_ADDED_DESC("Recently Added"),
    DURATION_DESC("Duration"),
    ARTIST_ASC("Artist"),
    SIZE_DESC("File Size")
}

enum class RepeatModeState {
    OFF,
    ALL,
    ONE
}

enum class AppThemeMode(val label: String) {
    DARK("Dark Mode"),
    LIGHT("Light Mode"),
    SYSTEM("System Default")
}

enum class PlayerThemeId {
    DYNAMIC_ARTWORK,
    BLURRED_ARTWORK,
    NEON_BLUE,
    PURPLE_GLOW,
    PINK_GRADIENT,
    DARK_AMOLED,
    OCEAN_BLUE,
    SUNSET_ORANGE,
    COLORFUL_SPECTRUM,
    MINIMAL_BLACK,
    MODERN_GLASS,
    RGB_MUSIC_VISUALIZER,
    CUSTOM_WALLPAPER
}

enum class VisualizerStyle(val label: String) {
    EQUALIZER_BARS("Equalizer Bars"),
    WAVEFORM("Waveform"),
    SPECTRUM_ANALYZER("Spectrum Analyzer"),
    CIRCULAR_RGB("Circular RGB")
}

enum class SearchFilter(val label: String) {
    ALL("All"),
    FAVORITES("Favorites"),
    RECENTLY_ADDED("Recently Added"),
    RECENTLY_PLAYED("Recently Played"),
    MOST_PLAYED("Most Played"),
    DURATION_LONG("3+ Min"),
    MP3("MP3"),
    FLAC("FLAC"),
    M4A_AAC("M4A/AAC"),
    WAV_OGG("WAV/OGG")
}

@Serializable
data class LyricLine(
    val timestampMs: Long?,
    val text: String
)

data class EqualizerBandState(
    val index: Int,
    val centerFreqLabel: String,
    val centerFreqHz: Int,
    val levelDb: Float // -15f .. +15f
)

data class EqualizerState(
    val enabled: Boolean = true,
    val currentPresetName: String = "Custom",
    val bands: List<EqualizerBandState> = defaultBands(),
    val bassBoostStrength: Int = 250, // 0..1000
    val virtualizerStrength: Int = 200, // 0..1000
    val isHardwareSupported: Boolean = true
) {
    companion object {
        fun defaultBands(): List<EqualizerBandState> = listOf(
            EqualizerBandState(0, "60Hz", 60, 3f),
            EqualizerBandState(1, "230Hz", 230, 0f),
            EqualizerBandState(2, "910Hz", 910, 0f),
            EqualizerBandState(3, "3.6kHz", 3600, 6f),
            EqualizerBandState(4, "14kHz", 14000, -1f)
        )
    }
}

enum class DuplicateMatchType(val label: String) {
    EXACT_HASH("Exact File Hash (SHA-256)"),
    METADATA_MATCH("Metadata Match"),
    SIMILAR_AUDIO("Similar Audio")
}

data class DuplicateCandidate(
    val song: Song,
    val sha256: String?,
    val qualityScore: Int,
    val isRecommendedKeep: Boolean,
    val keepReason: String
)

data class DuplicateGroup(
    val groupId: String,
    val matchType: DuplicateMatchType,
    val title: String,
    val artist: String,
    val items: List<DuplicateCandidate>
) {
    val extraDuplicateBytes: Long
        get() = items.filterNot { it.isRecommendedKeep }.sumOf { it.song.sizeBytes }
}

data class DuplicateScanProgress(
    val isScanning: Boolean = false,
    val filesScanned: Int = 0,
    val totalFiles: Int = 0,
    val currentFileName: String = "",
    val groupsFound: Int = 0,
    val phaseLabel: String = "Ready to scan"
)

data class UserPreferences(
    val appThemeMode: AppThemeMode = AppThemeMode.DARK,
    val playerThemeId: PlayerThemeId = PlayerThemeId.DYNAMIC_ARTWORK,
    val customWallpaperUri: String? = null,
    val visualizerEnabled: Boolean = true,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.SPECTRUM_ANALYZER,
    val showLyricsButton: Boolean = true,
    val showQuickSeekControls: Boolean = true,
    val rotateAlbumArtwork: Boolean = true,
    val keepScreenOn: Boolean = false,
    val animationsEnabled: Boolean = true,
    val hideShortAudio: Boolean = true,
    val gaplessPlayback: Boolean = true,
    val audioFadeEnabled: Boolean = false,
    val pauseOnUnplug: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val showNotificationArtwork: Boolean = true,
    val defaultStartupTab: LibraryTab = LibraryTab.SONGS,
    val sortOrder: SortOrder = SortOrder.TITLE_ASC,
    val albumsGridMode: Boolean = true,
    val lyricsFontSizeSp: Float = 18f,
    val lyricsAccentColorIndex: Int = 0,
    val lyricsCenterActive: Boolean = true,
    val includedFolders: Set<String> = emptySet(),
    val excludedFolders: Set<String> = emptySet(),
    val languageLabel: String = "English",
    val defaultPlaybackSpeed: Float = 1.0f
)
