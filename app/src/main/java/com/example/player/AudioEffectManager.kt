package com.example.player

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.media.audiofx.Visualizer
import androidx.core.content.ContextCompat
import com.example.model.EqualizerBandState
import com.example.model.EqualizerState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.hypot

class AudioEffectManager(private val context: Context) {

    companion object {
        val BUILTIN_PRESETS: Map<String, List<Float>> = linkedMapOf(
            "Normal" to listOf(0f, 0f, 0f, 0f, 0f),
            "Classical" to listOf(5f, 3f, -2f, 4f, 4f),
            "Dance" to listOf(6f, 2f, 1f, 4f, 3f),
            "Flat" to listOf(0f, 0f, 0f, 0f, 0f),
            "Folk" to listOf(3f, 1f, 0f, 2f, -1f),
            "Heavy Metal" to listOf(4f, 1f, 7f, 3f, 1f),
            "Hip Hop" to listOf(6f, 4f, 0f, 2f, 3f),
            "Jazz" to listOf(4f, 2f, -2f, 2f, 5f),
            "Pop" to listOf(-1f, 2f, 5f, 2f, -1f),
            "Rock" to listOf(5f, 3f, -1f, 3f, 5f)
        )
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var visualizer: Visualizer? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    private val _fftBars = MutableStateFlow(FloatArray(32) { 0.15f })
    val fftBars: StateFlow<FloatArray> = _fftBars.asStateFlow()

    private val _hasLiveFft = MutableStateFlow(false)
    val hasLiveFft: StateFlow<Boolean> = _hasLiveFft.asStateFlow()

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        releaseEffects()
        attachedSessionId = audioSessionId

        var eqSupported = false
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            eqSupported = true
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId)
        }
        runCatching {
            virtualizer = Virtualizer(0, audioSessionId)
        }

        _state.value = _state.value.copy(isHardwareSupported = eqSupported)
        applyStateToHardware(_state.value)
        attachVisualizerIfPermitted(audioSessionId)
    }

    fun attachVisualizerIfPermitted(audioSessionId: Int = attachedSessionId) {
        if (audioSessionId <= 0) return
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            _hasLiveFft.value = false
            return
        }
        runCatching { visualizer?.release() }
        visualizer = null
        runCatching {
            val vis = Visualizer(audioSessionId)
            vis.captureSize = Visualizer.getCaptureSizeRange()[1].coerceAtMost(512)
            vis.setDataCaptureListener(
                object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(
                        visualizer: Visualizer?,
                        waveform: ByteArray?,
                        samplingRate: Int
                    ) = Unit

                    override fun onFftDataCapture(
                        visualizer: Visualizer?,
                        fft: ByteArray?,
                        samplingRate: Int
                    ) {
                        if (fft == null || fft.size < 4) return
                        val barCount = 32
                        val bars = FloatArray(barCount)
                        val binsPerBar = ((fft.size / 2) / barCount).coerceAtLeast(1)
                        for (i in 0 until barCount) {
                            var sum = 0f
                            for (j in 0 until binsPerBar) {
                                val idx = (i * binsPerBar + j) * 2
                                if (idx + 1 < fft.size) {
                                    val re = fft[idx].toFloat()
                                    val im = fft[idx + 1].toFloat()
                                    sum += hypot(re, im)
                                }
                            }
                            val avg = sum / binsPerBar
                            bars[i] = (avg / 96f).coerceIn(0.06f, 1f)
                        }
                        _fftBars.value = bars
                    }
                },
                Visualizer.getMaxCaptureRate() / 2,
                false,
                true
            )
            vis.enabled = true
            visualizer = vis
            _hasLiveFft.value = true
        }.onFailure {
            _hasLiveFft.value = false
        }
    }

    fun applyState(newState: EqualizerState) {
        _state.value = newState
        applyStateToHardware(newState)
    }

    private fun applyStateToHardware(eqState: EqualizerState) {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = eqState.enabled
                val numBands = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange // [minMillibels, maxMillibels], typically [-1500, 1500]
                val minMb = range[0].toFloat()
                val maxMb = range[1].toFloat()
                eqState.bands.forEachIndexed { idx, band ->
                    if (idx < numBands) {
                        val mb = (band.levelDb * 100f).coerceIn(minMb, maxMb).toInt().toShort()
                        eq.setBandLevel(idx.toShort(), mb)
                    }
                }
            }
        }
        runCatching {
            bassBoost?.let { bb ->
                bb.enabled = eqState.enabled && eqState.bassBoostStrength > 0
                if (bb.strengthSupported) {
                    bb.setStrength(eqState.bassBoostStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
        runCatching {
            virtualizer?.let { virt ->
                virt.enabled = eqState.enabled && eqState.virtualizerStrength > 0
                if (virt.strengthSupported) {
                    virt.setStrength(eqState.virtualizerStrength.coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    fun getCurrentBandLabels(): List<EqualizerBandState> {
        return _state.value.bands
    }

    fun releaseEffects() {
        runCatching { visualizer?.enabled = false }
        runCatching { visualizer?.release() }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        visualizer = null
        equalizer = null
        bassBoost = null
        virtualizer = null
        attachedSessionId = 0
        _hasLiveFft.value = false
    }
}
