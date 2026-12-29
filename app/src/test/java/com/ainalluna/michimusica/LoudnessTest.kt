package com.ainalluna.michimusica

import com.ainalluna.michimusica.playback.Loudness
import com.ainalluna.michimusica.playback.LoudnessMeter
import com.ainalluna.michimusica.playback.gainToBoostMillibels
import com.ainalluna.michimusica.playback.gainToVolume
import com.ainalluna.michimusica.playback.normalizationGainDb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class LoudnessTest {
    /** Tono de 997 Hz: la referencia de BS.1770. A fondo de escala por los dos canales marca 0 LUFS. */
    private fun sine(sampleRate: Int, channels: Int, amplitude: Float, seconds: Int = 5): Loudness {
        val meter = LoudnessMeter(sampleRate, channels)
        val samples = FloatArray(sampleRate * channels)
        repeat(seconds) { second ->
            for (frame in 0 until sampleRate) {
                val value = amplitude * sin(2.0 * PI * 997.0 * (second * sampleRate + frame) / sampleRate).toFloat()
                for (channel in 0 until channels) samples[frame * channels + channel] = value
            }
            meter.add(samples, samples.size)
        }
        return meter.result()
    }

    @Test fun fullScaleStereoToneReadsZeroLufs() {
        assertEquals(0f, sine(48_000, 2, 1f).lufs, 0.15f)
        assertEquals(0f, sine(44_100, 2, 1f).lufs, 0.15f)
    }

    @Test fun quieterToneReadsProportionallyLower() {
        val result = sine(48_000, 2, 0.1f)
        assertEquals(-20f, result.lufs, 0.15f)
        assertEquals(-20f, result.peakDb, 0.1f)
    }

    @Test fun monoIsMeasuredAsItPlaysOnBothSpeakers() {
        assertEquals(sine(48_000, 2, 0.5f).lufs, sine(48_000, 1, 0.5f).lufs, 0.05f)
    }

    @Test fun silenceHasNoMeasureAndNoGain() {
        val silence = LoudnessMeter(48_000, 2).apply { add(FloatArray(96_000), 96_000) }.result()
        assertTrue(silence.lufs.isNaN())
        assertEquals(0f, normalizationGainDb(silence))
        assertEquals(0f, normalizationGainDb(null))
    }

    @Test fun silentIntroDoesNotLowerTheMeasure() {
        val meter = LoudnessMeter(48_000, 1)
        meter.add(FloatArray(48_000 * 5), 48_000 * 5)
        val tone = FloatArray(48_000 * 5) { 0.5f * sin(2.0 * PI * 997.0 * it / 48_000).toFloat() }
        meter.add(tone, tone.size)
        assertEquals(sine(48_000, 1, 0.5f).lufs, meter.result().lufs, 0.2f)
    }

    @Test fun loudSongIsLoweredToTheTarget() {
        val gain = normalizationGainDb(Loudness(-5.3f, 0f))
        assertEquals(-8.7f, gain, 0.01f)
        assertEquals(0.367f, gainToVolume(gain), 0.005f)
        assertEquals(0, gainToBoostMillibels(gain))
    }

    @Test fun quietSongIsRaisedOnlyAsFarAsItsPeakAllows() {
        assertEquals(9.5f, normalizationGainDb(Loudness(-23.5f, -12f)), 0.01f)
        assertEquals(8.5f, normalizationGainDb(Loudness(-23.5f, -8.5f)), 0.01f)
        assertEquals(0f, normalizationGainDb(Loudness(-20f, 0f)))
        assertEquals(15f, normalizationGainDb(Loudness(-40f, -30f)), 0.01f)
        assertEquals(1f, gainToVolume(8.5f))
        assertEquals(850, gainToBoostMillibels(8.5f))
    }
}
