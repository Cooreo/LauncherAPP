package com.roomlauncher.app.ui.room

import android.os.SystemClock
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.roomlauncher.app.data.*
import kotlinx.coroutines.delay
import kotlin.math.sin

/** Alpha TV surface: decorative motion, never presented as captured audio/FFT. */
@Composable
internal fun TvMusicScreen(
    nowPlaying: NowPlayingState,
    lyricsState: LyricsState,
    expanded: Boolean,
    quickAnimations: Boolean,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onLyrics: () -> Unit,
    onRetryLyrics: () -> Unit,
    onClose: () -> Unit
) {
    var poweredOn by remember { mutableStateOf(false) }
    LaunchedEffect(nowPlaying.isPlaying, expanded) {
        poweredOn = nowPlaying.isPlaying || expanded
    }
    val power by animateFloatAsState(
        if (poweredOn) 1f else 0.16f,
        tween(if (quickAnimations) 0 else 480), label = "tv_power"
    )
    var phase by remember { mutableFloatStateOf(0f) }
    var position by remember { mutableLongStateOf(0L) }
    LaunchedEffect(nowPlaying) {
        do {
            position = nowPlaying.currentPositionMs(SystemClock.elapsedRealtime())
            if (nowPlaying.isPlaying) phase += 0.08f
            delay(33)
        } while (true)
    }
    var showLyrics by remember { mutableStateOf(false) }
    // Keep the controls at a stable logical resolution while the room camera zooms.
    BoxWithConstraints(Modifier.fillMaxSize().background(Color(0xFF080E19)).clipToBounds()) {
        val localDensity = LocalDensity.current
        val screenDensity = Density(localDensity.density * (maxWidth.value / 360f), localDensity.fontScale)
        CompositionLocalProvider(LocalDensity provides screenDensity) {
            Box(Modifier.fillMaxSize().graphicsLayer {
                alpha = if (expanded) 1f else power
                scaleY = if (expanded) 1f else power.coerceAtLeast(0.025f)
            }) {
                Canvas(Modifier.fillMaxSize()) {
                    val color = Color(0xFF75E5DC)
                    val baseline = size.height * 0.78f
                    repeat(40) { i ->
                        val wave = (0.5f + 0.5f * sin(phase + i * 0.5f))
                        val height = size.height * (0.05f + wave * 0.6f) * power
                        val x = size.width * (i + 0.5f) / 40f
                        drawLine(color.copy(alpha = if (expanded) 0.18f else 0.85f),
                            Offset(x, baseline), Offset(x, baseline - height), size.width / 65f)
                    }
                }
                if (expanded) {
                    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(if (nowPlaying.hasSession) nowPlaying.title.ifBlank { "Now playing" } else "TV Music · Alpha",
                                color = Color.White, fontSize = 14.sp, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            TextButton(onClick = { showLyrics = !showLyrics; if (showLyrics) onLyrics() },
                                contentPadding = PaddingValues(4.dp)) {
                                Text(if (showLyrics) "Visuals" else "Lyrics", fontSize = 11.sp)
                            }
                            IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                                Icon(Icons.Rounded.Close, "Return to bedroom", tint = Color.White)
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            if (!nowPlaying.hasSession) {
                                Text("Play music in another app. Enable notification access in Settings if it doesn't appear.",
                                    color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
                            } else if (showLyrics) {
                                SyncedLyricsStage(lyricsState, position, Color(0xFF75E5DC), onSeek,
                                    onRetryLyrics, { showLyrics = false })
                            } else {
                                Column(Modifier.align(Alignment.BottomStart)) {
                                    Text(nowPlaying.artist, color = Color.White, fontSize = 12.sp, maxLines = 1)
                                    Text("Ambient animation · not audio-reactive", color = Color.LightGray, fontSize = 9.sp)
                                }
                            }
                        }
                        if (nowPlaying.durationMs > 0) {
                            Slider(value = (position.toFloat() / nowPlaying.durationMs).coerceIn(0f, 1f),
                                onValueChange = { onSeek((it * nowPlaying.durationMs).toLong()) },
                                modifier = Modifier.fillMaxWidth().height(24.dp))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                            IconButton(onClick = onPrevious, enabled = nowPlaying.hasSession) {
                                Icon(Icons.Rounded.SkipPrevious, "Previous track", tint = Color.White)
                            }
                            IconButton(onClick = onPlayPause, enabled = nowPlaying.hasSession) {
                                Icon(if (nowPlaying.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    if (nowPlaying.isPlaying) "Pause" else "Play", tint = Color.White)
                            }
                            IconButton(onClick = onNext, enabled = nowPlaying.hasSession) {
                                Icon(Icons.Rounded.SkipNext, "Next track", tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}
