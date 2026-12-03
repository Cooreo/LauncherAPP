package com.roomlauncher.app.ui.room

import org.junit.Assert.*
import org.junit.Test

class TvSpectrumTest {
    @Test fun seededTracksAreDeterministicAndDistinct() {
        val a = TvSpectrum(); val b = TvSpectrum(); val c = TvSpectrum()
        a.track("track one"); b.track("track one"); c.track("track two")
        repeat(180) {
            a.step(1f / 60, true, true, null, false)
            b.step(1f / 60, true, true, null, false)
            c.step(1f / 60, true, true, null, false)
        }
        assertArrayEquals(a.levels, b.levels, 0f)
        assertFalse(a.levels.contentEquals(c.levels))
    }

    @Test fun fftWinsAndPausedSignalDecaysWithoutSnapping() {
        val full = FloatArray(16) { 0.9f }
        val quiet = FloatArray(16)
        val a = TvSpectrum(); val b = TvSpectrum()
        repeat(120) { a.step(1f / 60, true, true, full, true); b.step(1f / 60, true, true, quiet, true) }
        assertTrue(a.energy > b.energy + 0.5f)
        val before = a.energy
        a.step(1f / 60, false, false, full, true)
        assertTrue(a.energy > before * 0.8f)
        repeat(300) { a.step(1f / 60, false, false, full, true) }
        assertTrue(a.energy < 0.04f)
        assertTrue(a.power < 0.13f)
    }

    @Test fun peaksStayAboveLevelsAndStorageIsReused() {
        val signal = TvSpectrum()
        val levels = signal.levels; val peaks = signal.peaks
        val fft = floatArrayOf(Float.NaN, Float.POSITIVE_INFINITY, 1f)
        repeat(600) {
            signal.step(0.016f, it < 100, true, fft, true)
            for (i in signal.levels.indices) {
                assertTrue(signal.levels[i].isFinite())
                assertTrue(signal.levels[i] in 0f..1f)
                assertTrue(signal.peaks[i] >= signal.levels[i])
            }
        }
        assertSame(levels, signal.levels); assertSame(peaks, signal.peaks)
    }

    @Test fun pausedVinylSpinsDownRatherThanSnapping() {
        val signal = TvSpectrum()
        repeat(120) { signal.step(1f / 60, true, true, null, false) }
        val start = signal.rotation
        signal.step(1f / 60, false, true, null, false)
        assertTrue(signal.rotation > start)
        repeat(300) { signal.step(1f / 60, false, true, null, false) }
        val stopped = signal.rotation
        repeat(60) { signal.step(1f / 60, false, true, null, false) }
        assertEquals(stopped, signal.rotation, 0.01f)
    }

    @Test fun seekImpulseDecays() {
        val signal = TvSpectrum()
        signal.impulse()
        signal.step(0.016f, false, false, null, false)
        assertTrue(signal.pulse in 0.5f..1f)
        repeat(180) { signal.step(0.016f, false, false, null, false) }
        assertTrue(signal.pulse < 0.001f)
    }
}
