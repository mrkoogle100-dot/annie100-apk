package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.PlayerThemeId
import com.example.model.VisualizerStyle
import com.example.ui.components.ArtworkImage
import com.example.ui.components.AudioVisualizerCanvas
import com.example.ui.components.CircularSeekRing
import com.example.ui.components.PlayerBackdrop
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.PlayerThemes
import com.example.ui.viewmodel.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemesScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val dynamicColors by viewModel.dynamicColors.collectAsStateWithLifecycle()
    val currentSong by viewModel.playerController.currentSong.collectAsStateWithLifecycle()

    var previewThemeId by remember(prefs.playerThemeId) { mutableStateOf(prefs.playerThemeId) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomWallpaper(uri)
            previewThemeId = PlayerThemeId.CUSTOM_WALLPAPER
            viewModel.showMessage("Custom gallery wallpaper applied")
        }
    }

    val previewSpec = PlayerThemes.byId(previewThemeId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF201342), Color(0xFF100C22), Color(0xFF07080F))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        TopAppBar(
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            },
            title = {
                Text(stringResource(R.string.change_wallpaper_title), color = Color.White, style = MaterialTheme.typography.titleLarge)
            },
            actions = {
                IconButton(onClick = {
                    viewModel.restoreDefaultTheme()
                    previewThemeId = PlayerThemeId.DYNAMIC_ARTWORK
                    viewModel.showMessage("Default theme restored")
                }) {
                    Icon(Icons.Filled.RestartAlt, contentDescription = "Restore default theme", tint = Color.White)
                }
            }
        )

        // Live Player Preview Window
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 28.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
        ) {
            PlayerBackdrop(
                themeId = previewThemeId,
                artworkUri = currentSong?.artworkUri,
                customWallpaperUri = prefs.customWallpaperUri,
                dynamicColors = dynamicColors
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Music Player", color = Color.White, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = if (previewThemeId == PlayerThemeId.CUSTOM_WALLPAPER) "Custom Photo" else previewSpec.title,
                            color = previewSpec.accentColor,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    Box(modifier = Modifier.size(168.dp), contentAlignment = Alignment.Center) {
                        CircularSeekRing(
                            progress = 0.45f,
                            accentColor = previewSpec.accentColor,
                            accentSecondary = previewSpec.accentSecondary,
                            onSeekProgress = {},
                            modifier = Modifier.size(164.dp)
                        )
                        ArtworkImage(
                            artworkUri = currentSong?.artworkUri,
                            contentDescription = "Preview Artwork",
                            modifier = Modifier
                                .size(134.dp)
                                .clip(CircleShape)
                        )
                    }

                    AudioVisualizerCanvas(
                        style = VisualizerStyle.SPECTRUM_ANALYZER,
                        isPlaying = true,
                        fftBars = FloatArray(32),
                        hasLiveFft = false,
                        accentColor = previewSpec.accentColor,
                        accentSecondary = previewSpec.accentSecondary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.SkipPrevious, null, tint = Color.White)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(CoralPink, CoralOrange))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Pause, null, tint = Color.White)
                        }
                        Icon(Icons.Filled.SkipNext, null, tint = Color.White)
                    }
                }
            }
        }

        // Gallery Picker + Apply Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.PhotoLibrary, null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("Gallery Image", color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Button(
                onClick = {
                    viewModel.setPlayerTheme(previewThemeId)
                    viewModel.showMessage("Applied theme: ${previewSpec.title}")
                    onBack()
                },
                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                modifier = Modifier
                    .weight(1f)
                    .testTag("apply_theme_button")
            ) {
                Icon(Icons.Filled.Check, null)
                Spacer(Modifier.width(6.dp))
                Text("Apply Theme")
            }
        }

        // Bottom Theme Thumbnail Carousel
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(PlayerThemes.all, key = { it.id.name }) { spec ->
                val isSelected = previewThemeId == spec.id
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(96.dp)
                        .clickable {
                            previewThemeId = spec.id
                            viewModel.setPlayerTheme(spec.id)
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 92.dp, height = 122.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.verticalGradient(spec.gradientColors))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) CoralPink else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(14.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(spec.accentColor.copy(alpha = 0.85f))
                        )
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(CoralPink),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = spec.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) CoralPink else Color.White.copy(alpha = 0.85f),
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
