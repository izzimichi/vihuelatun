package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.InfiniteTransition
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberInfiniteTransition
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustavogamalielcamaroncuahutencos.vihuelatun.R
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.TuningDirection
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkMuted
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkPrimary

/**
 * Composable separado para el gran círculo de nota.
 * Añade animación de éxito cuando `direction == IN_TUNE` y estado "silencio" amigable.
 */
@Composable
fun NoteCircle(
    note: String,
    cents: Float,
    isSignalPresent: Boolean,
    direction: TuningDirection,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isTuned = direction == TuningDirection.IN_TUNE && isSignalPresent

    val animatedAccent by animateColorAsState(
        targetValue = if (isTuned) com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandGreen else accent,
        animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing)
    )

    val scale by animateFloatAsState(targetValue = if (isTuned) 1.06f else 1.0f, animationSpec = tween(300))

    // pulso sutil en tuned usando infinite transition
    val pulse = rememberInfiniteTransition()
    val pulseAlpha by pulse.animateFloat(
        initialValue = if (isTuned) 0.18f else 0f,
        targetValue = if (isTuned) 0.32f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        )
    )

    // partículas sutiles alrededor cuando está afinado
    val particleAlpha by pulse.animateFloat(
        initialValue = if (isTuned) 0.0f else 0f,
        targetValue = if (isTuned) 1.0f else 0f,
        animationSpec = infiniteRepeatable(animation = tween(900))
    )

    Box(
        modifier = modifier
            .size((320 * scale).dp)
            .shadow(
                elevation = if (isTuned) 22.dp else 10.dp,
                shape = CircleShape,
                ambientColor = animatedAccent.copy(alpha = 0.26f),
                spotColor = animatedAccent.copy(alpha = 0.36f)
            )
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(width = 12.dp, color = animatedAccent, shape = CircleShape),
        contentAlignment = Alignment.Center
    ) {
        // glow layer when tuned
        if (isTuned) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(pulseAlpha)
                    .clip(CircleShape)
                    .background(animatedAccent)
            )

            // simple particle cluster: small translucent dots
            if (particleAlpha > 0.01f) {
                val dotColor = animatedAccent.copy(alpha = 0.85f * particleAlpha)
                Box(modifier = Modifier
                    .size(16.dp)
                    .align(Alignment.TopStart)
                    .padding(start = 34.dp, top = 24.dp)
                    .clip(CircleShape)
                    .background(dotColor))

                Box(modifier = Modifier
                    .size(10.dp)
                    .align(Alignment.BottomEnd)
                    .padding(end = 36.dp, bottom = 28.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.6f)))
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (!isSignalPresent) {
                // Friendly empty state inside the circle
                Text(
                    text = stringResource(R.string.play_a_string),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium),
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
            } else {
                Text(
                    text = note,
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 92.sp, fontWeight = FontWeight.ExtraBold),
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )

                if (isSignalPresent) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (cents > 0) "+${cents.toInt()} ¢" else "${cents.toInt()} ¢",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = animatedAccent
                    )
                }
            }
        }
    }
}
