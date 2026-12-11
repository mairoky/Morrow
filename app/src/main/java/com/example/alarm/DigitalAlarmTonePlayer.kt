package com.example.alarm

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.model.WakeAudioMode
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Pure offline 16-bit PCM tone synthesizer for Morrow's digital and chime alarm sounds.
 * Provides looping alarm playback (USAGE_ALARM) and brief in-app previews (USAGE_MEDIA).
 */
class DigitalAlarmTonePlayer {
    private var track: AudioTrack? = null

    fun startLooping(mode: WakeAudioMode, initialVolume: Float): Boolean {
        stop()
        return try {
            val samples = synthesizeLoopSamples(mode)
            val audioTrack = buildStaticTrack(
                samples = samples,
                usage = AudioAttributes.USAGE_ALARM,
                loop = true
            )
            val vol = initialVolume.coerceIn(0f, 1f)
            audioTrack.setVolume(vol)
            audioTrack.play()
            track = audioTrack
            true
        } catch (e: Exception) {
            Log.w(TAG, "AudioTrack alarm synthesis unavailable, falling back", e)
            stop()
            false
        }
    }

    fun setVolume(volume: Float) {
        try {
            track?.setVolume(volume.coerceIn(0f, 1f))
        } catch (_: Exception) {
        }
    }

    fun stop() {
        val current = track ?: return
        track = null
        try {
            if (current.playState == AudioTrack.PLAYSTATE_PLAYING) {
                current.stop()
            }
        } catch (_: Exception) {
        }
        try {
            current.release()
        } catch (_: Exception) {
        }
    }

    companion object {
        private const val TAG = "DigitalAlarmTonePlayer"
        private const val SAMPLE_RATE = 22_050

        @Volatile
        private var previewTrack: AudioTrack? = null

        fun preview(mode: WakeAudioMode) {
            stopPreview()
            try {
                val samples = synthesizeLoopSamples(mode)
                val audioTrack = buildStaticTrack(
                    samples = samples,
                    usage = AudioAttributes.USAGE_MEDIA,
                    loop = false
                )
                audioTrack.setVolume(0.7f)
                audioTrack.play()
                previewTrack = audioTrack
            } catch (e: Exception) {
                Log.w(TAG, "Unable to play sound preview", e)
                stopPreview()
            }
        }

        fun stopPreview() {
            val current = previewTrack ?: return
            previewTrack = null
            try {
                if (current.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    current.stop()
                }
            } catch (_: Exception) {
            }
            try {
                current.release()
            } catch (_: Exception) {
            }
        }

        internal fun synthesizeLoopSamples(mode: WakeAudioMode): ShortArray {
            val durationSeconds = when (mode) {
                WakeAudioMode.DIGITAL_BEEP -> 1.6
                WakeAudioMode.MORNING_CHIME -> 2.4
                WakeAudioMode.GENTLE_FADE -> 2.6
                WakeAudioMode.ENERGIZE -> 1.5
            }
            val totalSamples = (SAMPLE_RATE * durationSeconds).toInt()
            val pcm = ShortArray(totalSamples)

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val raw = when (mode) {
                    WakeAudioMode.DIGITAL_BEEP -> sampleDigitalBeep(t)
                    WakeAudioMode.MORNING_CHIME -> sampleMorningChime(t)
                    WakeAudioMode.GENTLE_FADE -> sampleGentleFade(t)
                    WakeAudioMode.ENERGIZE -> sampleEnergize(t)
                }
                pcm[i] = (raw.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
            }
            return pcm
        }

        private fun sampleDigitalBeep(t: Double): Double {
            // Crisp modern double-pulse digital beep: [0.05..0.19], [0.26..0.40], [0.47..0.61], rest
            val pulseEnv = when {
                t in 0.05..0.19 -> trapezoidEnvelope(t - 0.05, 0.14, 0.008)
                t in 0.25..0.39 -> trapezoidEnvelope(t - 0.25, 0.14, 0.008)
                t in 0.45..0.60 -> trapezoidEnvelope(t - 0.45, 0.15, 0.008)
                else -> 0.0
            }
            if (pulseEnv <= 0.0) return 0.0
            val fundamental = sin(2.0 * PI * 987.77 * t) // B5 crisp digital tone
            val harmonic = 0.28 * sin(2.0 * PI * 1975.53 * t)
            return pulseEnv * 0.62 * (fundamental + harmonic)
        }

        private fun sampleMorningChime(t: Double): Double {
            // Warm bell arpeggio: C5 -> E5 -> G5 -> C6
            val notes = doubleArrayOf(523.25, 659.25, 783.99, 1046.50)
            val starts = doubleArrayOf(0.05, 0.40, 0.75, 1.12)
            var sum = 0.0
            for (idx in notes.indices) {
                val local = t - starts[idx]
                if (local >= 0.0 && local < 1.2) {
                    val attack = (local / 0.015).coerceAtMost(1.0)
                    val decay = exp(-local * 3.4)
                    val tone = sin(2.0 * PI * notes[idx] * local) +
                        0.22 * sin(2.0 * PI * notes[idx] * 2.0 * local)
                    sum += attack * decay * tone * 0.34
                }
            }
            return sum
        }

        private fun sampleGentleFade(t: Double): Double {
            // Soft breathing triad pad: F4 + A4 + C5
            val env = sin(PI * (t / 2.6).coerceIn(0.0, 1.0))
            val smooth = env * env
            val f4 = sin(2.0 * PI * 349.23 * t)
            val a4 = sin(2.0 * PI * 440.00 * t)
            val c5 = sin(2.0 * PI * 523.25 * t)
            return smooth * 0.28 * (f4 + 0.85 * a4 + 0.75 * c5)
        }

        private fun sampleEnergize(t: Double): Double {
            // Upbeat 4-step bright digital pulse: A4 -> C#5 -> E5 -> A5
            val freqs = doubleArrayOf(440.0, 554.37, 659.25, 880.0)
            val stepDuration = 0.26
            val idx = (t / stepDuration).toInt()
            if (idx !in freqs.indices) return 0.0
            val local = t - idx * stepDuration
            val env = trapezoidEnvelope(local, 0.19, 0.01)
            val f = freqs[idx]
            return env * 0.56 * (sin(2.0 * PI * f * t) + 0.32 * sin(2.0 * PI * f * 2.0 * t))
        }

        private fun trapezoidEnvelope(local: Double, duration: Double, ramp: Double): Double {
            if (local < 0.0 || local > duration) return 0.0
            return when {
                local < ramp -> local / ramp
                local > duration - ramp -> ((duration - local) / ramp).coerceAtLeast(0.0)
                else -> 1.0
            }
        }

        private fun buildStaticTrack(
            samples: ShortArray,
            usage: Int,
            loop: Boolean
        ): AudioTrack {
            val bufferBytes = samples.size * 2
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(samples, 0, samples.size)
            if (loop) {
                audioTrack.setLoopPoints(0, samples.size, -1)
            }
            return audioTrack
        }
    }
}
