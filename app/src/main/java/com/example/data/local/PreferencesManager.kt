package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppThemeMode
import com.example.model.EqualizerState
import com.example.model.LibraryTab
import com.example.model.PlayerThemeId
import com.example.model.SortOrder
import com.example.model.UserPreferences
import com.example.model.VisualizerStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hd_music_prefs")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val PLAYER_THEME_ID = stringPreferencesKey("player_theme_id")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val VISUALIZER_ENABLED = booleanPreferencesKey("visualizer_enabled")
        val VISUALIZER_STYLE = stringPreferencesKey("visualizer_style")
        val SHOW_LYRICS_BUTTON = booleanPreferencesKey("show_lyrics_button")
        val SHOW_QUICK_SEEK = booleanPreferencesKey("show_quick_seek")
        val ROTATE_ALBUM_ART = booleanPreferencesKey("rotate_album_art")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HIDE_SHORT_AUDIO = booleanPreferencesKey("hide_short_audio")
        val GAPLESS_PLAYBACK = booleanPreferencesKey("gapless_playback")
        val AUDIO_FADE = booleanPreferencesKey("audio_fade")
        val PAUSE_ON_UNPLUG = booleanPreferencesKey("pause_on_unplug")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val SHOW_NOTIFICATION_ART = booleanPreferencesKey("show_notification_art")
        val DEFAULT_STARTUP_TAB = stringPreferencesKey("default_startup_tab")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val ALBUMS_GRID_MODE = booleanPreferencesKey("albums_grid_mode")
        val LYRICS_FONT_SIZE = floatPreferencesKey("lyrics_font_size")
        val LYRICS_COLOR_INDEX = intPreferencesKey("lyrics_color_index")
        val LYRICS_CENTER_ACTIVE = booleanPreferencesKey("lyrics_center_active")
        val INCLUDED_FOLDERS = stringSetPreferencesKey("included_folders")
        val EXCLUDED_FOLDERS = stringSetPreferencesKey("excluded_folders")
        val LANGUAGE_LABEL = stringPreferencesKey("language_label")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")

        // Equalizer persisted state
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET_NAME = stringPreferencesKey("eq_preset_name")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val EQ_BASS_STRENGTH = intPreferencesKey("eq_bass_strength")
        val EQ_VIRTUALIZER_STRENGTH = intPreferencesKey("eq_virtualizer_strength")

        // Last played state
        val LAST_PLAYED_SONG_ID = longPreferencesKey("last_played_song_id")
    }

    val userPreferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            appThemeMode = prefs[Keys.APP_THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            playerThemeId = prefs[Keys.PLAYER_THEME_ID]?.let { runCatching { PlayerThemeId.valueOf(it) }.getOrNull() }
                ?: PlayerThemeId.DYNAMIC_ARTWORK,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            visualizerEnabled = prefs[Keys.VISUALIZER_ENABLED] ?: true,
            visualizerStyle = prefs[Keys.VISUALIZER_STYLE]?.let { runCatching { VisualizerStyle.valueOf(it) }.getOrNull() }
                ?: VisualizerStyle.SPECTRUM_ANALYZER,
            showLyricsButton = prefs[Keys.SHOW_LYRICS_BUTTON] ?: true,
            showQuickSeekControls = prefs[Keys.SHOW_QUICK_SEEK] ?: true,
            rotateAlbumArtwork = prefs[Keys.ROTATE_ALBUM_ART] ?: true,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            hideShortAudio = prefs[Keys.HIDE_SHORT_AUDIO] ?: true,
            gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
            audioFadeEnabled = prefs[Keys.AUDIO_FADE] ?: false,
            pauseOnUnplug = prefs[Keys.PAUSE_ON_UNPLUG] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            showNotificationArtwork = prefs[Keys.SHOW_NOTIFICATION_ART] ?: true,
            defaultStartupTab = prefs[Keys.DEFAULT_STARTUP_TAB]?.let { runCatching { LibraryTab.valueOf(it) }.getOrNull() }
                ?: LibraryTab.SONGS,
            sortOrder = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                ?: SortOrder.TITLE_ASC,
            albumsGridMode = prefs[Keys.ALBUMS_GRID_MODE] ?: true,
            lyricsFontSizeSp = prefs[Keys.LYRICS_FONT_SIZE] ?: 18f,
            lyricsAccentColorIndex = prefs[Keys.LYRICS_COLOR_INDEX] ?: 0,
            lyricsCenterActive = prefs[Keys.LYRICS_CENTER_ACTIVE] ?: true,
            includedFolders = prefs[Keys.INCLUDED_FOLDERS] ?: emptySet(),
            excludedFolders = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
            languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: "English",
            defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f
        )
    }

    val equalizerState: Flow<EqualizerState> = context.dataStore.data.map { prefs ->
        val defaultBands = EqualizerState.defaultBands()
        val parsedLevels = prefs[Keys.EQ_BANDS_CSV]?.split(",")?.mapNotNull { it.toFloatOrNull() }
        val bands = if (parsedLevels != null && parsedLevels.size == defaultBands.size) {
            defaultBands.mapIndexed { index, band -> band.copy(levelDb = parsedLevels[index].coerceIn(-15f, 15f)) }
        } else {
            defaultBands
        }
        EqualizerState(
            enabled = prefs[Keys.EQ_ENABLED] ?: true,
            currentPresetName = prefs[Keys.EQ_PRESET_NAME] ?: "Custom",
            bands = bands,
            bassBoostStrength = prefs[Keys.EQ_BASS_STRENGTH] ?: 250,
            virtualizerStrength = prefs[Keys.EQ_VIRTUALIZER_STRENGTH] ?: 200
        )
    }

    val lastPlayedSongId: Flow<Long?> = context.dataStore.data.map { it[Keys.LAST_PLAYED_SONG_ID] }

    suspend fun updatePreferences(transform: (UserPreferences) -> UserPreferences) {
        context.dataStore.edit { prefs ->
            val current = UserPreferences(
                appThemeMode = prefs[Keys.APP_THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                    ?: AppThemeMode.DARK,
                playerThemeId = prefs[Keys.PLAYER_THEME_ID]?.let { runCatching { PlayerThemeId.valueOf(it) }.getOrNull() }
                    ?: PlayerThemeId.DYNAMIC_ARTWORK,
                customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
                visualizerEnabled = prefs[Keys.VISUALIZER_ENABLED] ?: true,
                visualizerStyle = prefs[Keys.VISUALIZER_STYLE]?.let { runCatching { VisualizerStyle.valueOf(it) }.getOrNull() }
                    ?: VisualizerStyle.SPECTRUM_ANALYZER,
                showLyricsButton = prefs[Keys.SHOW_LYRICS_BUTTON] ?: true,
                showQuickSeekControls = prefs[Keys.SHOW_QUICK_SEEK] ?: true,
                rotateAlbumArtwork = prefs[Keys.ROTATE_ALBUM_ART] ?: true,
                keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
                animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
                hideShortAudio = prefs[Keys.HIDE_SHORT_AUDIO] ?: true,
                gaplessPlayback = prefs[Keys.GAPLESS_PLAYBACK] ?: true,
                audioFadeEnabled = prefs[Keys.AUDIO_FADE] ?: false,
                pauseOnUnplug = prefs[Keys.PAUSE_ON_UNPLUG] ?: true,
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
                showNotificationArtwork = prefs[Keys.SHOW_NOTIFICATION_ART] ?: true,
                defaultStartupTab = prefs[Keys.DEFAULT_STARTUP_TAB]?.let { runCatching { LibraryTab.valueOf(it) }.getOrNull() }
                    ?: LibraryTab.SONGS,
                sortOrder = prefs[Keys.SORT_ORDER]?.let { runCatching { SortOrder.valueOf(it) }.getOrNull() }
                    ?: SortOrder.TITLE_ASC,
                albumsGridMode = prefs[Keys.ALBUMS_GRID_MODE] ?: true,
                lyricsFontSizeSp = prefs[Keys.LYRICS_FONT_SIZE] ?: 18f,
                lyricsAccentColorIndex = prefs[Keys.LYRICS_COLOR_INDEX] ?: 0,
                lyricsCenterActive = prefs[Keys.LYRICS_CENTER_ACTIVE] ?: true,
                includedFolders = prefs[Keys.INCLUDED_FOLDERS] ?: emptySet(),
                excludedFolders = prefs[Keys.EXCLUDED_FOLDERS] ?: emptySet(),
                languageLabel = prefs[Keys.LANGUAGE_LABEL] ?: "English",
                defaultPlaybackSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f
            )
            val updated = transform(current)
            prefs[Keys.APP_THEME_MODE] = updated.appThemeMode.name
            prefs[Keys.PLAYER_THEME_ID] = updated.playerThemeId.name
            if (updated.customWallpaperUri != null) {
                prefs[Keys.CUSTOM_WALLPAPER_URI] = updated.customWallpaperUri
            } else {
                prefs.remove(Keys.CUSTOM_WALLPAPER_URI)
            }
            prefs[Keys.VISUALIZER_ENABLED] = updated.visualizerEnabled
            prefs[Keys.VISUALIZER_STYLE] = updated.visualizerStyle.name
            prefs[Keys.SHOW_LYRICS_BUTTON] = updated.showLyricsButton
            prefs[Keys.SHOW_QUICK_SEEK] = updated.showQuickSeekControls
            prefs[Keys.ROTATE_ALBUM_ART] = updated.rotateAlbumArtwork
            prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
            prefs[Keys.ANIMATIONS_ENABLED] = updated.animationsEnabled
            prefs[Keys.HIDE_SHORT_AUDIO] = updated.hideShortAudio
            prefs[Keys.GAPLESS_PLAYBACK] = updated.gaplessPlayback
            prefs[Keys.AUDIO_FADE] = updated.audioFadeEnabled
            prefs[Keys.PAUSE_ON_UNPLUG] = updated.pauseOnUnplug
            prefs[Keys.NOTIFICATIONS_ENABLED] = updated.notificationsEnabled
            prefs[Keys.SHOW_NOTIFICATION_ART] = updated.showNotificationArtwork
            prefs[Keys.DEFAULT_STARTUP_TAB] = updated.defaultStartupTab.name
            prefs[Keys.SORT_ORDER] = updated.sortOrder.name
            prefs[Keys.ALBUMS_GRID_MODE] = updated.albumsGridMode
            prefs[Keys.LYRICS_FONT_SIZE] = updated.lyricsFontSizeSp
            prefs[Keys.LYRICS_COLOR_INDEX] = updated.lyricsAccentColorIndex
            prefs[Keys.LYRICS_CENTER_ACTIVE] = updated.lyricsCenterActive
            prefs[Keys.INCLUDED_FOLDERS] = updated.includedFolders
            prefs[Keys.EXCLUDED_FOLDERS] = updated.excludedFolders
            prefs[Keys.LANGUAGE_LABEL] = updated.languageLabel
            prefs[Keys.DEFAULT_SPEED] = updated.defaultPlaybackSpeed
        }
    }

    suspend fun saveEqualizerState(state: EqualizerState) {
        context.dataStore.edit { prefs ->
            prefs[Keys.EQ_ENABLED] = state.enabled
            prefs[Keys.EQ_PRESET_NAME] = state.currentPresetName
            prefs[Keys.EQ_BANDS_CSV] = state.bands.joinToString(",") { it.levelDb.toString() }
            prefs[Keys.EQ_BASS_STRENGTH] = state.bassBoostStrength
            prefs[Keys.EQ_VIRTUALIZER_STRENGTH] = state.virtualizerStrength
        }
    }

    suspend fun saveLastPlayedSongId(songId: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_PLAYED_SONG_ID] = songId
        }
    }
}
