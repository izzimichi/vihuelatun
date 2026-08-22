package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Tokens específicos para la UI del afinador.
 */
data class TunerColors(
    val success: Color,
    val warning: Color,
    val danger: Color,
    val ring: Color
)

val LocalTunerColors = staticCompositionLocalOf {
    TunerColors(
        success = BrandGreen,
        warning = BrandOrange,
        danger = BrandRed,
        ring = CircleRing
    )
}

@Composable
fun TunerTheme(content: @Composable () -> Unit) {
    // Reuse the app-level theme but provide tuner-specific tokens.
    VihuelatunTheme {
        androidx.compose.runtime.CompositionLocalProvider(LocalTunerColors provides TunerColors(
            success = BrandGreen,
            warning = BrandOrange,
            danger = BrandRed,
            ring = CircleRing
        )) {
            content()
        }
    }
}
