package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.gustavogamalielcamaroncuahutencos.vihuelatun.R
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandGreen
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandOrange

@Composable
fun EnhancedPermissionCard(
    onRequestPermission: () -> Unit,
    icon: ImageVector,
    title: String = stringResource(R.string.permission_needed),
    description: String = stringResource(R.string.permission_desc),
    showSettingsButton: Boolean = false,
    onOpenSettings: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(imageVector = icon, contentDescription = null, tint = BrandOrange, modifier = Modifier.height(32.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        }

        Text(text = description, style = MaterialTheme.typography.bodyMedium)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onRequestPermission,
                colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
                modifier = Modifier.weight(1f)
            ) {
                Text(text = stringResource(R.string.grant_permission), color = MaterialTheme.colorScheme.onPrimary)
            }

            if (showSettingsButton && onOpenSettings != null) {
                androidx.compose.material3.OutlinedButton(
                    onClick = { onOpenSettings() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(text = stringResource(R.string.open_settings))
                }
            }
        }
    }
}
