package com.roomlauncher.app.ui.room

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.roomlauncher.app.data.NowPlayingState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext
import kotlin.math.abs

internal class TvScene {
    val spectrum = TvSpectrum()
    // Read only in draw/graphicsLayer. A frame never invalidates composition/layout.
    var frame by mutableIntStateOf(0)
    var position by mutableLongStateOf(0L)
    var media = NowPlayingState()
    var awake = false
}

@Composable
internal fun rememberTvScene(
    media: NowPlayingState,
    expanded: Boolean,
    visible: Boolean,
    bands: StateFlow<FloatArray>,
    live: StateFlow<Boolean>
): TvScene {
    val scene = remember { TvScene() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    SideEffect { scene.media = media; scene.awake = expanded }
    LaunchedEffect(media.trackKey) { scene.spectrum.track(media.trackKey) }
    var lastExpected by remember { mutableLongStateOf(0L) }
    LaunchedEffect(media.positionMs, media.positionUpdateTimeMs) {
        val actual = media.currentPositionMs(SystemClock.elapsedRealtime())
        if (abs(actual - lastExpected) > 1200L) scene.spectrum.impulse()
        lastExpected = actual
    }
    LaunchedEffect(lifecycle, visible) {
        if (visible) lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var previous = 0L
            var lastPosition = 0L
            while (true) {
                withFrameNanos { nanos ->
                    val dt = if (previous == 0L) 0f else (nanos - previous) / 1_000_000_000f
                    previous = nanos
                    scene.spectrum.step(dt, scene.media.isPlaying, scene.awake, bands.value, live.value)
                    scene.frame++
                    if (nanos - lastPosition >= 100_000_000L) {
                        scene.position = scene.media.currentPositionMs(SystemClock.elapsedRealtime())
                        lastExpected = scene.position
                        lastPosition = nanos
                    }
                }
            }
        }
    }
    return scene
}

internal data class TvArtwork(val dominant: Color, val vibrant: Color, val soft: ImageBitmap?)

@Composable
internal fun rememberTvArtwork(media: NowPlayingState, fallback: Color): TvArtwork {
    val result by produceState(TvArtwork(fallback, media.accentColorArgb?.let { Color(it.toInt()) } ?: fallback, null),
        media.albumArt, media.accentColorArgb, fallback) {
        value = withContext(Dispatchers.Default) {
            val source = media.albumArt
            if (source == null) return@withContext TvArtwork(fallback,
                media.accentColorArgb?.let { Color(it.toInt()) } ?: fallback, null)
            runCatching {
                // A tiny filtered image is also the pre-31 ambient blur fallback; never recycle shared art.
                val original = source.asAndroidBitmap()
                val software = if (android.os.Build.VERSION.SDK_INT >= 26 && original.config == Bitmap.Config.HARDWARE)
                    original.copy(Bitmap.Config.ARGB_8888, false) else original
                val tiny = Bitmap.createScaledBitmap(software, 12, 12, true)
                val histogram = IntArray(512)
                var best = 0
                var vibrant = media.accentColorArgb?.toInt() ?: 0
                var score = -1
                for (y in 0 until 12) for (x in 0 until 12) {
                    val pixel = tiny.getPixel(x, y)
                    val r = (pixel shr 16) and 255
                    val g = (pixel shr 8) and 255
                    val b = pixel and 255
                    val bin = ((r shr 5) shl 6) or ((g shr 5) shl 3) or (b shr 5)
                    histogram[bin]++
                    if (histogram[bin] > histogram[best]) best = bin
                    val saturation = maxOf(r, g, b) - minOf(r, g, b)
                    if (saturation > score && maxOf(r, g, b) > 80) { score = saturation; vibrant = pixel }
                }
                val dominant = Color((((best shr 6) * 32 + 16) / 255f),
                    ((((best shr 3) and 7) * 32 + 16) / 255f), (((best and 7) * 32 + 16) / 255f))
                TvArtwork(dominant, Color(vibrant), tiny.asImageBitmap())
            }.getOrElse { TvArtwork(fallback, fallback, null) }
        }
    }
    return result
}
