package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.CustomEqPresetEntity
import com.example.player.AudioEffectManager
import com.example.ui.components.RotaryKnob
import com.example.ui.components.VerticalEqSlider
import com.example.ui.theme.CoralPink
import com.example.ui.viewmodel.EqualizerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerScreen(
    viewModel: EqualizerViewModel,
    onBack: () -> Unit
) {
    val eqState by viewModel.eqState.collectAsStateWithLifecycle()
    val customPresets by viewModel.customPresets.collectAsStateWithLifecycle()

    var presetDropdownOpen by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showManageDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<CustomEqPresetEntity?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF0A2433), Color(0xFF070A12), Color(0xFF05060A))
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("eq_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                title = {
                    Text(stringResource(R.string.equalizer_title), color = Color.White, style = MaterialTheme.typography.titleLarge)
                },
                actions = {
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "Equalizer menu", tint = Color.White)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Save custom preset") },
                                onClick = { menuOpen = false; showSaveDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Manage custom presets") },
                                onClick = { menuOpen = false; showManageDialog = true }
                            )
                            DropdownMenuItem(
                                text = { Text("Restore defaults") },
                                onClick = { menuOpen = false; viewModel.restoreDefaults() }
                            )
                        }
                    }
                }
            )

            // TURN OFF / Switch / TURN ON
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TURN OFF",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (!eqState.enabled) CoralPink else Color.White.copy(alpha = 0.65f)
                )
                Spacer(Modifier.width(14.dp))
                Switch(
                    checked = eqState.enabled,
                    onCheckedChange = { viewModel.setEnabled(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = CoralPink,
                        checkedTrackColor = CoralPink.copy(alpha = 0.4f),
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier.testTag("eq_master_switch")
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    text = "TURN ON",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (eqState.enabled) Color.White else Color.White.copy(alpha = 0.55f)
                )
            }

            // Preset Dropdown
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 56.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                        .clickable { presetDropdownOpen = true }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("eq_preset_dropdown"),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = eqState.currentPresetName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Icon(Icons.Filled.ArrowDropDown, contentDescription = "Select preset", tint = Color.White)
                }

                DropdownMenu(
                    expanded = presetDropdownOpen,
                    onDismissRequest = { presetDropdownOpen = false }
                ) {
                    AudioEffectManager.BUILTIN_PRESETS.keys.forEach { presetName ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    presetName,
                                    color = if (eqState.currentPresetName == presetName) CoralPink else MaterialTheme.colorScheme.onSurface
                                )
                            },
                            onClick = {
                                viewModel.selectBuiltinPreset(presetName)
                                presetDropdownOpen = false
                            }
                        )
                    }
                    if (customPresets.isNotEmpty()) {
                        HorizontalDivider()
                        customPresets.forEach { custom ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "★ ${custom.name}",
                                        color = if (eqState.currentPresetName == custom.name) CoralPink else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    viewModel.selectCustomPreset(custom)
                                    presetDropdownOpen = false
                                }
                            )
                        }
                    }
                }
            }

            if (!eqState.isHardwareSupported) {
                Text(
                    text = "Start playing a track to attach audio session effects.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 5-Band Vertical Sliders with left dB scale
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .padding(top = 24.dp, bottom = 24.dp, end = 6.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End
                ) {
                    Text("15dB", style = MaterialTheme.typography.labelSmall, color = CoralPink)
                    Spacer(Modifier.weight(1f))
                    Text("0", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                    Spacer(Modifier.weight(1f))
                    Text("-15dB", style = MaterialTheme.typography.labelSmall, color = CoralPink)
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    eqState.bands.forEach { band ->
                        VerticalEqSlider(
                            freqLabel = band.centerFreqLabel,
                            levelDb = band.levelDb,
                            enabled = eqState.enabled,
                            onValueChange = { newDb -> viewModel.updateBandLevel(band.index, newDb) }
                        )
                    }
                }
            }

            // Rotary Knobs: BASS and VIRTUALIZER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RotaryKnob(
                        label = "BASS",
                        value = eqState.bassBoostStrength,
                        enabled = eqState.enabled,
                        onValueChange = { viewModel.updateBassStrength(it) },
                        modifier = Modifier.testTag("eq_bass_knob")
                    )
                    Row(
                        modifier = Modifier.width(120.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("MIN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                        Text("MAX", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    RotaryKnob(
                        label = "VIRTUALIZER",
                        value = eqState.virtualizerStrength,
                        enabled = eqState.enabled,
                        onValueChange = { viewModel.updateVirtualizerStrength(it) },
                        modifier = Modifier.testTag("eq_virtualizer_knob")
                    )
                    Row(
                        modifier = Modifier.width(120.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("MIN", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                        Text("MAX", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.65f))
                    }
                }
            }
        }
    }

    if (showSaveDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            title = { Text("Save Custom Preset") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Preset name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        viewModel.saveCustomPreset(name)
                        showSaveDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showManageDialog) {
        AlertDialog(
            onDismissRequest = { showManageDialog = false },
            title = { Text("Custom Presets") },
            text = {
                if (customPresets.isEmpty()) {
                    Text("No saved custom presets yet.")
                } else {
                    Column {
                        customPresets.forEach { preset ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(preset.name, modifier = Modifier.weight(1f), fontWeight = FontWeight.Medium)
                                IconButton(onClick = { renameTarget = preset }) {
                                    Icon(Icons.Filled.Edit, contentDescription = "Rename preset")
                                }
                                IconButton(onClick = { viewModel.deleteCustomPreset(preset.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete preset", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageDialog = false }) { Text("Close") }
            }
        )
    }

    renameTarget?.let { target ->
        var newName by remember { mutableStateOf(target.name) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Preset") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("New name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        viewModel.renameCustomPreset(target.id, newName)
                        renameTarget = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}
