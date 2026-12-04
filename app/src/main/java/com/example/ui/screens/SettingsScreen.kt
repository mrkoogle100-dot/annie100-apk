package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.AppThemeMode
import com.example.model.LibraryTab
import com.example.model.SortOrder
import com.example.model.VisualizerStyle
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.ElectricViolet
import com.example.ui.viewmodel.MusicViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MusicViewModel,
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenDuplicateDetector: () -> Unit,
    onOpenScanHistory: () -> Unit,
    onOpenAbout: () -> Unit
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()

    var showThemeDialog by remember { mutableStateOf(false) }
    var showStartupTabDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var showVisualizerStyleDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showFoldersDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(stringResource(R.string.settings_title)) }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // F. Highlighted Duplicate File Detector Card at top or dedicated section
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenDuplicateDetector)
                        .testTag("settings_duplicate_detector_card"),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Color(0xFF4C1838), Color(0xFF211442))))
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(CoralPink.copy(alpha = 0.25f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.FindInPage, contentDescription = null, tint = CoralPink)
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Duplicate File Detector",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "SHA-256 hash, metadata & similar audio scanner with smart keep recommendations",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }

            // A. General Settings
            item {
                SettingsSectionHeader("A. General Settings")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column {
                        SettingsActionRow(
                            title = "Application Theme",
                            subtitle = prefs.appThemeMode.label,
                            onClick = { showThemeDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            title = "Default Startup Screen",
                            subtitle = prefs.defaultStartupTab.label,
                            onClick = { showStartupTabDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            title = "Language",
                            subtitle = prefs.languageLabel,
                            onClick = { showLanguageDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Smooth Animations",
                            subtitle = "Rotating disc and artwork transitions",
                            checked = prefs.animationsEnabled,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(animationsEnabled = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Keep Screen On",
                            subtitle = "Prevent screen sleep on full player",
                            checked = prefs.keepScreenOn,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(keepScreenOn = v) } }
                        )
                    }
                }
            }

            // B. Audio Settings
            item {
                SettingsSectionHeader("B. Audio Settings")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column {
                        SettingsActionRow(
                            title = "Equalizer, Bass Booster & Virtualizer",
                            subtitle = "5-band EQ and rotary DSP controls",
                            leadingIcon = Icons.Filled.Equalizer,
                            onClick = onOpenEqualizer
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Gapless Playback",
                            subtitle = "Seamless track transitions",
                            checked = prefs.gaplessPlayback,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(gaplessPlayback = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Audio Fade In / Out",
                            subtitle = "Smooth volume ramp when starting/pausing",
                            checked = prefs.audioFadeEnabled,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(audioFadeEnabled = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Pause on Headphone Unplug",
                            subtitle = "Respect audio focus and noisy output",
                            checked = prefs.pauseOnUnplug,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(pauseOnUnplug = v) } }
                        )
                    }
                }
            }

            // C. Player Settings
            item {
                SettingsSectionHeader("C. Player Settings")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column {
                        SettingsActionRow(
                            title = "Player Themes & Wallpaper",
                            subtitle = prefs.playerThemeId.name.replace("_", " "),
                            leadingIcon = Icons.Filled.Palette,
                            onClick = onOpenThemes
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Album Artwork Rotation",
                            subtitle = "Spin circular album disc during playback",
                            checked = prefs.rotateAlbumArtwork,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(rotateAlbumArtwork = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Music Visualizer",
                            subtitle = "Show animated spectrum on player screen",
                            checked = prefs.visualizerEnabled,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(visualizerEnabled = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            title = "Visualizer Style",
                            subtitle = prefs.visualizerStyle.label,
                            onClick = { showVisualizerStyleDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Show Lyrics Shortcut",
                            subtitle = "Display lyrics link on player screen",
                            checked = prefs.showLyricsButton,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(showLyricsButton = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Show Quick Seek Bar",
                            subtitle = "-60s / -30s / -5s / +5s / +30s / +60s controls",
                            checked = prefs.showQuickSeekControls,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(showQuickSeekControls = v) } }
                        )
                    }
                }
            }

            // D. Library Settings
            item {
                SettingsSectionHeader("D. Library Settings")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column {
                        SettingsActionRow(
                            title = "Rescan Music Library",
                            subtitle = "Refresh device MediaStore tracks & metadata",
                            leadingIcon = Icons.Filled.Refresh,
                            onClick = {
                                viewModel.scanLibrary()
                                viewModel.showMessage("Rescanning device music library…")
                            }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Hide Short Audio Files",
                            subtitle = "Filter out clips under 30 seconds",
                            checked = prefs.hideShortAudio,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(hideShortAudio = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            title = "Default Sort Preference",
                            subtitle = prefs.sortOrder.label,
                            onClick = { showSortDialog = true }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            title = "Included & Excluded Folders",
                            subtitle = "${prefs.includedFolders.size} included • ${prefs.excludedFolders.size} excluded",
                            onClick = { showFoldersDialog = true }
                        )
                    }
                }
            }

            // E. Notification Settings
            item {
                SettingsSectionHeader("E. Notification & Lock-Screen Settings")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column {
                        SettingsSwitchRow(
                            title = "Playback Notification",
                            subtitle = "Show media controls in notification shade & lock screen",
                            checked = prefs.notificationsEnabled,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(notificationsEnabled = v) } }
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsSwitchRow(
                            title = "Notification Album Artwork",
                            subtitle = "Include album cover on lock-screen media card",
                            checked = prefs.showNotificationArtwork,
                            onCheckedChange = { v -> viewModel.updatePreferences { it.copy(showNotificationArtwork = v) } }
                        )
                    }
                }
            }

            // F. Storage & Duplicate File Detector History
            item {
                SettingsSectionHeader("F. Storage & Duplicate File Detector")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    Column {
                        SettingsActionRow(
                            title = "Duplicate File Detector",
                            subtitle = "Scan device audio for exact & similar duplicates",
                            leadingIcon = Icons.Filled.FindInPage,
                            onClick = onOpenDuplicateDetector
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        SettingsActionRow(
                            title = "Duplicate Scan History",
                            subtitle = "View past scans and recovered storage",
                            leadingIcon = Icons.Filled.History,
                            onClick = onOpenScanHistory
                        )
                    }
                }
            }

            // G. About Application
            item {
                SettingsSectionHeader("G. About Application")
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                    SettingsActionRow(
                        title = "About HD Music Player",
                        subtitle = "Version 1.0 • Privacy, Terms, Feedback & Share",
                        leadingIcon = Icons.Filled.Info,
                        onClick = onOpenAbout
                    )
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Application Theme") },
            text = {
                Column {
                    AppThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setAppThemeMode(mode); showThemeDialog = false }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.appThemeMode == mode, onClick = { viewModel.setAppThemeMode(mode); showThemeDialog = false })
                            Spacer(Modifier.width(8.dp))
                            Text(mode.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("Close") } }
        )
    }

    if (showStartupTabDialog) {
        AlertDialog(
            onDismissRequest = { showStartupTabDialog = false },
            title = { Text("Default Startup Screen") },
            text = {
                Column {
                    LibraryTab.entries.forEach { tab ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updatePreferences { it.copy(defaultStartupTab = tab) }
                                    showStartupTabDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.defaultStartupTab == tab,
                                onClick = {
                                    viewModel.updatePreferences { it.copy(defaultStartupTab = tab) }
                                    showStartupTabDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(tab.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showStartupTabDialog = false }) { Text("Close") } }
        )
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text("Default Sort Order") },
            text = {
                Column {
                    SortOrder.entries.forEach { order ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setSortOrder(order); showSortDialog = false }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.sortOrder == order, onClick = { viewModel.setSortOrder(order); showSortDialog = false })
                            Spacer(Modifier.width(8.dp))
                            Text(order.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showSortDialog = false }) { Text("Close") } }
        )
    }

    if (showVisualizerStyleDialog) {
        AlertDialog(
            onDismissRequest = { showVisualizerStyleDialog = false },
            title = { Text("Visualizer Style") },
            text = {
                Column {
                    VisualizerStyle.entries.forEach { style ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.setVisualizerStyle(style); showVisualizerStyleDialog = false }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = prefs.visualizerStyle == style, onClick = { viewModel.setVisualizerStyle(style); showVisualizerStyleDialog = false })
                            Spacer(Modifier.width(8.dp))
                            Text(style.label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showVisualizerStyleDialog = false }) { Text("Close") } }
        )
    }

    if (showLanguageDialog) {
        val languages = listOf("English", "Spanish", "French", "German", "Hindi", "Japanese")
        AlertDialog(
            onDismissRequest = { showLanguageDialog = false },
            title = { Text("Language Preference") },
            text = {
                Column {
                    languages.forEach { lang ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.updatePreferences { it.copy(languageLabel = lang) }
                                    showLanguageDialog = false
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.languageLabel == lang,
                                onClick = {
                                    viewModel.updatePreferences { it.copy(languageLabel = lang) }
                                    showLanguageDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(lang)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLanguageDialog = false }) { Text("Close") } }
        )
    }

    if (showFoldersDialog) {
        var excludePath by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showFoldersDialog = false },
            title = { Text("Folder Filters") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Excluded folders (${prefs.excludedFolders.size}):", style = MaterialTheme.typography.labelLarge)
                    if (prefs.excludedFolders.isEmpty()) {
                        Text("None (all accessible audio folders scanned)", style = MaterialTheme.typography.bodyMedium)
                    } else {
                        prefs.excludedFolders.forEach { path ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(path, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                TextButton(onClick = {
                                    viewModel.updatePreferences { it.copy(excludedFolders = it.excludedFolders - path) }
                                }) { Text("Remove") }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = excludePath,
                        onValueChange = { excludePath = it },
                        label = { Text("Exclude folder path (e.g. /storage/.../WhatsApp)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (excludePath.isNotBlank()) {
                        viewModel.updatePreferences { it.copy(excludedFolders = it.excludedFolders + excludePath.trim()) }
                        viewModel.scanLibrary()
                    }
                    showFoldersDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showFoldersDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = CoralPink,
        modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingIcon?.let {
            Icon(it, contentDescription = null, tint = CoralOrange)
            Spacer(Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
