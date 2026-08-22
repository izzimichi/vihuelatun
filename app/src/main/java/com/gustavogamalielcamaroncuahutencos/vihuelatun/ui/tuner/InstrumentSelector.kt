package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.Instrument
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.ChipIdle
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.ChipSelected
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkPrimary

@Composable
fun InstrumentSelector(
    selected: Instrument,
    onSelected: (Instrument) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(36.dp))
            .clip(RoundedCornerShape(36.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp)
    ) {
        Instrument.entries.forEach { instrument ->
            val isSelected = instrument == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) ChipSelected else ChipIdle,
                animationSpec = tween(240)
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) androidx.compose.ui.graphics.Color.White else InkPrimary,
                animationSpec = tween(240)
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(bg)
                    .clickable(onClick = { onSelected(instrument) })
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(instrument.displayNameRes),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = fg
                )
            }
        }
    }
}
