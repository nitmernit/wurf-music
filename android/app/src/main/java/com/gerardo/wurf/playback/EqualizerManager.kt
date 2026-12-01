package com.gerardo.wurf.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.gerardo.wurf.data.SettingsRepo
import kotlin.math.roundToInt

/**
 * Cadena de efectos: ecualizador de 5 bandas + realce de graves, audio espacial
 * y realce de volumen. Todo se aplica sobre la sesión de audio de ExoPlayer.
 *
 * Los ajustes se guardan siempre; si todavía no hay sesión de audio se aplican
 * en cuanto el reproductor empieza a sonar.
 */
object EqualizerManager {

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudness: LoudnessEnhancer? = null

    private var sessionId = 0

    var supported: Boolean = true
        private set
    var bandCount: Int = SettingsRepo.BAND_COUNT
        private set

    val bandLabels: List<String> = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")

    fun attach(session: Int) {
        if (session <= 0 || session == sessionId) return
        release()
        sessionId = session
        var any = false
        equalizer = try {
            Equalizer(0, session).also {
                it.enabled = false
                bandCount = it.numberOfBands.toInt().coerceAtLeast(1)
                any = true
            }
        } catch (_: Throwable) {
            null
        }
        bassBoost = try {
            BassBoost(0, session).also { any = true }
        } catch (_: Throwable) {
            null
        }
        virtualizer = try {
            Virtualizer(0, session).also { any = true }
        } catch (_: Throwable) {
            null
        }
        loudness = try {
            LoudnessEnhancer(session).also { any = true }
        } catch (_: Throwable) {
            null
        }
        supported = any
        Log.d("WurfEq", "attach session=$session supported=$any bands=$bandCount")
        apply()
    }

    fun release() {
        runCatching { equalizer?.enabled = false }
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        runCatching { virtualizer?.release() }
        runCatching { loudness?.release() }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudness = null
        sessionId = 0
    }

    /** Reaplica los ajustes guardados. Llamar tras cambiar cualquier valor. */
    fun apply() {
        val settings = SettingsRepo.get()
        val enabled = settings.eqEnabled.value
        val bands = settings.eqBands.value

        equalizer?.let { eq ->
            try {
                eq.enabled = enabled
                if (enabled) {
                    val count = eq.numberOfBands.toInt()
                    val range = eq.bandLevelRange
                    val min = range[0].toInt()
                    val max = range[1].toInt()
                    for (i in 0 until count) {
                        val position = if (count <= 1) 0f else i.toFloat() / (count - 1)
                        val db = interpolate(bands, position)
                        val millibels = (db * 100f).roundToInt().coerceIn(min, max)
                        eq.setBandLevel(i.toShort(), millibels.toShort())
                    }
                }
            } catch (_: Throwable) {
            }
        }

        bassBoost?.let { effect ->
            try {
                val strength = if (enabled) settings.bassBoost.value else 0
                effect.setStrength(strength.coerceIn(0, 1000).toShort())
                effect.enabled = strength > 0
            } catch (_: Throwable) {
            }
        }

        virtualizer?.let { effect ->
            try {
                val strength = if (enabled) settings.virtualizer.value else 0
                effect.setStrength(strength.coerceIn(0, 1000).toShort())
                effect.enabled = strength > 0
            } catch (_: Throwable) {
            }
        }

        loudness?.let { effect ->
            try {
                val gain = if (enabled) settings.loudness.value else 0
                effect.setTargetGain(gain.coerceIn(0, 1500))
                effect.enabled = gain > 0
            } catch (_: Throwable) {
            }
        }
    }

    private fun interpolate(values: List<Float>, position: Float): Float {
        if (values.isEmpty()) return 0f
        if (values.size == 1) return values[0]
        val scaled = position.coerceIn(0f, 1f) * (values.size - 1)
        val low = scaled.toInt().coerceIn(0, values.size - 1)
        val high = (low + 1).coerceAtMost(values.size - 1)
        val fraction = scaled - low
        return values[low] + (values[high] - values[low]) * fraction
    }
}
