package com.example.ui.screens

import android.app.Activity
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.FindInPage
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.DuplicateGroup
import com.example.model.DuplicateMatchType
import com.example.ui.components.ArtworkImage
import com.example.ui.theme.CoralOrange
import com.example.ui.theme.CoralPink
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.EmeraldMint
import com.example.ui.util.formatDuration
import com.example.ui.util.formatFileSize
import com.example.ui.viewmodel.DuplicateDetectorViewModel
import com.example.ui.viewmodel.MusicViewModel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicateDetectorScreen(
    musicViewModel: MusicViewModel,
    duplicateViewModel: DuplicateDetectorViewModel,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit
) {
    val allSongs by musicViewModel.allSongs.collectAsStateWithLifecycle()
    val progress by duplicateViewModel.progress.collectAsStateWithLifecycle()
    val groups by duplicateViewModel.groups.collectAsStateWithLifecycle()
    val selectedIds by duplicateViewModel.selectedDeleteIds.collectAsStateWithLifecycle()
    val hasScannedOnce by duplicateViewModel.hasScannedOnce.collectAsStateWithLifecycle()
    val history by duplicateViewModel.scanHistory.collectAsStateWithLifecycle()

    val enableExact by duplicateViewModel.enableExactHash.collectAsStateWithLifecycle()
    val enableMeta by duplicateViewModel.enableMetadataMatch.collectAsStateWithLifecycle()
    val enableSimilar by duplicateViewModel.enableSimilarMatch.collectAsStateWithLifecycle()

    var showConfirmDeleteDialog by remember { mutableStateOf(false) }

    val deleteSenderLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val targets = duplicateViewModel.getSelectedSongs()
            duplicateViewModel.finalizeDeletion(targets)
            musicViewModel.removeDeletedSongsFromLibrary(targets.map { it.id }.toSet())
            musicViewModel.showMessage("Safely removed ${targets.size} duplicate file(s)")
        }
    }

    val selectedSongs = remember(selectedIds, groups) { duplicateViewModel.getSelectedSongs() }
    val selectedBytes = remember(selectedSongs) { selectedSongs.sumOf { it.sizeBytes } }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text(stringResource(R.string.duplicate_detector_title)) },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Filled.History, contentDescription = "Scan history")
                    }
                }
            )
        },
        bottomBar = {
            if (selectedIds.isNotEmpty() && !progress.isScanning) {
                Surface(
                    tonalElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("${selectedIds.size} selected", style = MaterialTheme.typography.titleMedium, color = CoralPink)
                            Text("Free ${formatFileSize(selectedBytes)}", style = MaterialTheme.typography.bodyMedium)
                        }
                        Button(
                            onClick = { showConfirmDeleteDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.testTag("delete_selected_duplicates_button")
                        ) {
                            Icon(Icons.Filled.DeleteForever, null)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete Selected")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero Scanner Control Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.FindInPage, null, tint = CoralPink, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Smart Audio Duplicate Scanner", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${allSongs.size} library tracks ready • Zero auto-deletion",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        MethodToggleRow("Exact File Hash (SHA-256)", enableExact) {
                            duplicateViewModel.setMethodFlags(exact = it)
                        }
                        MethodToggleRow("Metadata Match (Title, Artist, Album, Duration)", enableMeta) {
                            duplicateViewModel.setMethodFlags(meta = it)
                        }
                        MethodToggleRow("Similar / Re-encoded Audio Detection", enableSimilar) {
                            duplicateViewModel.setMethodFlags(similar = it)
                        }

                        if (progress.isScanning) {
                            Spacer(Modifier.height(4.dp))
                            val pct = if (progress.totalFiles > 0) progress.filesScanned.toFloat() / progress.totalFiles.toFloat() else 0f
                            LinearProgressIndicator(
                                progress = { pct.coerceIn(0f, 1f) },
                                color = CoralPink,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "${progress.phaseLabel} (${progress.filesScanned}/${progress.totalFiles}) • ${progress.groupsFound} groups",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CoralOrange
                            )
                            if (progress.currentFileName.isNotBlank()) {
                                Text(
                                    text = progress.currentFileName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(
                                onClick = { duplicateViewModel.cancelScan() },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Cancel Scan") }
                        } else {
                            Button(
                                onClick = { duplicateViewModel.startScan(allSongs) },
                                enabled = allSongs.isNotEmpty() && (enableExact || enableMeta || enableSimilar),
                                colors = ButtonDefaults.buttonColors(containerColor = CoralPink),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("start_duplicate_scan_button")
                            ) {
                                Text(if (hasScannedOnce) "Rescan All Music" else "Scan All Music")
                            }
                        }

                        history.firstOrNull()?.let { last ->
                            val dateStr = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                                .format(Date(last.scannedAt))
                            Text(
                                text = "Last scan: $dateStr • ${last.detailsSummary}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Results Summary & Smart Select Bar
            if (hasScannedOnce && !progress.isScanning) {
                item {
                    if (groups.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = EmeraldMint.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.CheckCircle, null, tint = EmeraldMint)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("No Duplicates Found", style = MaterialTheme.typography.titleMedium, color = EmeraldMint)
                                    Text("Your library is clean across ${progress.totalFiles} scanned files.", style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    } else {
                        val totalRecoverable = groups.sumOf { it.extraDuplicateBytes }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${groups.size} Duplicate Group(s) • ${formatFileSize(totalRecoverable)} recoverable",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CoralOrange
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { duplicateViewModel.selectAllRecommendedDuplicates() },
                                        colors = ButtonDefaults.buttonColors(containerColor = ElectricViolet),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Filled.SelectAll, null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Select Duplicates (Keep Best)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (selectedIds.isNotEmpty()) {
                                        OutlinedButton(onClick = { duplicateViewModel.clearSelections() }) {
                                            Text("Clear")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                items(groups, key = { it.groupId }) { group ->
                    DuplicateGroupCard(
                        group = group,
                        selectedDeleteIds = selectedIds,
                        onToggleSelect = { duplicateViewModel.toggleCandidateSelection(it) },
                        onPlayPreview = { song -> musicViewModel.playerController.playSongs(listOf(song), 0) }
                    )
                }
            }
        }
    }

    if (showConfirmDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDeleteDialog = false },
            title = { Text("Confirm Safe Deletion") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "You are about to permanently delete ${selectedSongs.size} duplicate file(s) and free ${formatFileSize(selectedBytes)}. Recommended best-quality originals remain untouched unless explicitly selected."
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    selectedSongs.take(5).forEach { s ->
                        Text("• ${s.fileName} (${formatFileSize(s.sizeBytes)})", style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (selectedSongs.size > 5) {
                        Text("…and ${selectedSongs.size - 5} more file(s)", style = MaterialTheme.typography.labelSmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showConfirmDeleteDialog = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            duplicateViewModel.createMediaStoreDeleteIntent()?.let { pending ->
                                deleteSenderLauncher.launch(IntentSenderRequest.Builder(pending.intentSender).build())
                            }
                        } else {
                            duplicateViewModel.deleteLegacySelected { removed ->
                                musicViewModel.removeDeletedSongsFromLibrary(removed.map { it.id }.toSet())
                                musicViewModel.showMessage("Deleted ${removed.size} duplicate file(s)")
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete Permanently") }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MethodToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    selectedDeleteIds: Set<Long>,
    onToggleSelect: (Long) -> Unit,
    onPlayPreview: (com.example.model.Song) -> Unit
) {
    val badgeColor = when (group.matchType) {
        DuplicateMatchType.EXACT_HASH -> CoralPink
        DuplicateMatchType.METADATA_MATCH -> CoralOrange
        DuplicateMatchType.SIMILAR_AUDIO -> ElectricViolet
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ArtworkImage(
                    artworkUri = group.items.firstOrNull()?.song?.artworkUri,
                    contentDescription = group.title,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(group.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(group.artist, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = when (group.matchType) {
                            DuplicateMatchType.EXACT_HASH -> "Exact SHA-256"
                            DuplicateMatchType.METADATA_MATCH -> "Metadata"
                            DuplicateMatchType.SIMILAR_AUDIO -> "Similar"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            group.items.forEach { candidate ->
                val song = candidate.song
                val checked = song.id in selectedDeleteIds
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (candidate.isRecommendedKeep) EmeraldMint.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)
                        )
                        .clickable { onToggleSelect(song.id) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleSelect(song.id) }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = song.fileName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (candidate.isRecommendedKeep) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.Filled.Verified, contentDescription = "Recommended to keep", tint = EmeraldMint, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text(
                            text = "${formatFileSize(song.sizeBytes)} • ${formatDuration(song.durationMs)}${if (song.bitrateKbps > 0) " • ${song.bitrateKbps}kbps" else ""}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = song.filePath.ifBlank { song.folderPath },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (candidate.isRecommendedKeep) {
                            Text(
                                text = candidate.keepReason,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldMint
                            )
                        }
                    }
                    IconButton(onClick = { onPlayPreview(song) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Preview track", tint = CoralPink)
                    }
                }
            }
        }
    }
}
