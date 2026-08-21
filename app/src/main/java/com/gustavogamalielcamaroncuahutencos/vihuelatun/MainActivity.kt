package com.gustavogamalielcamaroncuahutencos.vihuelatun

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.gustavogamalielcamaroncuahutencos.vihuelatun.ui.theme.VihuelatunTheme
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.log2
import kotlin.math.roundToInt

// --- Modelos de Datos ---

enum class Instrument(val strings: List<String>, val baseFrequencies: List<Double>) {
    VIHUELA(
        strings = listOf("A3", "D4", "G4", "B3", "E4"),
        baseFrequencies = listOf(220.0, 293.66, 392.0, 246.94, 329.63)
    ),
    GUITARRON(
        strings = listOf("A1", "D2", "G2", "C3", "E3", "A2"),
        baseFrequencies = listOf(55.0, 73.42, 98.0, 130.81, 164.81, 110.0)
    )
}

data class TunerUiState(
    val instrument: Instrument = Instrument.VIHUELA,
    val selectedStringIndex: Int = 0,
    val note: String = "--",
    val status: TuningStatus = TuningStatus.SILENT,
    val centsOffset: Float = 0f
)

enum class TuningStatus { TOO_LOW, TUNED, TOO_HIGH, SILENT }

// --- Motor de Audio ---

class AudioEngine(private val onPitchDetected: (Float) -> Unit) {
    private val sampleRate = 44100
    private val bufferSize = AudioRecord.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT) * 2
    private var audioRecord: AudioRecord? = null
    private var isRunning = false
    private var job: Job? = null

    fun start(scope: CoroutineScope) {
        if (isRunning) return
        try {
            audioRecord = AudioRecord(MediaRecorder.AudioSource.MIC, sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize)
            audioRecord?.startRecording()
            isRunning = true
            job = scope.launch(Dispatchers.Default) {
                val buffer = ShortArray(bufferSize)
                while (isRunning) {
                    val read = audioRecord?.read(buffer, 0, bufferSize) ?: 0
                    if (read > 0) {
                        val pitch = detectPitch(buffer, read)
                        if (pitch > 0) onPitchDetected(pitch)
                    }
                }
            }
        } catch (e: SecurityException) {
            // Manejar falta de permisos si es necesario
        }
    }

    fun stop() {
        isRunning = false
        job?.cancel()
        try {
            audioRecord?.stop()
            audioRecord?.release()
        } catch (e: Exception) {}
        audioRecord = null
    }

    private fun detectPitch(buffer: ShortArray, size: Int): Float {
        // Implementación de YIN simplificada o Auto-correlación
        var maxCorr = 0f
        var bestPeriod = -1
        val minPeriod = sampleRate / 1200 // Max 1200Hz
        val maxPeriod = sampleRate / 40   // Min 40Hz

        // Detección de energía (RMS) para filtrar ruido
        var sumSquares = 0.0
        for (i in 0 until size) sumSquares += buffer[i] * buffer[i]
        val rms = Math.sqrt(sumSquares / size)
        if (rms < 500) return -1f

        for (period in minPeriod..maxPeriod) {
            var diff = 0f
            for (i in 0 until size - period) {
                diff += Math.abs(buffer[i].toInt() - buffer[i + period].toInt())
            }
            if (bestPeriod == -1 || diff < maxCorr) {
                maxCorr = diff
                bestPeriod = period
            }
        }
        return if (bestPeriod > 0) sampleRate.toFloat() / bestPeriod else -1f
    }
}

// --- ViewModel ---

class TunerViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TunerUiState())
    val uiState = _uiState.asStateFlow()

    private val audioEngine = AudioEngine { processPitch(it) }
    private var lastVibrationTime = 0L
    private var lastNote = ""

    private val _hapticTrigger = MutableStateFlow<HapticType?>(null)
    val hapticTrigger = _hapticTrigger.asStateFlow()

    enum class HapticType { TUNED, NEW_NOTE }

    fun startTuning() = audioEngine.start(viewModelScope)
    fun stopTuning() = audioEngine.stop()

    fun setInstrument(instrument: Instrument) {
        _uiState.update { it.copy(instrument = instrument, selectedStringIndex = 0) }
    }

    fun setString(index: Int) {
        _uiState.update { it.copy(selectedStringIndex = index) }
    }

    private fun processPitch(frequency: Float) {
        val state = _uiState.value
        val targetFreq = state.instrument.baseFrequencies[state.selectedStringIndex]
        
        // Cálculo de cents: 1200 * log2(f1/f0)
        val cents = (1200 * log2(frequency / targetFreq)).toFloat()
        
        // Suavizado EMA (Exponential Moving Average) para estabilidad
        val smoothedCents = (state.centsOffset * 0.7f) + (cents * 0.3f)
        
        val status = when {
            Math.abs(smoothedCents) < 5 -> TuningStatus.TUNED
            smoothedCents < 0 -> TuningStatus.TOO_LOW
            else -> TuningStatus.TOO_HIGH
        }

        val noteName = state.instrument.strings[state.selectedStringIndex]

        _uiState.update { 
            it.copy(
                note = noteName,
                centsOffset = smoothedCents.coerceIn(-50f, 50f),
                status = status
            )
        }

        handleHaptics(status, noteName)
    }

    private fun handleHaptics(status: TuningStatus, note: String) {
        val now = System.currentTimeMillis()
        // Feedback al estar afinado (cada 1.5s para no saturar)
        if (status == TuningStatus.TUNED && now - lastVibrationTime > 1500) {
            _hapticTrigger.value = HapticType.TUNED
            lastVibrationTime = now
        }
        // Feedback al cambiar de nota detectada
        if (note != lastNote && note != "--") {
            _hapticTrigger.value = HapticType.NEW_NOTE
            lastNote = note
        }
    }
    
    fun clearHaptic() { _hapticTrigger.value = null }
}

// --- Componentes UI ---

@Composable
fun TunerMainScreen(viewModel: TunerViewModel = viewModel<TunerViewModel>()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val hapticTrigger by viewModel.hapticTrigger.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Efecto de vibración
    LaunchedEffect(hapticTrigger) {
        hapticTrigger?.let { type ->
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            
            if (type == TunerViewModel.HapticType.TUNED) {
                vibrator.vibrate(VibrationEffect.createOneShot(150, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                vibrator.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            }
            viewModel.clearHaptic()
        }
    }

    DisposableEffect(Unit) {
        viewModel.startTuning()
        onDispose { viewModel.stopTuning() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(30.dp)
    ) {
        Text(
            text = "VihuelaTun Pro",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Black
        )

        // 1. Selector de Instrumento
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            Instrument.entries.forEach { inst ->
                val isSelected = uiState.instrument == inst
                Button(
                    onClick = { viewModel.setInstrument(inst) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier.padding(horizontal = 8.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (inst == Instrument.VIHUELA) "Vihuela" else "Guitarrón", fontWeight = FontWeight.Bold)
                }
            }
        }

        // 2. Selector de Cuerda
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Selecciona la cuerda:", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                uiState.instrument.strings.forEachIndexed { index, name ->
                    val isSelected = uiState.selectedStringIndex == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(45.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { viewModel.setString(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            name,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Visualizador Circular
        NoteDisplay(uiState.note, uiState.status)

        // 4. Barra de Precisión
        TuningPrecisionBar(uiState.centsOffset, uiState.status)
        
        Spacer(modifier = Modifier.weight(1f))
    }
}

@Composable
fun NoteDisplay(note: String, status: TuningStatus) {
    val borderColor by animateColorAsState(
        when (status) {
            TuningStatus.TUNED -> Color(0xFF4CAF50)
            TuningStatus.SILENT -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
            else -> Color(0xFFFF9800)
        }, label = "color"
    )
    
    Box(
        modifier = Modifier
            .size(240.dp)
            .border(10.dp, borderColor, CircleShape)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = note, fontSize = 90.sp, fontWeight = FontWeight.Black)
            Text(
                text = when(status) {
                    TuningStatus.TUNED -> "PERFECTO"
                    TuningStatus.TOO_LOW -> "BAJO"
                    TuningStatus.TOO_HIGH -> "ALTO"
                    TuningStatus.SILENT -> "TOCA"
                },
                color = borderColor,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 2.sp
            )
        }
    }
}

@Composable
fun TuningPrecisionBar(offset: Float, status: TuningStatus) {
    val animatedOffset by animateFloatAsState(targetValue = offset, label = "offset")
    
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(16.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            if (status != TuningStatus.SILENT) {
                Box(
                    modifier = Modifier
                        .offset(x = (animatedOffset * 3.5).dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(if (status == TuningStatus.TUNED) Color(0xFF4CAF50) else Color(0xFFFF9800))
                        .border(3.dp, Color.White, CircleShape)
                )
            }
            // Línea central
            Box(modifier = Modifier.fillMaxHeight().width(2.dp).background(Color.White.copy(alpha = 0.5f)))
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VihuelatunTheme(darkTheme = true) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    TunerMainScreen()
                }
            }
        }
    }
}
