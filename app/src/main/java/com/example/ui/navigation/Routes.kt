package com.example.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
object SplashRoute

@Serializable
object HomeRoute

@Serializable
data class AlbumDetailRoute(val albumId: Long, val albumName: String)

@Serializable
data class ArtistDetailRoute(val artistName: String)

@Serializable
data class PlaylistDetailRoute(val playlistId: Long, val smartType: String = "")

@Serializable
data class FolderDetailRoute(val folderPath: String, val folderName: String)

@Serializable
data class GenreDetailRoute(val genreName: String)

@Serializable
object FullPlayerRoute

@Serializable
object EqualizerRoute

@Serializable
object LyricsRoute

@Serializable
object QueueRoute

@Serializable
object ThemesRoute

@Serializable
object SearchRoute

@Serializable
object SettingsRoute

@Serializable
object DuplicateDetectorRoute

@Serializable
object ScanHistoryRoute

@Serializable
object AboutRoute
