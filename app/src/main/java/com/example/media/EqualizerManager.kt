package com.example.media

import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class EqualizerState(
    val isSupported: Boolean = false,
    val isEnabled: Boolean = false,
    val presets: List<String> = emptyList(),
    val selectedPresetIndex: Int = -1,
    val bandFrequenciesHz: List<Int> = emptyList(),
    val bandLevelsMb: List<Short> = emptyList(),
    val minLevelMb: Short = -1500,
    val maxLevelMb: Short = 1500
)

class EqualizerManager {
    private var equalizer: Equalizer? = null
    private var attachedSessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attachToAudioSession(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == attachedSessionId) return
        release()
        runCatching {
            val eq = Equalizer(0, audioSessionId)
            equalizer = eq
            attachedSessionId = audioSessionId
            val numBands = eq.numberOfBands.toInt()
            val range = eq.bandLevelRange
            val minMb = range.getOrNull(0) ?: (-1500).toShort()
            val maxMb = range.getOrNull(1) ?: 1500.toShort()
            val freqs = (0 until numBands).map { band -> eq.getCenterFreq(band.toShort()) / 1000 }
            val levels = (0 until numBands).map { band -> eq.getBandLevel(band.toShort()) }
            val presets = (0 until eq.numberOfPresets.toInt()).map { idx -> eq.getPresetName(idx.toShort()) }
            _state.value = EqualizerState(
                isSupported = numBands > 0,
                isEnabled = eq.enabled,
                presets = presets,
                selectedPresetIndex = if (eq.currentPreset >= 0) eq.currentPreset.toInt() else -1,
                bandFrequenciesHz = freqs,
                bandLevelsMb = levels,
                minLevelMb = minMb,
                maxLevelMb = maxMb
            )
        }.onFailure {
            _state.value = EqualizerState(isSupported = false)
        }
    }

    fun setEnabled(enabled: Boolean) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = enabled
            _state.value = _state.value.copy(isEnabled = eq.enabled)
        }
    }

    fun selectPreset(index: Int) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = true
            eq.usePreset(index.toShort())
            val numBands = eq.numberOfBands.toInt()
            val levels = (0 until numBands).map { band -> eq.getBandLevel(band.toShort()) }
            _state.value = _state.value.copy(
                isEnabled = true,
                selectedPresetIndex = index,
                bandLevelsMb = levels
            )
        }
    }

    fun setBandLevel(bandIndex: Int, levelMb: Short) {
        val eq = equalizer ?: return
        runCatching {
            eq.enabled = true
            eq.setBandLevel(bandIndex.toShort(), levelMb)
            val updated = _state.value.bandLevelsMb.toMutableList()
            if (bandIndex in updated.indices) {
                updated[bandIndex] = levelMb
            }
            _state.value = _state.value.copy(
                isEnabled = true,
                selectedPresetIndex = -1,
                bandLevelsMb = updated
            )
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        equalizer = null
        attachedSessionId = 0
    }
}
