package com.roomlauncher.app.ui.room

import android.os.Build
import android.os.SystemClock
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.roomlauncher.app.data.*
import com.roomlauncher.app.ui.theme.LocalRoomPalette
import kotlinx.coroutines.delay

/** Native-DPI, inset-safe TV face. The bezel expands after the camera settles, never scales hit targets. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalAnimationApi::class)
@Composable
internal fun TvMusicPanel(
    scene: TvScene,
    media: NowPlayingState,
    artwork: TvArtwork,
    lyrics: LyricsState,
    style: VisualizerStyle,
    mode: MusicDisplayMode,
    quick: Boolean,
    onStyle: (VisualizerStyle) -> Unit,
    onMode: (MusicDisplayMode) -> Unit,
    onPlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit
) {
    val palette = LocalRoomPalette.current
    val haptic = LocalHapticFeedback.current
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { if (!quick) delay(320); entered = true }
    val contentEntrance = animateFloatAsState(if (entered) 1f else 0f,
        tween(if (quick) 0 else 320), label = "tv_content_entrance")
    val controlsEntrance = animateFloatAsState(if (entered) 1f else 0f,
        tween(if (quick) 0 else 320, delayMillis = if (quick) 0 else 100), label = "tv_controls_entrance")
    var optimisticPlaying by remember(media.trackKey) { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(media.isPlaying) { optimisticPlaying = null }
    LaunchedEffect(optimisticPlaying) { if (optimisticPlaying != null) { delay(1500); optimisticPlaying = null } }
    var switching by remember { mutableStateOf(false) }
    LaunchedEffect(media.trackKey) { switching = false }
    LaunchedEffect(switching) { if (switching) { delay(1600); switching = false } }
    val playing = optimisticPlaying ?: media.isPlaying
    val playMorph = animateFloatAsState(if (playing) 1f else 0f, tween(220), label = "play_pause_morph")
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.56f))
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
        .windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.systemGestures))
        .padding(horizontal = 12.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        Surface(shape = RoundedCornerShape(30.dp), color = palette.tvBezel,
            border = BorderStroke(2.dp, artwork.vibrant.copy(alpha = 0.35f)), shadowElevation = 20.dp,
            modifier = Modifier.widthIn(max = 620.dp).fillMaxSize()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}) {
            Column(Modifier.padding(8.dp)) {
                Box(Modifier.weight(1f).clip(RoundedCornerShape(23.dp)).background(Color(0xFF080C13))) {
                    val soft = artwork.soft
                    if (soft != null) Image(soft, null, contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            alpha = 0.48f; scaleX = 1.25f; scaleY = 1.25f
                            if (Build.VERSION.SDK_INT >= 31) renderEffect = android.graphics.RenderEffect
                                .createBlurEffect(48f, 48f, android.graphics.Shader.TileMode.CLAMP).asComposeRenderEffect()
                        })
                    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(
                        artwork.dominant.copy(alpha = 0.60f), Color(0xEB080C13)))))
                    Column(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                        // Swipe only on the header: never compete with seeking or lyric-list scrolling.
                        var drag by remember { mutableFloatStateOf(0f) }
                        Row(Modifier.fillMaxWidth().pointerInput(onClose) {
                            detectVerticalDragGestures(onDragStart = { drag = 0f },
                                onVerticalDrag = { change, amount -> change.consume(); drag += amount },
                                onDragEnd = { if (drag > 64.dp.toPx()) onClose() })
                        }, verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).padding(start = 8.dp)) {
                                Text("BEDROOM TV", color = artwork.vibrant,
                                    style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                Text(if (switching) "Switching track…" else if (media.hasSession) "Now playing" else "Ready to play",
                                    color = Color.White.copy(alpha = 0.6f), style = MaterialTheme.typography.labelSmall)
                            }
                            TvButton(Icons.Rounded.Close, "Return to bedroom", onClick = onClose)
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().graphicsLayer {
                            alpha = contentEntrance.value; translationY = (1f - contentEntrance.value) * 20.dp.toPx()
                        }) {
                            if (!media.hasSession) {
                                Text("Play music in another app. Enable notification access in Settings if it doesn't appear.",
                                    color = Color.White, modifier = Modifier.align(Alignment.Center).padding(20.dp))
                            } else AnimatedContent(mode, transitionSpec = {
                                (fadeIn(tween(300)) + slideInHorizontally { it / 8 }) togetherWith
                                    (fadeOut(tween(180)) + slideOutHorizontally { -it / 8 })
                            }, label = "tv_page", modifier = Modifier.fillMaxSize()) { page ->
                                if (page == MusicDisplayMode.LYRICS) {
                                    TvLyrics(lyrics, scene.position, media.durationMs, artwork.vibrant,
                                        { scene.spectrum.impulse(); onSeek(it) },
                                        { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onRetry() },
                                        { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onMode(MusicDisplayMode.VISUALIZER) })
                                } else {
                                    BoxWithConstraints(Modifier.fillMaxSize()) {
                                        val artSize = (maxHeight * 0.52f).coerceIn(64.dp, 210.dp)
                                        TvMusicScreen(scene, style, artwork, quick, Modifier.fillMaxSize(), glass = true)
                                        Box(Modifier.align(Alignment.TopCenter).padding(top = 8.dp)
                                            .size(artSize).graphicsLayer {
                                                scene.frame
                                                val breath = 1f + scene.spectrum.energy * 0.025f
                                                scaleX = breath; scaleY = breath
                                                rotationZ = if (style == VisualizerStyle.VINYL_GROOVE) scene.spectrum.rotation else 0f
                                            }.shadow(16.dp, RoundedCornerShape(18.dp))
                                            .clip(if (style == VisualizerStyle.VINYL_GROOVE) CircleShape else RoundedCornerShape(18.dp)).background(artwork.dominant)) {
                                            if (media.albumArt != null) Image(media.albumArt, "Album cover",
                                                contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                            else Icon(Icons.Rounded.Album, null, tint = artwork.vibrant,
                                                modifier = Modifier.size(48.dp).align(Alignment.Center))
                                        }
                                        Text("Ambient rhythm · not audio capture", color = Color.White.copy(alpha = 0.5f),
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.align(Alignment.BottomCenter).padding(4.dp))
                                    }
                                }
                            }
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically) {
                            MusicDisplayMode.entries.forEach { page ->
                                TextButton(onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onMode(page)
                                }, modifier = Modifier.heightIn(min = 48.dp)) {
                                    Text((if (mode == page) "●  " else "○  ") + page.displayName,
                                        color = if (mode == page) artwork.vibrant else Color.LightGray)
                                }
                            }
                        }
                        if (mode == MusicDisplayMode.VISUALIZER) {
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                VisualizerStyle.entries.forEach { option ->
                                    FilterChip(selected = style == option, onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onStyle(option)
                                    }, label = { Text(option.displayName) }, modifier = Modifier.heightIn(min = 48.dp))
                                }
                            }
                        }
                        Column(Modifier.graphicsLayer {
                            alpha = controlsEntrance.value; translationY = (1f - controlsEntrance.value) * 16.dp.toPx()
                        }.padding(horizontal = 8.dp)) {
                            Text(media.title.ifBlank { "Your music, at home" }, color = Color.White,
                                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.basicMarquee())
                            Text(media.artist.ifBlank { "Bedroom music station" }, color = Color.White.copy(alpha = 0.65f),
                                style = MaterialTheme.typography.bodyMedium, maxLines = 1, modifier = Modifier.basicMarquee())
                            TvSeekBar(scene, media.durationMs, artwork.vibrant) {
                                scene.spectrum.impulse(); onSeek(it)
                            }
                            Row(Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally),
                                verticalAlignment = Alignment.CenterVertically) {
                                TvButton(Icons.Rounded.SkipPrevious, "Previous track", enabled = media.hasSession) {
                                    switching = true; scene.spectrum.impulse(); onPrevious()
                                }
                                val interaction = remember { MutableInteractionSource() }
                                val pressed by interaction.collectIsPressedAsState()
                                val scale = animateFloatAsState(if (pressed) 0.90f else 1f,
                                    spring(dampingRatio = 0.5f), label = "tv_play_press")
                                Surface(shape = CircleShape, color = artwork.vibrant, modifier = Modifier.size(84.dp)
                                    .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                                    .semantics { contentDescription = if (playing) "Pause" else "Play" }
                                    .clickable(interactionSource = interaction, indication = ripple(), enabled = media.hasSession) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        optimisticPlaying = !playing; onPlayPause()
                                    }) {
                                    Box(contentAlignment = Alignment.Center) {
                                        // Two retained paths interpolate continuously between triangle and pause bars.
                                        Box(Modifier.size(32.dp).drawWithCache {
                                            val left = Path(); val right = Path()
                                            onDrawBehind {
                                                val t = playMorph.value
                                                val w = size.width; val h = size.height
                                                left.reset(); right.reset()
                                                left.moveTo(w * 0.15f, h * 0.10f)
                                                left.lineTo(w * (0.85f - 0.45f * t), h * (0.5f - 0.4f * t))
                                                left.lineTo(w * (0.85f - 0.45f * t), h * (0.5f + 0.4f * t))
                                                left.lineTo(w * 0.15f, h * 0.9f); left.close()
                                                right.moveTo(w * 0.6f, h * (0.5f - 0.4f * t))
                                                right.lineTo(w * 0.85f, h * (0.5f - 0.4f * t))
                                                right.lineTo(w * 0.85f, h * (0.5f + 0.4f * t))
                                                right.lineTo(w * 0.6f, h * (0.5f + 0.4f * t)); right.close()
                                                drawPath(left, Color(0xFF071015)); drawPath(right, Color(0xFF071015), alpha = t)
                                            }
                                        })
                                    }
                                }
                                TvButton(Icons.Rounded.SkipNext, "Next track", enabled = media.hasSession) {
                                    switching = true; scene.spectrum.impulse(); onNext()
                                }
                            }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().height(20.dp), horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(4.dp).background(artwork.vibrant, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text("ROOM • STEREO", color = Color.White.copy(alpha = 0.45f), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun TvButton(icon: ImageVector, label: String, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.5f), label = "tv_control_press")
    val haptic = LocalHapticFeedback.current
    IconButton(onClick = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onClick() },
        enabled = enabled, interactionSource = interaction,
        modifier = Modifier.size(56.dp).graphicsLayer { scaleX = scale.value; scaleY = scale.value }) {
        Icon(icon, label, tint = Color.White.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(28.dp))
    }
}

@Composable
private fun TvSeekBar(scene: TvScene, duration: Long, accent: Color, onSeek: (Long) -> Unit) {
    var scrubbing by remember { mutableStateOf(false) }
    var fraction by remember { mutableFloatStateOf(0f) }
    val action by rememberUpdatedState(onSeek)
    val haptic = LocalHapticFeedback.current
    val position = if (scrubbing) (duration * fraction).toLong() else scene.position
    val progress = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().height(56.dp)
            .semantics {
                contentDescription = "Playback position"
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                setProgress { value -> if (duration > 0) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); action((duration * value.coerceIn(0f, 1f)).toLong()); true } else false }
            }
            .pointerInput(duration) {
                if (duration > 0) awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume(); scrubbing = true
                    fraction = (down.position.x / size.width).coerceIn(0f, 1f)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    try {
                        var released = false
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                            released = !change.pressed
                            change.consume()
                        } while (!released)
                        if (released) action((duration * fraction).toLong())
                    } finally { scrubbing = false }
                }
            }) {
            if (scrubbing) Text(formatMusicTime(position), color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.TopCenter).background(accent.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 2.dp))
            Box(Modifier.fillMaxWidth().height(24.dp).align(Alignment.BottomCenter).drawWithCache {
                val fill = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), accent, Color.White))
                onDrawBehind {
                    scene.frame
                    val renderedProgress = if (scrubbing) fraction else scene.media.progressFraction(SystemClock.elapsedRealtime())
                    val y = size.height / 2f
                    drawLine(Color.White.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), StrokeCap.Round)
                    drawLine(accent.copy(alpha = 0.12f), Offset(0f, y), Offset(size.width * renderedProgress, y), 12.dp.toPx(), StrokeCap.Round)
                    drawLine(fill, Offset(0f, y), Offset(size.width * renderedProgress, y), 4.dp.toPx(), StrokeCap.Round)
                    drawCircle(Color.White, if (scrubbing) 7.dp.toPx() else 5.dp.toPx(), Offset(size.width * renderedProgress, y))
                }
            })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMusicTime(position), color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
            Text(formatMusicTime(duration), color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
        }
    }
}
