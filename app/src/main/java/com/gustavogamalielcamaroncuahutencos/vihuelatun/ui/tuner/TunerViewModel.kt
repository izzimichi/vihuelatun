package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import androidx.lifecycle.ViewModel
import com.gustavogamalielcamaroncuahutencos.vihuelatun.audio.AudioEngine
import com.gustavogamalielcamaroncuahutencos.vihuelatun.audio.PitchMath
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.Instrument
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.TunerUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

class TunerViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(TunerUiState())
    val uiState: StateFlow<TunerUiState> = _uiState.asStateFlow()

    private var smoothedCents = 0f
    private var lastValidFrequency = 0.0

    private val audioEngine = AudioEngine { frequencyHz, amplitude ->
        handlePitch(frequencyHz, amplitude)
    }

    /** Marca que ya mostramos la solicitud de permiso al usuario. */
    fun markPermissionRequested() {
        _uiState.update { it.copy(permissionRequested = true) }
    }

    /**
     * Actualiza el estado del permiso. `permanentlyDenied` indica que el usuario eligió "no volver a preguntar".
     */
    fun onPermissionResult(granted: Boolean, permanentlyDenied: Boolean = false) {
        val newState = when {
            granted -> com.gustavogamalielcamaroncuahutencos.vihuelatun.model.PermissionState.GRANTED
            permanentlyDenied -> com.gustavogamalielcamaroncuahutencos.vihuelatun.model.PermissionState.PERMANENTLY_DENIED
            else -> com.gustavogamalielcamaroncuahutencos.vihuelatun.model.PermissionState.DENIED
        }

        _uiState.update { it.copy(permissionState = newState) }

        if (granted) {
            startListening()
        } else {
            stopListening()
        }
    }

    fun selectInstrument(instrument: Instrument) {
        _uiState.update {
            it.copy(
                instrument = instrument,
                selectedStringIndex = 0,
                isSignalPresent = false,
                displayNote = instrument.noteName(0),
                centsOffset = 0f,
                detectedFrequencyHz = 0.0
            )
        }
        smoothedCents = 0f
        lastValidFrequency = 0.0
    }

    fun selectString(index: Int) {
        val instrument = _uiState.value.instrument
        if (index !in instrument.strings.indices) return
        _uiState.update {
            it.copy(
                selectedStringIndex = index,
                displayNote = if (!it.isSignalPresent) {
                    instrument.noteName(index)
                } else {
                    it.displayNote
                }
            )
        }
    }

    fun startListening() {
        if (!_uiState.value.hasAudioPermission) return
        if (_uiState.value.isListening) return
        audioEngine.start()
        _uiState.update { it.copy(isListening = true) }
    }

    fun stopListening() {
        audioEngine.stop()
        smoothedCents = 0f
        lastValidFrequency = 0.0
        _uiState.update {
            it.copy(
                isListening = false,
                isSignalPresent = false,
                centsOffset = 0f,
                detectedFrequencyHz = 0.0,
                displayNote = it.selectedStringIndex?.let { idx ->
                    it.instrument.noteName(idx)
                } ?: "—"
            )
        }
    }

    private fun handlePitch(frequencyHz: Double, amplitude: Double) {
        val state = _uiState.value
        val hasSignal = frequencyHz > 0.0 && amplitude >= 0.01

        if (!hasSignal) {
            if (state.isSignalPresent) {
                _uiState.update {
                    it.copy(
                        isSignalPresent = false,
                        centsOffset = 0f,
                        detectedFrequencyHz = 0.0,
                        displayNote = it.selectedStringIndex?.let { idx ->
                            it.instrument.noteName(idx)
                        } ?: "—"
                    )
                }
                smoothedCents = 0f
            }
            return
        }

        lastValidFrequency = if (lastValidFrequency <= 0.0) {
            frequencyHz
        } else {
            lastValidFrequency * 0.7 + frequencyHz * 0.3
        }

        val stringIndex = state.selectedStringIndex
            ?: PitchMath.closestStringIndex(
                lastValidFrequency,
                state.instrument.baseFrequencies
            )

        val targetHz = state.instrument.targetFrequency(stringIndex)
        val rawCents = PitchMath.centsBetween(lastValidFrequency, targetHz)

        val cents = if (abs(rawCents) > 100f && state.isSignalPresent) {
            smoothedCents * 0.9f + rawCents * 0.1f
        } else {
            smoothedCents * 0.65f + rawCents * 0.35f
        }
        smoothedCents = cents

        val noteLabel = state.instrument.noteName(stringIndex)

        _uiState.update {
            it.copy(
                isSignalPresent = true,
                detectedFrequencyHz = lastValidFrequency,
                displayNote = noteLabel,
                centsOffset = cents.coerceIn(-50f, 50f),
                selectedStringIndex = it.selectedStringIndex ?: stringIndex
            )
        }
    }

    override fun onCleared() {
        audioEngine.stop()
        super.onCleared()
    }
}
