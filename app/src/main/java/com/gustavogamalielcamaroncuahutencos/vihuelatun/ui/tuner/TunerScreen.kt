package com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.tuner

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.scale
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gustavogamalielcamaroncuahutencos.vihuelatun.R
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.Instrument
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.TunerUiState
import com.gustavogamalielcamaroncuahutencos.vihuelatun.model.TuningDirection
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandBlue
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandGreen
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandOrange
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.BrandRed
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.ChipIdle
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.ChipSelected
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.CircleRing
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkMuted
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkPrimary
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.InkSecondary
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.SurfaceWhite
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.TrackIdle
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun TunerRoute(
    viewModel: TunerViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val activity = context as? android.app.Activity
        val showRationale = activity?.let {
            androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(
                it,
                Manifest.permission.RECORD_AUDIO
            )
        } ?: true

        val permanentlyDenied = !showRationale && state.permissionRequested && !granted
        viewModel.onPermissionResult(granted, permanentlyDenied)
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.onPermissionResult(true)
        } else {
            viewModel.markPermissionRequested()
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.startListening()
                Lifecycle.Event.ON_PAUSE -> viewModel.stopListening()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.stopListening()
        }
    }

    TunerScreen(
        state = state,
        onInstrumentSelected = viewModel::selectInstrument,
        onStringSelected = viewModel::selectString,
        onRequestPermission = {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    )
}

@Composable
fun TunerScreen(
    state: TunerUiState,
    onInstrumentSelected: (Instrument) -> Unit,
    onStringSelected: (Int) -> Unit,
    onRequestPermission: () -> Unit
) {
    val accent = tuningAccentColor(state)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineLarge,
            color = InkPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(R.string.hero_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = InkSecondary
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Top status: instrument + selected string
        TopStatus(instrument = state.instrument, selectedStringIndex = state.selectedStringIndex)

        Spacer(modifier = Modifier.height(12.dp))

        InstrumentSelector(
            selected = state.instrument,
            onSelected = onInstrumentSelected
        )

        Spacer(modifier = Modifier.height(36.dp))

        NoteCircle(
            note = state.displayNote,
            cents = state.centsOffset,
            isSignalPresent = state.isSignalPresent,
            direction = state.tuningDirection,
            accent = accent
        )

        Spacer(modifier = Modifier.height(28.dp))

        CentsBar(
            cents = state.centsOffset,
            isSignalPresent = state.isSignalPresent,
            accent = accent
        )

        Spacer(modifier = Modifier.height(12.dp))

        StatusLabel(state = state, accent = accent)

        Spacer(modifier = Modifier.height(32.dp))

        StringSelector(
            instrument = state.instrument,
            selectedIndex = state.selectedStringIndex,
            onSelected = onStringSelected
        )

        Spacer(modifier = Modifier.height(28.dp))

        if (!state.hasAudioPermission) {
            EnhancedPermissionCard(
                onRequestPermission = {
                    viewModel.markPermissionRequested()
                    permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                icon = Icons.Rounded.MicOff,
                showSettingsButton = state.permissionState == com.gustavogamalielcamaroncuahutencos.vihuelatun.model.PermissionState.PERMANENTLY_DENIED,
                onOpenSettings = {
                    // Open app settings
                    try {
                        val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = android.net.Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        // ignore
                    }
                }
            )
        } else {
            ListeningBadge(isListening = state.isListening)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}


@Composable
private fun StatusLabel(state: TunerUiState, accent: Color) {
    val text = when {
        !state.hasAudioPermission -> stringResource(R.string.permission_needed)
        !state.isSignalPresent -> stringResource(R.string.play_a_string)
        state.tuningDirection == TuningDirection.IN_TUNE -> stringResource(R.string.in_tune)
        state.tuningDirection == TuningDirection.FLAT -> stringResource(R.string.too_low)
        state.tuningDirection == TuningDirection.SHARP -> stringResource(R.string.too_high)
        else -> stringResource(R.string.play_a_string)
    }

    val color = when {
        !state.isSignalPresent -> InkSecondary
        else -> accent
    }

    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = color,
        textAlign = TextAlign.Center
    )
}



@Composable
private fun ListeningBadge(isListening: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isListening) BrandGreen.copy(alpha = 0.12f) else ChipIdle)
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = if (isListening) Icons.Rounded.Mic else Icons.Rounded.MicOff,
            contentDescription = null,
            tint = if (isListening) BrandGreen else InkMuted,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = if (isListening) {
                stringResource(R.string.listening)
            } else {
                stringResource(R.string.play_a_string)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = if (isListening) BrandGreen else InkMuted
        )
    }
}

@Composable
private fun PermissionCard(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .background(SurfaceWhite)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Rounded.MicOff,
            contentDescription = null,
            tint = BrandOrange,
            modifier = Modifier.size(32.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.permission_needed),
            style = MaterialTheme.typography.bodyLarge,
            color = InkPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onRequestPermission,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandGreen),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
        ) {
            Text(
                text = stringResource(R.string.grant_permission),
                style = MaterialTheme.typography.labelLarge,
                color = SurfaceWhite
            )
        }
    }
}

private fun tuningAccentColor(state: TunerUiState): Color {
    if (!state.isSignalPresent) return CircleRing
    val absCents = abs(state.centsOffset)
    return when {
        absCents <= TunerUiState.IN_TUNE_CENTS -> BrandGreen
        absCents <= 15f -> BrandBlue
        absCents <= 30f -> BrandOrange
        else -> BrandRed
    }
}
