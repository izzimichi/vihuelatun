package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandGreen
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandOrange
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandRed
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.CircleRing

/**
 * CentsBar con zonas de color: izquierda rojo->naranja, centro verde, derecha naranja->rojo.
 * Muestra una aguja/indicador animado.
 */
@Composable
fun CentsBar(
    cents: Float,
    isSignalPresent: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val needlePosition by animateFloatAsState(
        targetValue = if (isSignalPresent) {
            ((cents + 50f) / 100f).coerceIn(0f, 1f)
        } else {
            0.5f
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        )
    )

    Column(modifier = modifier.fillMaxWidth()) {
        // color zones
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .clip(RoundedCornerShape(50))
        ) {
            // left red (18%), left orange (32%), center green (32%), right orange (12%), right red (6%)
            Box(modifier = Modifier.weight(0.18f).fillMaxWidth().background(BrandRed))
            Box(modifier = Modifier.weight(0.32f).fillMaxWidth().background(BrandOrange))
            Box(modifier = Modifier.weight(0.32f).fillMaxWidth().background(BrandGreen))
            Box(modifier = Modifier.weight(0.12f).fillMaxWidth().background(BrandOrange))
            Box(modifier = Modifier.weight(0.06f).fillMaxWidth().background(BrandRed))
        }

        // overlay track with needle
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(18.dp)
                .padding(top = 6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(needlePosition.coerceAtLeast(0.001f))
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(18.dp)
                        .shadow(6.dp, RoundedCornerShape(50))
                        .clip(RoundedCornerShape(50))
                        .background(if (isSignalPresent) accent else CircleRing)
                )
            }
        }
    }
}
