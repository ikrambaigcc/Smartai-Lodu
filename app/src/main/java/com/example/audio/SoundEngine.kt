package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure PCM synthesized sound effects + volume scaling + haptics +
 * optional zero-permission Android TextToSpeech dice callout (1–6 / Double Dice).
 */
class SoundEngine(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 22050

    var soundEnabled: Boolean = true
    var hapticsEnabled: Boolean = true
    var voiceCalloutEnabled: Boolean = false
    var volume: Float = 0.85f

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false

    fun speakDiceRoll(diceValues: List<Int>, isUrdu: Boolean = false) {
        if (!voiceCalloutEnabled || diceValues.isEmpty()) return
        runCatching {
            if (tts == null) {
                tts = TextToSpeech(appContext) { status ->
                    ttsReady = status == TextToSpeech.SUCCESS
                    if (ttsReady) {
                        tts?.language = if (isUrdu) Locale("ur", "PK") else Locale.US
                        speakInternal(diceValues)
                    }
                }
            } else if (ttsReady) {
                tts?.language = if (isUrdu) Locale("ur", "PK") else Locale.US
                speakInternal(diceValues)
            }
        }
    }

    private fun speakInternal(diceValues: List<Int>) {
        val text = if (diceValues.size == 2) {
            val d1 = diceValues[0]
            val d2 = diceValues[1]
            if (d1 == d2) "Double $d1" else "$d1 and $d2"
        } else {
            diceValues.first().toString()
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "ludo_dice_callout")
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
            ttsReady = false
        }
    }

    fun playClick() {
        hapticLight()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(listOf(ToneStep(620.0, 45, 0.22f, decay = true)))
    }

    fun playDiceRoll() {
        hapticMedium()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(280.0, 38, 0.16f, decay = true),
                ToneStep(350.0, 36, 0.18f, decay = true),
                ToneStep(420.0, 36, 0.20f, decay = true),
                ToneStep(500.0, 44, 0.22f, decay = true),
                ToneStep(640.0, 65, 0.26f, decay = true)
            )
        )
    }

    fun playDiceLandPop() {
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(listOf(ToneStep(840.0, 55, 0.20f, decay = true)))
    }

    fun playTokenMove() {
        hapticLight()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(520.0, 50, 0.22f, decay = true),
                ToneStep(720.0, 60, 0.18f, decay = true)
            )
        )
    }

    fun playSafeChime() {
        hapticLight()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(659.25, 80, 0.22f, decay = true),
                ToneStep(987.77, 130, 0.24f, decay = true)
            )
        )
    }

    fun playCapture() {
        hapticStrong()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(440.0, 55, 0.28f, decay = true),
                ToneStep(330.0, 55, 0.28f, decay = true),
                ToneStep(880.0, 140, 0.30f, decay = true)
            )
        )
    }

    fun playHomeEntry() {
        hapticMedium()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(523.25, 85, 0.24f, decay = true),
                ToneStep(659.25, 85, 0.25f, decay = true),
                ToneStep(783.99, 95, 0.26f, decay = true),
                ToneStep(1046.5, 220, 0.28f, decay = true)
            )
        )
    }

    fun playPenaltyBuzz() {
        hapticStrong()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(210.0, 130, 0.25f, decay = true),
                ToneStep(165.0, 180, 0.26f, decay = true)
            )
        )
    }

    fun playWinFanfare() {
        hapticStrong()
        if (!soundEnabled || volume <= 0.01f) return
        playToneSequence(
            listOf(
                ToneStep(523.25, 110, 0.26f, decay = true),
                ToneStep(659.25, 110, 0.26f, decay = true),
                ToneStep(783.99, 110, 0.28f, decay = true),
                ToneStep(1046.5, 240, 0.30f, decay = true),
                ToneStep(783.99, 90, 0.22f, decay = true),
                ToneStep(1046.5, 360, 0.32f, decay = true)
            )
        )
    }

    private data class ToneStep(
        val freqHz: Double,
        val durationMs: Int,
        val amplitude: Float,
        val decay: Boolean
    )

    private fun playToneSequence(steps: List<ToneStep>) {
        val volScale = volume.coerceIn(0f, 1f)
        scope.launch {
            runCatching {
                val totalSamples = steps.sumOf { (sampleRate * it.durationMs) / 1000 }
                if (totalSamples <= 0) return@launch
                val pcm = ShortArray(totalSamples)
                var cursor = 0
                for (step in steps) {
                    val count = (sampleRate * step.durationMs) / 1000
                    for (i in 0 until count) {
                        val t = i.toDouble() / sampleRate
                        val progress = i.toDouble() / count.coerceAtLeast(1)
                        val envelope = if (step.decay) {
                            val attack = (i / 60.0).coerceAtMost(1.0)
                            attack * exp(-progress * 3.4)
                        } else 1.0
                        val wave = sin(2.0 * PI * step.freqHz * t) +
                            0.25 * sin(4.0 * PI * step.freqHz * t)
                        val sample = (wave * envelope * step.amplitude * volScale * Short.MAX_VALUE)
                            .toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        if (cursor < pcm.size) {
                            pcm[cursor++] = sample.toShort()
                        }
                    }
                }
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(pcm.size * 2)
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
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val totalMs = steps.sumOf { it.durationMs }.toLong() + 120L
                Thread.sleep(totalMs)
                track.release()
            }
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!hapticsEnabled) return
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
            }
        }
    }

    private fun hapticLight() = vibrate(18L, 70)
    private fun hapticMedium() = vibrate(32L, 140)
    private fun hapticStrong() = vibrate(58L, 220)
}
