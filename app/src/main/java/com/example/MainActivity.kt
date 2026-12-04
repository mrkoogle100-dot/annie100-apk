package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.ui.navigation.AboutRoute
import com.example.ui.navigation.AlbumDetailRoute
import com.example.ui.navigation.ArtistDetailRoute
import com.example.ui.navigation.DuplicateDetectorRoute
import com.example.ui.navigation.EqualizerRoute
import com.example.ui.navigation.FolderDetailRoute
import com.example.ui.navigation.FullPlayerRoute
import com.example.ui.navigation.GenreDetailRoute
import com.example.ui.navigation.HomeRoute
import com.example.ui.navigation.LyricsRoute
import com.example.ui.navigation.PlaylistDetailRoute
import com.example.ui.navigation.QueueRoute
import com.example.ui.navigation.ScanHistoryRoute
import com.example.ui.navigation.SearchRoute
import com.example.ui.navigation.SettingsRoute
import com.example.ui.navigation.SplashRoute
import com.example.ui.navigation.ThemesRoute
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AlbumDetailScreen
import com.example.ui.screens.ArtistDetailScreen
import com.example.ui.screens.DuplicateDetectorScreen
import com.example.ui.screens.EqualizerScreen
import com.example.ui.screens.FolderDetailScreen
import com.example.ui.screens.FullPlayerScreen
import com.example.ui.screens.GenreDetailScreen
import com.example.ui.screens.HomeLibraryScreen
import com.example.ui.screens.LyricsScreen
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.ScanHistoryScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.HdMusicPlayerTheme
import com.example.ui.viewmodel.DuplicateDetectorViewModel
import com.example.ui.viewmodel.EqualizerViewModel
import com.example.ui.viewmodel.MusicViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HdMusicAppRoot()
        }
    }
}

@Composable
fun HdMusicAppRoot(
    musicViewModel: MusicViewModel = viewModel(),
    equalizerViewModel: EqualizerViewModel = viewModel(),
    duplicateViewModel: DuplicateDetectorViewModel = viewModel()
) {
    val prefs by musicViewModel.preferences.collectAsStateWithLifecycle()
    val navController = rememberNavController()

    HdMusicPlayerTheme(themeMode = prefs.appThemeMode) {
        NavHost(
            navController = navController,
            startDestination = SplashRoute,
            enterTransition = { fadeIn() },
            exitTransition = { fadeOut() }
        ) {
            composable<SplashRoute> {
                SplashScreen(
                    onFinished = {
                        navController.navigate(HomeRoute) {
                            popUpTo(SplashRoute) { inclusive = true }
                        }
                    }
                )
            }

            composable<HomeRoute> {
                HomeLibraryScreen(
                    viewModel = musicViewModel,
                    onOpenFullPlayer = { navController.navigate(FullPlayerRoute) },
                    onOpenAlbum = { id, name -> navController.navigate(AlbumDetailRoute(id, name)) },
                    onOpenArtist = { name -> navController.navigate(ArtistDetailRoute(name)) },
                    onOpenPlaylist = { id, smart -> navController.navigate(PlaylistDetailRoute(id, smart)) },
                    onOpenFolder = { path, name -> navController.navigate(FolderDetailRoute(path, name)) },
                    onOpenGenre = { name -> navController.navigate(GenreDetailRoute(name)) },
                    onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                    onOpenThemes = { navController.navigate(ThemesRoute) },
                    onOpenSearch = { navController.navigate(SearchRoute) },
                    onOpenSettings = { navController.navigate(SettingsRoute) },
                    onOpenDuplicateDetector = { navController.navigate(DuplicateDetectorRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) }
                )
            }

            composable<AlbumDetailRoute> { entry ->
                val args = entry.toRoute<AlbumDetailRoute>()
                AlbumDetailScreen(
                    albumId = args.albumId,
                    albumName = args.albumName,
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenFullPlayer = { navController.navigate(FullPlayerRoute) }
                )
            }

            composable<ArtistDetailRoute> { entry ->
                val args = entry.toRoute<ArtistDetailRoute>()
                ArtistDetailScreen(
                    artistName = args.artistName,
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { id, name -> navController.navigate(AlbumDetailRoute(id, name)) },
                    onOpenFullPlayer = { navController.navigate(FullPlayerRoute) }
                )
            }

            composable<PlaylistDetailRoute> { entry ->
                val args = entry.toRoute<PlaylistDetailRoute>()
                PlaylistDetailScreen(
                    playlistId = args.playlistId,
                    smartType = args.smartType,
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenFullPlayer = { navController.navigate(FullPlayerRoute) }
                )
            }

            composable<FolderDetailRoute> { entry ->
                val args = entry.toRoute<FolderDetailRoute>()
                FolderDetailScreen(
                    folderPath = args.folderPath,
                    folderName = args.folderName,
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenFullPlayer = { navController.navigate(FullPlayerRoute) }
                )
            }

            composable<GenreDetailRoute> { entry ->
                val args = entry.toRoute<GenreDetailRoute>()
                GenreDetailScreen(
                    genreName = args.genreName,
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenFullPlayer = { navController.navigate(FullPlayerRoute) }
                )
            }

            composable<FullPlayerRoute> {
                FullPlayerScreen(
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenQueue = { navController.navigate(QueueRoute) },
                    onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                    onOpenThemes = { navController.navigate(ThemesRoute) },
                    onOpenLyrics = { navController.navigate(LyricsRoute) },
                    onOpenArtist = { name -> navController.navigate(ArtistDetailRoute(name)) }
                )
            }

            composable<EqualizerRoute> {
                EqualizerScreen(
                    viewModel = equalizerViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<LyricsRoute> {
                LyricsScreen(
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<QueueRoute> {
                QueueScreen(
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<ThemesRoute> {
                ThemesScreen(
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            composable<SearchRoute> {
                SearchScreen(
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenAlbum = { id, name -> navController.navigate(AlbumDetailRoute(id, name)) },
                    onOpenArtist = { name -> navController.navigate(ArtistDetailRoute(name)) },
                    onOpenPlaylist = { id, smart -> navController.navigate(PlaylistDetailRoute(id, smart)) },
                    onOpenFolder = { path, name -> navController.navigate(FolderDetailRoute(path, name)) }
                )
            }

            composable<SettingsRoute> {
                SettingsScreen(
                    viewModel = musicViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenEqualizer = { navController.navigate(EqualizerRoute) },
                    onOpenThemes = { navController.navigate(ThemesRoute) },
                    onOpenDuplicateDetector = { navController.navigate(DuplicateDetectorRoute) },
                    onOpenScanHistory = { navController.navigate(ScanHistoryRoute) },
                    onOpenAbout = { navController.navigate(AboutRoute) }
                )
            }

            composable<DuplicateDetectorRoute> {
                DuplicateDetectorScreen(
                    musicViewModel = musicViewModel,
                    duplicateViewModel = duplicateViewModel,
                    onBack = { navController.popBackStack() },
                    onOpenHistory = { navController.navigate(ScanHistoryRoute) }
                )
            }

            composable<ScanHistoryRoute> {
                ScanHistoryScreen(
                    duplicateViewModel = duplicateViewModel,
                    onBack = { navController.popBackStack() },
                    onStartNewScan = {
                        navController.navigate(DuplicateDetectorRoute) {
                            popUpTo(ScanHistoryRoute) { inclusive = true }
                        }
                    }
                )
            }

            composable<AboutRoute> {
                AboutScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
