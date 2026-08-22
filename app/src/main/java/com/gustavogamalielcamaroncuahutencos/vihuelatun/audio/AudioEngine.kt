package com.gustavogamalielcamaroncuahutencos.vihuelatun.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Process
import kotlin.math.sqrt

/**
 * Motor de captura de audio y detección de tono por autocorrelación.
 *
 * Optimizado para el rango del guitarrón (~55 Hz) hasta la vihuela (~400 Hz).
 */
class AudioEngine(
    private val onPitchDetected: (frequencyHz: Double, amplitude: Double) -> Unit
) {
    @Volatile
    private var isRunning = false

    private var audioThread: Thread? = null
    private var audioRecord: AudioRecord? = null

    @Synchronized
    fun start() {
        if (isRunning) return
        isRunning = true
        if (audioThread?.isAlive == true) return
        audioThread = Thread(::runLoop, "vihuelatun-audio").also {
            it.isDaemon = true
            it.priority = Thread.MAX_PRIORITY
            it.start()
        }
    }

    @Synchronized
    fun stop() {
        if (!isRunning && audioThread == null && audioRecord == null) return
        isRunning = false
        try {
            audioThread?.interrupt()
            audioThread?.join(500)
        } catch (ex: InterruptedException) {
            Thread.currentThread().interrupt()
        } finally {
            audioThread = null
            releaseRecorder()
        }
    }

    @SuppressLint("MissingPermission")
    private fun runLoop() {
        Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)

        val minBuffer = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer == AudioRecord.ERROR || minBuffer == AudioRecord.ERROR_BAD_VALUE) {
            isRunning = false
            return
        }

        val bufferSize = maxOf(minBuffer, ANALYSIS_SIZE * 2)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        } catch (se: SecurityException) {
            isRunning = false
            return
        } catch (ex: Exception) {
            // failed to create recorder for other reasons
            isRunning = false
            return
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            isRunning = false
            return
        }

        audioRecord = recorder
        val pcm = ShortArray(ANALYSIS_SIZE)
        val samples = DoubleArray(ANALYSIS_SIZE)

        try {
            recorder.startRecording()
            while (isRunning && !Thread.currentThread().isInterrupted) {
                val read = recorder.read(pcm, 0, ANALYSIS_SIZE)
                if (read < ANALYSIS_SIZE) continue

                var sumSquares = 0.0
                for (i in 0 until ANALYSIS_SIZE) {
                    val value = pcm[i] / 32768.0
                    samples[i] = value
                    sumSquares += value * value
                }
                val rms = sqrt(sumSquares / ANALYSIS_SIZE)

                if (rms < AMPLITUDE_THRESHOLD) {
                    onPitchDetected(0.0, rms)
                    continue
                }

                val frequency = detectPitchAutocorrelation(samples, SAMPLE_RATE)
                onPitchDetected(frequency, rms)
            }
        } catch (ise: IllegalStateException) {
            // Recorder stopped or in invalid state.
        } catch (ex: InterruptedException) {
            // Thread interrupted: normal shutdown path.
            Thread.currentThread().interrupt()
        } catch (ex: Exception) {
            // Unexpected exception in audio thread: swallow to avoid crash.
        } finally {
            try {
                if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    recorder.stop()
                }
            } catch (ignored: IllegalStateException) {
                // ignore
            }
            try {
                recorder.release()
            } catch (ignored: Exception) {
                // ignore
            }
            if (audioRecord === recorder) {
                audioRecord = null
            }
        }
    }

    private fun releaseRecorder() {
        val recorder = audioRecord ?: return
        audioRecord = null
        try {
            if (recorder.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                recorder.stop()
            }
        } catch (_: IllegalStateException) {
            // ignore
        }
        try {
            recorder.release()
        } catch (_: Exception) {
            // ignore
        }
    }

    /**
     * Autocorrelación normalizada con interpolación parabólica del pico.
     * Rango útil ~50 Hz – 1000 Hz (mariachi).
     */
    private fun detectPitchAutocorrelation(samples: DoubleArray, sampleRate: Int): Double {
        val n = samples.size
        val minLag = sampleRate / MAX_FREQUENCY_HZ
        val maxLag = sampleRate / MIN_FREQUENCY_HZ
        if (maxLag >= n || minLag < 1) return 0.0

        // Quitar DC
        var mean = 0.0
        for (s in samples) mean += s
        mean /= n
        for (i in 0 until n) {
            samples[i] -= mean
        }

        var bestLag = -1
        var bestCorr = 0.0

        // Autocorrelación en r0 para normalizar
        var r0 = 0.0
        for (s in samples) r0 += s * s
        if (r0 < 1e-12) return 0.0

        for (lag in minLag..maxLag) {
            var corr = 0.0
            val limit = n - lag
            for (i in 0 until limit) {
                corr += samples[i] * samples[i + lag]
            }
            corr /= r0
            if (corr > bestCorr) {
                bestCorr = corr
                bestLag = lag
            }
        }

        if (bestLag < 0 || bestCorr < CORRELATION_THRESHOLD) return 0.0

        // Interpolación parabólica alrededor del mejor lag
        val refinedLag = refineLag(samples, bestLag, r0).coerceAtLeast(1.0)
        val frequency = sampleRate / refinedLag

        return if (frequency in MIN_FREQUENCY_HZ.toDouble()..MAX_FREQUENCY_HZ.toDouble()) {
            frequency
        } else {
            0.0
        }
    }

    private fun refineLag(samples: DoubleArray, lag: Int, r0: Double): Double {
        fun corrAt(l: Int): Double {
            if (l <= 0 || l >= samples.size) return 0.0
            var corr = 0.0
            val limit = samples.size - l
            for (i in 0 until limit) {
                corr += samples[i] * samples[i + l]
            }
            return corr / r0
        }

        val y0 = corrAt(lag - 1)
        val y1 = corrAt(lag)
        val y2 = corrAt(lag + 1)
        val denom = 2.0 * (2.0 * y1 - y0 - y2)
        if (kotlin.math.abs(denom) < 1e-12) return lag.toDouble()
        val delta = (y0 - y2) / denom
        return lag + delta.coerceIn(-1.0, 1.0)
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
        /** Ventana grande para resolver ~55 Hz del guitarrón con estabilidad. */
        private const val ANALYSIS_SIZE = 8192
        private const val MIN_FREQUENCY_HZ = 50
        private const val MAX_FREQUENCY_HZ = 1000
        private const val AMPLITUDE_THRESHOLD = 0.01
        private const val CORRELATION_THRESHOLD = 0.35
    }
}
