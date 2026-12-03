package com.roomlauncher.app.ui.room

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.sin

/** Allocation-free signal integrator. No Android dependencies, wall clock or random jitter. */
internal class TvSpectrum(val count: Int = 40) {
    val levels = FloatArray(count)
    val peaks = FloatArray(count)
    private val targets = FloatArray(count)
    private val velocities = FloatArray(count)
    private val holds = FloatArray(count)
    var time = 0f
        private set
    var rotation = 0f
        private set
    var energy = 0f
        private set
    var power = 0f
        private set
    var pulse = 0f
        private set
    private var seed = 0
    private var bpm = 100f
    private var activity = 0f

    fun track(key: String) {
        seed = key.hashCode() and 0x7fffffff
        bpm = 76f + seed % 63
        pulse = 1f
    }

    fun impulse() { pulse = 1f }

    fun step(deltaSeconds: Float, playing: Boolean, awake: Boolean, fft: FloatArray?, live: Boolean) {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        time += dt
        activity += ((if (playing) 1f else 0f) - activity) * (1f - exp(-dt / 0.32f))
        rotation = (rotation + dt * activity * 22f) % 360f
        power += ((if (awake || playing) 1f else 0.12f) - power) * (1f - exp(-dt / 0.16f))
        pulse *= exp(-dt / 0.24f)
        val beat = time * bpm / 60f
        val beatPhase = beat - beat.toInt()
        val kick = exp(-beatPhase * 15f)
        val seedPhase = (seed % 997) * 0.013f
        for (i in 0 until count) {
            val x = i.toFloat() / (count - 1)
            val source = if (live && fft != null && fft.isNotEmpty()) {
                val f = x * (fft.size - 1)
                val a = f.toInt()
                val b = (a + 1).coerceAtMost(fft.lastIndex)
                val left = fft[a].let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
                val right = fft[b].let { if (it.isFinite()) it.coerceIn(0f, 1f) else 0f }
                left + (right - left) * (f - a)
            } else {
                // Continuous harmonics share a low-frequency envelope: neighbouring bins move together.
                val flow = 0.5f + 0.5f * sin(time * 1.7f + x * 7f + seedPhase)
                val detail = 0.5f + 0.5f * sin(time * 3.1f - x * 13f + seedPhase * 2f)
                val taper = 1f - x * 0.72f
                (0.12f + flow * 0.30f + detail * 0.13f + kick * 0.48f * (1f - x)) * taper
            }
            targets[i] = (0.025f + source * activity + pulse * 0.22f * (1f - x)).coerceIn(0f, 1f)
        }
        var total = 0f
        for (i in 0 until count) {
            val target = (targets[max(0, i - 1)] + targets[i] * 2f + targets[(i + 1).coerceAtMost(count - 1)]) * 0.25f
            val tau = if (target > levels[i]) 0.030f else 0.250f
            levels[i] += (target - levels[i]) * (1f - exp(-dt / tau))
            if (levels[i] >= peaks[i]) {
                peaks[i] = levels[i]
                velocities[i] = 0f
                holds[i] = 0.12f
            } else if (holds[i] > 0f) {
                holds[i] -= dt
            } else {
                velocities[i] += 1.8f * dt
                peaks[i] = max(levels[i], peaks[i] - velocities[i] * dt)
            }
            total += levels[i]
        }
        energy = total / count
    }

    fun wave(x: Float, layer: Int): Float =
        sin(x * (2f * PI.toFloat()) * (1.5f + layer * 0.5f) - time * (1.5f + layer * 0.4f)) *
            sin(x * PI.toFloat()) * (energy + pulse * 0.1f)
}
