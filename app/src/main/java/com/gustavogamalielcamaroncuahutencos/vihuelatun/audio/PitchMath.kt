package com.gustavogamalielcamaroncuahutencos.vihuelatun.audio

import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Utilidades de afinación: conversión frecuencia ↔ nota y cents.
 */
object PitchMath {

    private val NOTE_NAMES = arrayOf(
        "C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B"
    )

    /** Cents de [frequency] respecto a [targetFrequency]. */
    fun centsBetween(frequency: Double, targetFrequency: Double): Float {
        if (frequency <= 0.0 || targetFrequency <= 0.0) return 0f
        return (1200.0 * log2(frequency / targetFrequency)).toFloat()
    }

    /** Nombre de nota más cercana (ej. "A4") a partir de frecuencia en Hz. */
    fun frequencyToNoteName(frequency: Double): String {
        if (frequency <= 0.0) return "—"
        val midi = frequencyToMidi(frequency)
        val rounded = midi.roundToInt().coerceIn(0, 127)
        val name = NOTE_NAMES[rounded % 12]
        val octave = (rounded / 12) - 1
        return "$name$octave"
    }

    /** Frecuencia de referencia A4 = 440 Hz → MIDI note. */
    fun frequencyToMidi(frequency: Double): Double {
        return 69.0 + 12.0 * log2(frequency / 440.0)
    }

    fun midiToFrequency(midi: Double): Double {
        return 440.0 * 2.0.pow((midi - 69.0) / 12.0)
    }

    /**
     * Encuentra el índice de cuerda del instrumento cuya frecuencia base
     * está más cerca de [frequency] (comparando en espacio logarítmico).
     */
    fun closestStringIndex(frequency: Double, baseFrequencies: List<Double>): Int {
        if (frequency <= 0.0 || baseFrequencies.isEmpty()) return 0
        var bestIndex = 0
        var bestDistance = Double.MAX_VALUE
        baseFrequencies.forEachIndexed { index, target ->
            val distance = abs(ln(frequency / target))
            if (distance < bestDistance) {
                bestDistance = distance
                bestIndex = index
            }
        }
        return bestIndex
    }
}
