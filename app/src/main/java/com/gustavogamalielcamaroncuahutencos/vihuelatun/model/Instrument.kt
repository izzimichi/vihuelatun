package com.gustavogamalielcamaroncuahutencos.vihuelatun.model

import com.gustavogamalielcamaroncuahutencos.vihuelatun.R

/**
 * Instrumentos mariachi soportados y sus afinaciones de referencia.
 *
 * Vihuela (5 cuerdas): A3 D4 G4 B3 E4
 * Guitarrón (6 cuerdas): A1 D2 G2 C3 E3 A2
 */
enum class Instrument(
    val displayName: String,
    val displayNameRes: Int,
    val strings: List<String>,
    val baseFrequencies: List<Double>
) {
    VIHUELA(
        displayName = "Vihuela",
        displayNameRes = R.string.instrument_vihuela,
        strings = listOf("A3", "D4", "G4", "B3", "E4"),
        baseFrequencies = listOf(220.0, 293.66, 392.0, 246.94, 329.63)
    ),
    GUITARRON(
        displayName = "Guitarrón",
        displayNameRes = R.string.instrument_guitarron,
        strings = listOf("A1", "D2", "G2", "C3", "E3", "A2"),
        baseFrequencies = listOf(55.0, 73.42, 98.0, 130.81, 164.81, 110.0)
    );

    val stringCount: Int get() = strings.size

    fun targetFrequency(stringIndex: Int): Double = baseFrequencies[stringIndex]

    fun noteName(stringIndex: Int): String = strings[stringIndex]
}
