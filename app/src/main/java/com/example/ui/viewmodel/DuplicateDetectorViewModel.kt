package com.example.ui.viewmodel

import android.app.Application
import android.app.PendingIntent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HdMusicApplication
import com.example.data.local.DuplicateScanHistoryEntity
import com.example.model.DuplicateGroup
import com.example.model.DuplicateScanProgress
import com.example.model.Song
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DuplicateDetectorViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HdMusicApplication
    private val dupRepo = app.duplicateRepository

    private var scanJob: Job? = null
    private var lastHistoryId: Long = 0L

    private val _progress = MutableStateFlow(DuplicateScanProgress())
    val progress: StateFlow<DuplicateScanProgress> = _progress.asStateFlow()

    private val _groups = MutableStateFlow<List<DuplicateGroup>>(emptyList())
    val groups: StateFlow<List<DuplicateGroup>> = _groups.asStateFlow()

    private val _selectedDeleteIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedDeleteIds: StateFlow<Set<Long>> = _selectedDeleteIds.asStateFlow()

    private val _hasScannedOnce = MutableStateFlow(false)
    val hasScannedOnce: StateFlow<Boolean> = _hasScannedOnce.asStateFlow()

    private val _enableExactHash = MutableStateFlow(true)
    val enableExactHash: StateFlow<Boolean> = _enableExactHash.asStateFlow()

    private val _enableMetadataMatch = MutableStateFlow(true)
    val enableMetadataMatch: StateFlow<Boolean> = _enableMetadataMatch.asStateFlow()

    private val _enableSimilarMatch = MutableStateFlow(true)
    val enableSimilarMatch: StateFlow<Boolean> = _enableSimilarMatch.asStateFlow()

    val scanHistory: StateFlow<List<DuplicateScanHistoryEntity>> = dupRepo.scanHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setMethodFlags(exact: Boolean? = null, meta: Boolean? = null, similar: Boolean? = null) {
        exact?.let { _enableExactHash.value = it }
        meta?.let { _enableMetadataMatch.value = it }
        similar?.let { _enableSimilarMatch.value = it }
    }

    fun startScan(songs: List<Song>) {
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            _selectedDeleteIds.value = emptySet()
            _progress.value = DuplicateScanProgress(
                isScanning = true,
                filesScanned = 0,
                totalFiles = songs.size,
                phaseLabel = "Starting scan..."
            )
            val result = dupRepo.scanForDuplicates(
                songs = songs,
                enableExactHash = _enableExactHash.value,
                enableMetadataMatch = _enableMetadataMatch.value,
                enableSimilarMatch = _enableSimilarMatch.value,
                onProgress = { p -> _progress.value = p }
            )
            lastHistoryId = result.historyId
            _groups.value = result.groups
            _hasScannedOnce.value = true
        }
    }

    fun cancelScan() {
        scanJob?.cancel()
        _progress.value = _progress.value.copy(isScanning = false, phaseLabel = "Scan cancelled")
    }

    fun toggleCandidateSelection(songId: Long) {
        val next = _selectedDeleteIds.value.toMutableSet()
        if (songId in next) next.remove(songId) else next.add(songId)
        _selectedDeleteIds.value = next
    }

    fun selectAllRecommendedDuplicates() {
        val ids = _groups.value
            .flatMap { group -> group.items.filterNot { it.isRecommendedKeep } }
            .map { it.song.id }
            .toSet()
        _selectedDeleteIds.value = ids
    }

    fun clearSelections() {
        _selectedDeleteIds.value = emptySet()
    }

    fun getSelectedSongs(): List<Song> {
        val ids = _selectedDeleteIds.value
        return _groups.value.flatMap { it.items }.map { it.song }.filter { it.id in ids }.distinctBy { it.id }
    }

    fun createMediaStoreDeleteIntent(): PendingIntent? {
        val uris = getSelectedSongs().map { it.contentUri }
        return dupRepo.buildDeletePendingIntent(uris)
    }

    fun finalizeDeletion(deletedSongs: List<Song>) {
        val deletedIds = deletedSongs.map { it.id }.toSet()
        val freedBytes = deletedSongs.sumOf { it.sizeBytes }
        viewModelScope.launch {
            dupRepo.recordFreedSpace(lastHistoryId, freedBytes)
        }
        val updatedGroups = _groups.value.mapNotNull { group ->
            val remainingItems = group.items.filterNot { it.song.id in deletedIds }
            if (remainingItems.size > 1) group.copy(items = remainingItems) else null
        }
        _groups.value = updatedGroups
        _selectedDeleteIds.value = emptySet()
    }

    fun deleteLegacySelected(onComplete: (List<Song>) -> Unit) {
        val targets = getSelectedSongs()
        viewModelScope.launch {
            dupRepo.deleteUrisLegacy(targets.map { it.contentUri })
            finalizeDeletion(targets)
            onComplete(targets)
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            dupRepo.clearScanHistory()
        }
    }
}
