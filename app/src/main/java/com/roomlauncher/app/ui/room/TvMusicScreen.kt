package com.roomlauncher.app.ui.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import com.roomlauncher.app.data.VisualizerStyle
import com.roomlauncher.app.ui.theme.LocalRoomPalette
import com.roomlauncher.app.ui.theme.RoomThemeId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Same renderer in the room and enlarged TV. All time-varying reads happen during drawing. */
@Composable
internal fun TvMusicScreen(
    scene: TvScene,
    style: VisualizerStyle,
    artwork: TvArtwork,
    quickAnimations: Boolean,
    modifier: Modifier = Modifier,
    glass: Boolean = true
) {
    val oled = LocalRoomPalette.current.themeId == RoomThemeId.OLED_PITCH
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF06090F))
        .graphicsLayer {
            scene.frame
            val power = scene.spectrum.power
            alpha = if (quickAnimations) 1f else power.coerceIn(0.12f, 1f)
            // CRT line expansion; OLED palettes still get the soft luminance ramp.
            scaleY = if (quickAnimations || oled) 1f else ((power - 0.08f) / 0.65f).coerceIn(0.015f, 1f)
        }
        .drawWithCache {
            val w = size.width
            val h = size.height
            val foreground = Brush.verticalGradient(listOf(Color.White, artwork.vibrant, artwork.dominant))
            val glow = Brush.radialGradient(listOf(artwork.vibrant.copy(alpha = 0.30f), Color.Transparent),
                center = Offset(w / 2f, h / 2f), radius = size.maxDimension * 0.65f)
            val vignette = Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.7f)),
                center = Offset(w / 2f, h / 2f), radius = size.maxDimension * 0.65f)
            val reflection = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.08f), Color.Transparent),
                start = Offset.Zero, end = Offset(w * 0.65f, h))
            val path = Path()
            val waveGlow = Stroke(10f)
            val ring = Stroke(width = (size.minDimension * 0.008f).coerceAtLeast(1f))
            onDrawBehind {
                scene.frame
                val signal = scene.spectrum
                drawRect(artwork.dominant.copy(alpha = 0.18f))
                drawRect(glow, alpha = (0.3f + signal.energy).coerceAtMost(1f), blendMode = BlendMode.Plus)
                when (style) {
                    VisualizerStyle.SPECTRUM_BARS -> {
                        val step = w * 0.90f / signal.count
                        val bw = step * 0.62f
                        val base = h * 0.85f
                        for (i in 0 until signal.count) {
                            val x = w * 0.05f + i * step
                            val bh = signal.levels[i] * h * 0.70f
                            drawRoundRect(artwork.vibrant.copy(alpha = 0.10f),
                                Offset(x - bw * 0.45f, base - bh - 3f), Size(bw * 1.9f, bh + 6f),
                                CornerRadius(bw, bw), blendMode = BlendMode.Plus)
                            drawRoundRect(foreground, Offset(x, base - bh), Size(bw, bh.coerceAtLeast(1f)),
                                CornerRadius(bw * 0.45f, bw * 0.45f))
                            val py = base - signal.peaks[i] * h * 0.70f - 4f
                            drawLine(Color.White.copy(alpha = 0.8f), Offset(x, py), Offset(x + bw, py), 2f)
                        }
                    }
                    VisualizerStyle.SOUND_WAVE -> {
                        for (layer in 0..2) {
                            path.reset()
                            for (i in 0..120) {
                                val x = i / 120f
                                val y = h * 0.5f + signal.wave(x, layer) * h * (0.65f - layer * 0.12f)
                                if (i == 0) path.moveTo(x * w, y) else path.lineTo(x * w, y)
                            }
                            drawPath(path, artwork.vibrant.copy(alpha = 0.10f), style = waveGlow, blendMode = BlendMode.Plus)
                            drawPath(path, foreground, style = ring, alpha = 1f - layer * 0.25f)
                        }
                    }
                    VisualizerStyle.VINYL_GROOVE -> {
                        val radius = size.minDimension * (0.35f + signal.energy * 0.025f)
                        drawCircle(Color(0xFF131820), radius, center)
                        for (i in 1..7) drawCircle(artwork.vibrant.copy(alpha = 0.12f + i * 0.015f),
                            radius * (0.35f + i * 0.085f), center, style = ring)
                        rotate(signal.time * 22f, center) {
                            drawArc(reflection, 20f, 80f, true, Offset(center.x - radius, center.y - radius),
                                Size(radius * 2f, radius * 2f))
                            drawCircle(artwork.vibrant, radius * 0.24f, center)
                            drawCircle(Color(0xFF080D15), radius * 0.04f, center)
                        }
                        for (i in 0 until signal.count) {
                            val a = i * 2f * PI.toFloat() / signal.count
                            val r = radius * 1.07f
                            val outer = r + signal.levels[i] * radius * 0.24f
                            drawLine(artwork.vibrant, Offset(center.x + cos(a) * r, center.y + sin(a) * r),
                                Offset(center.x + cos(a) * outer, center.y + sin(a) * outer), 2f)
                        }
                    }
                }
                if (glass) {
                    var y = 0f
                    while (y < h) {
                        drawLine(Color.Black.copy(alpha = 0.10f), Offset(0f, y), Offset(w, y), 1f)
                        y += 4.dp.toPx()
                    }
                    drawRect(vignette)
                    drawRect(reflection)
                }
            }
        })
}

@Composable
internal fun TvLightSpill(scene: TvScene, artwork: TvArtwork, modifier: Modifier) {
    Box(modifier.drawWithCache {
        val brush = Brush.radialGradient(listOf(artwork.vibrant.copy(alpha = 0.32f), Color.Transparent),
            Offset(size.width / 2f, size.height / 2f), size.maxDimension * 0.6f)
        onDrawBehind {
            scene.frame
            drawRect(brush, alpha = (scene.spectrum.energy * 1.4f + 0.08f) * scene.spectrum.power,
                blendMode = BlendMode.Plus)
        }
    })
}
