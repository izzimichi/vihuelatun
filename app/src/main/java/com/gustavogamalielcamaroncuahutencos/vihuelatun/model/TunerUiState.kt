package com.gustavogamalielcamaroncuahutencos.vihuelatun.model

/**
 * Estado inmutable de la pantalla del afinador.
 */
data class TunerUiState(
    val instrument: Instrument = Instrument.VIHUELA,
    /** Índice de cuerda seleccionada, o null para detección automática. */
    val selectedStringIndex: Int? = 0,
    val detectedFrequencyHz: Double = 0.0,
    val displayNote: String = "—",
    val centsOffset: Float = 0f,
    val isSignalPresent: Boolean = false,
    val isListening: Boolean = false,
    val permissionState: PermissionState = PermissionState.UNKNOWN,
    /** Marca si ya se ha mostrado la solicitud de permiso al usuario. */
    val permissionRequested: Boolean = false
) {
    val isInTune: Boolean
        get() = isSignalPresent && kotlin.math.abs(centsOffset) <= IN_TUNE_CENTS

    val tuningDirection: TuningDirection
        get() = when {
            !isSignalPresent -> TuningDirection.NONE
            centsOffset < -IN_TUNE_CENTS -> TuningDirection.FLAT
            centsOffset > IN_TUNE_CENTS -> TuningDirection.SHARP
            else -> TuningDirection.IN_TUNE
        }

    val hasAudioPermission: Boolean get() = permissionState == PermissionState.GRANTED

    companion object {
        const val IN_TUNE_CENTS = 5f
    }
}

enum class TuningDirection {
    NONE,
    FLAT,
    IN_TUNE,
    SHARP
}

enum class PermissionState {
    UNKNOWN,
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED
}
