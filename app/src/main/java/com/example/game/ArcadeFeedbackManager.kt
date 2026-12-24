package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class ArcadeFeedbackManager(context: Context) {
    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var hapticsEnabled: Boolean = true

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    private val paddleTone = synthesizeTone(240f, 340f, 0.055f, 0.35f)
    private val laserTone = synthesizeTone(1180f, 420f, 0.07f, 0.25f)
    private val powerUpTone = synthesizeArpeggio(floatArrayOf(523f, 659f, 784f, 1046f), 0.055f, 0.32f)
    private val bombTone = synthesizeNoiseBurst(0.18f, 0.48f)
    private val bossHitTone = synthesizeTone(190f, 95f, 0.09f, 0.42f)
    private val loseLifeTone = synthesizeTone(320f, 110f, 0.24f, 0.4f)
    private val stageClearTone = synthesizeArpeggio(floatArrayOf(523f, 659f, 784f, 988f, 1175f), 0.07f, 0.35f)

    private val brickPitches = floatArrayOf(440f, 494f, 554f, 659f, 740f, 880f, 988f, 1109f)
    private val brickTones = brickPitches.map { freq ->
        synthesizeTone(freq, freq * 1.12f, 0.065f, 0.28f)
    }

    fun onPaddleHit() {
        playSamples(paddleTone)
        vibrate(14L, 65)
    }

    fun onBrickHit(combo: Int, destroyed: Boolean) {
        val idx = combo.coerceIn(0, brickTones.lastIndex)
        playSamples(brickTones[idx])
        vibrate(if (destroyed) 18L else 10L, if (destroyed) 90 else 50)
    }

    fun onBombExplode() {
        playSamples(bombTone)
        vibrate(55L, 210)
    }

    fun onLaserFire() {
        playSamples(laserTone)
    }

    fun onPowerUp() {
        playSamples(powerUpTone)
        vibrate(28L, 140)
    }

    fun onBossHit(defeated: Boolean) {
        if (defeated) {
            playSamples(bombTone)
            playSamples(stageClearTone)
            vibrate(95L, 255)
        } else {
            playSamples(bossHitTone)
            vibrate(32L, 165)
        }
    }

    fun onLifeLost() {
        playSamples(loseLifeTone)
        vibrate(75L, 220)
    }

    fun onStageClear() {
        playSamples(stageClearTone)
        vibrate(45L, 160)
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(
                    VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255))
                )
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Ignore hardware vibration failures
        }
    }

    private fun playSamples(pcm: ShortArray) {
        if (!soundEnabled) return
        scope.launch {
            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = ((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 40L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Swallow transient audio errors on constrained devices
            }
        }
    }

    private fun synthesizeTone(startFreq: Float, endFreq: Float, durationSec: Float, volume: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp((-t * 4.5).toDouble()).toFloat() * (1f - t * 0.1f)
            val sample = sin(phase) * env * volume
            buffer[i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return buffer
    }

    private fun synthesizeArpeggio(freqs: FloatArray, noteSec: Float, volume: Float): ShortArray {
        val perNote = (sampleRate * noteSec).toInt()
        val buffer = ShortArray(perNote * freqs.size)
        var phase = 0.0
        freqs.forEachIndexed { idx, freq ->
            for (i in 0 until perNote) {
                val t = i.toFloat() / perNote
                phase += 2.0 * PI * freq / sampleRate
                val env = exp((-t * 3.0).toDouble()).toFloat()
                val sample = sin(phase) * env * volume
                buffer[idx * perNote + i] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
        }
        return buffer
    }

    private fun synthesizeNoiseBurst(durationSec: Float, volume: Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val buffer = ShortArray(count)
        var seed = 1337
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            seed = seed * 1103515245 + 12345
            val noise = ((seed shr 16) and 0x7FFF) / 16384f - 1f
            val freq = 140f - 95f * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp((-t * 4.2).toDouble()).toFloat()
            val sample = (noise * 0.52f + sin(phase).toFloat() * 0.48f) * env * volume
            buffer[i] = (sample * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buffer
    }
}
