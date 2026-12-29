package com.ainalluna.michimusica.playback

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.tan

/** Volumen medio de un audio en LUFS (ITU-R BS.1770) y su pico en dBFS. `lufs` es NaN si no se pudo medir. */
data class Loudness(val lufs: Float, val peakDb: Float)

/** Nivel al que se igualan todos los audios; el mismo que usan Spotify y YouTube (B-041, D-020). */
internal const val TARGET_LUFS = -14f
internal const val MAX_BOOST_DB = 15f
private const val SILENCE_LUFS = -60f

/**
 * Decibelios que hay que sumar al reproducir. Negativo baja un audio fuerte. Positivo sube uno flojo,
 * pero nunca más que el margen que deja su pico: así subirlo no lo satura.
 */
internal fun normalizationGainDb(loudness: Loudness?, target: Float = TARGET_LUFS): Float {
    if (loudness == null || loudness.lufs.isNaN() || loudness.lufs < SILENCE_LUFS) return 0f
    val wanted = target - loudness.lufs
    if (wanted <= 0f) return wanted
    return min(wanted, min(MAX_BOOST_DB, max(0f, -loudness.peakDb)))
}

/** Parte que baja: volumen del reproductor, de 0 a 1. */
internal fun gainToVolume(db: Float): Float = 10f.pow(min(db, 0f) / 20f)

/** Parte que sube: milibelios para el efecto de Android que amplifica. */
internal fun gainToBoostMillibels(db: Float): Int = (max(db, 0f) * 100f).roundToInt()

private class Biquad(b0: Double, b1: Double, b2: Double, a0: Double, a1: Double, a2: Double) {
    private val b0 = b0 / a0; private val b1 = b1 / a0; private val b2 = b2 / a0
    private val a1 = a1 / a0; private val a2 = a2 / a0
    private var z1 = 0.0; private var z2 = 0.0
    fun process(x: Double): Double {
        val y = b0 * x + z1
        z1 = b1 * x - a1 * y + z2
        z2 = b2 * x - a2 * y
        return y
    }
}

/** Los dos filtros de la curva K de BS.1770, calculados para cualquier frecuencia de muestreo (misma derivación que libebur128). */
private fun shelf(sampleRate: Int): Biquad {
    val k = tan(PI * 1681.974450955533 / sampleRate)
    val q = 0.7071752369554196
    val vh = 10.0.pow(3.999843853973347 / 20.0)
    val vb = vh.pow(0.4996667741545416)
    val a0 = 1.0 + k / q + k * k
    return Biquad(vh + vb * k / q + k * k, 2.0 * (k * k - vh), vh - vb * k / q + k * k, a0, 2.0 * (k * k - 1.0), 1.0 - k / q + k * k)
}

private fun highPass(sampleRate: Int): Biquad {
    val k = tan(PI * 38.13547087602444 / sampleRate)
    val q = 0.5003270373238773
    val a0 = 1.0 + k / q + k * k
    // El numerador va sin normalizar: 1, -2, 1.
    return Biquad(a0, -2.0 * a0, a0, a0, 2.0 * (k * k - 1.0), 1.0 - k / q + k * k)
}

/**
 * Medidor de volumen integrado: bloques de 400 ms solapados al 75 %, puerta absoluta de -70 LUFS y relativa de -10 LU.
 * Solo cuentan los dos primeros canales. Un audio mono se mide como si sonara por los dos altavoces, que es como se reproduce.
 */
internal class LoudnessMeter(sampleRate: Int, private val channels: Int) {
    private val used = min(channels, 2)
    private val shelves = Array(used) { shelf(sampleRate) }
    private val highPasses = Array(used) { highPass(sampleRate) }
    private val hopFrames = max(1, sampleRate / 10)
    private val hops = ArrayList<Double>()
    private var energy = 0.0
    private var frames = 0
    private var peak = 0f

    /** `samples` va intercalado por canal, con valores entre -1 y 1. */
    fun add(samples: FloatArray, count: Int) {
        var index = 0
        while (index + channels <= count) {
            for (channel in 0 until used) {
                val x = samples[index + channel]
                val magnitude = abs(x)
                if (magnitude > peak) peak = magnitude
                val y = highPasses[channel].process(shelves[channel].process(x.toDouble()))
                energy += y * y
            }
            index += channels
            if (++frames == hopFrames) {
                hops.add(energy / hopFrames * if (channels == 1) 2.0 else 1.0)
                energy = 0.0; frames = 0
            }
        }
    }

    fun result(): Loudness {
        val peakDb = if (peak > 0f) 20f * log10(peak) else -120f
        val blocks = (0..hops.size - 4).map { (hops[it] + hops[it + 1] + hops[it + 2] + hops[it + 3]) / 4.0 }
        val audible = blocks.filter { lufs(it) > -70.0 }
        if (audible.isEmpty()) return Loudness(Float.NaN, peakDb)
        val relativeGate = lufs(audible.average()) - 10.0
        val gated = audible.filter { lufs(it) > relativeGate }
        return Loudness(lufs(gated.average()).toFloat(), peakDb)
    }

    private fun lufs(meanSquare: Double): Double = -0.691 + 10.0 * log10(max(meanSquare, 1e-12))
}
