package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.Instrument
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.ChipIdle
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.ChipSelected
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkPrimary

@Composable
fun StringSelector(
    instrument: Instrument,
    selectedIndex: Int?,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 0.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        instrument.strings.forEachIndexed { index, note ->
            val selected = selectedIndex == index
            val bg = if (selected) ChipSelected else ChipIdle
            val fg = if (selected) androidx.compose.ui.graphics.Color.White else InkPrimary

            val scale by animateFloatAsState(targetValue = if (selected) 1.03f else 1.0f)

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(bg)
                    .then(if (selected) Modifier.border(2.dp, ChipSelected, RoundedCornerShape(24.dp)) else Modifier)
                    .clickable(onClick = { onSelected(index) })
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = note,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                    color = fg
                )
            }
        }
    }
}
