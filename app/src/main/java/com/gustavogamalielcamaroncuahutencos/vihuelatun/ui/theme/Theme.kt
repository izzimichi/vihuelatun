package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = BrandGreen,
    onPrimary = SurfaceWhite,
    primaryContainer = BrandGreen.copy(alpha = 0.15f),
    onPrimaryContainer = BrandGreenDark,
    secondary = BrandGold,
    onSecondary = InkPrimary,
    tertiary = BrandBlue,
    background = CreamBackground,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = ChipIdle,
    onSurfaceVariant = InkSecondary,
    outline = CircleRing,
    error = BrandRed
)

private val DarkColorScheme = darkColorScheme(
    primary = BrandGreen,
    onPrimary = InkPrimary,
    primaryContainer = BrandGreenDark,
    onPrimaryContainer = SurfaceWhite,
    secondary = BrandGold,
    onSecondary = InkPrimary,
    tertiary = BrandBlue,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = InkMuted,
    outline = InkSecondary,
    error = BrandRed
)

@Composable
fun VihuelatunTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Marca fija: no usamos dynamic color del sistema.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
