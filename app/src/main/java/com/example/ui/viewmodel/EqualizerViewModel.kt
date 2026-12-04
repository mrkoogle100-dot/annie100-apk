package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.HdMusicApplication
import com.example.data.local.CustomEqPresetEntity
import com.example.model.EqualizerBandState
import com.example.model.EqualizerState
import com.example.player.AudioEffectManager
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class EqualizerViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as HdMusicApplication
    private val prefsManager = app.preferencesManager
    private val repo = app.musicRepository
    private val effectManager = app.audioEffectManager

    val eqState: StateFlow<EqualizerState> = effectManager.state
    val customPresets: StateFlow<List<CustomEqPresetEntity>> = repo.customEqPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            prefsManager.equalizerState.collect { saved ->
                effectManager.applyState(saved)
                return@collect
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        val next = eqState.value.copy(enabled = enabled)
        updateAndSave(next)
    }

    fun selectBuiltinPreset(presetName: String) {
        val levels = AudioEffectManager.BUILTIN_PRESETS[presetName] ?: return
        val updatedBands = eqState.value.bands.mapIndexed { idx, band ->
            band.copy(levelDb = levels.getOrElse(idx) { 0f })
        }
        updateAndSave(
            eqState.value.copy(
                currentPresetName = presetName,
                bands = updatedBands
            )
        )
    }

    fun selectCustomPreset(preset: CustomEqPresetEntity) {
        val levels = preset.bandLevelsCsv.split(",").mapNotNull { it.toFloatOrNull() }
        val updatedBands = eqState.value.bands.mapIndexed { idx, band ->
            band.copy(levelDb = levels.getOrElse(idx) { 0f }.coerceIn(-15f, 15f))
        }
        updateAndSave(
            eqState.value.copy(
                currentPresetName = preset.name,
                bands = updatedBands,
                bassBoostStrength = preset.bassStrength,
                virtualizerStrength = preset.virtualizerStrength
            )
        )
    }

    fun updateBandLevel(bandIndex: Int, levelDb: Float) {
        val clamped = levelDb.coerceIn(-15f, 15f)
        val updatedBands: List<EqualizerBandState> = eqState.value.bands.mapIndexed { idx, band ->
            if (idx == bandIndex) band.copy(levelDb = clamped) else band
        }
        updateAndSave(
            eqState.value.copy(
                currentPresetName = "Custom",
                bands = updatedBands
            )
        )
    }

    fun updateBassStrength(strength: Int) {
        updateAndSave(eqState.value.copy(bassBoostStrength = strength.coerceIn(0, 1000)))
    }

    fun updateVirtualizerStrength(strength: Int) {
        updateAndSave(eqState.value.copy(virtualizerStrength = strength.coerceIn(0, 1000)))
    }

    fun saveCustomPreset(name: String) {
        if (name.isBlank()) return
        val current = eqState.value
        viewModelScope.launch {
            repo.saveCustomEqPreset(
                name = name,
                bandLevels = current.bands.map { it.levelDb },
                bass = current.bassBoostStrength,
                virtualizer = current.virtualizerStrength
            )
            updateAndSave(current.copy(currentPresetName = name.trim()))
        }
    }

    fun renameCustomPreset(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            repo.renameCustomEqPreset(id, newName)
        }
    }

    fun deleteCustomPreset(id: Long) {
        viewModelScope.launch {
            repo.deleteCustomEqPreset(id)
        }
    }

    fun restoreDefaults() {
        updateAndSave(
            EqualizerState(
                enabled = true,
                currentPresetName = "Normal",
                bands = EqualizerState.defaultBands().map { it.copy(levelDb = 0f) },
                bassBoostStrength = 0,
                virtualizerStrength = 0,
                isHardwareSupported = eqState.value.isHardwareSupported
            )
        )
    }

    private fun updateAndSave(next: EqualizerState) {
        effectManager.applyState(next)
        viewModelScope.launch {
            prefsManager.saveEqualizerState(next)
        }
    }
}
