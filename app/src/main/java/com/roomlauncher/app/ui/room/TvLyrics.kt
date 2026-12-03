package com.roomlauncher.app.ui.room

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.roomlauncher.app.data.*

@Composable
internal fun TvLyrics(
    lyrics: LyricsState,
    position: Long,
    duration: Long,
    accent: Color,
    onSeek: (Long) -> Unit,
    onRetry: () -> Unit,
    onVisualizer: () -> Unit
) {
    if (lyrics !is LyricsState.Synced) {
        // Preserve LRCLIB loading, plain, instrumental, error/retry and source attribution states.
        SyncedLyricsStage(lyrics, position, accent, onSeek, onRetry, onVisualizer)
        return
    }
    val lines = lyrics.lines
    val index = LrcParser.findActiveLineIndex(lines, position)
    val list = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val centerPadding = maxHeight / 2
        LaunchedEffect(index, maxHeight) {
            if (index >= 0 && !list.isScrollInProgress) {
                val itemHeight = list.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size ?: 0
                list.animateScrollToItem(index, itemHeight / 2)
            }
        }
        LazyColumn(state = list, modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = centerPadding, horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(lines, key = { i, line -> "$i:${line.timeMs}" }) { i, line ->
                val active = i == index
                val end = lines.getOrNull(i + 1)?.timeMs ?: duration.coerceAtLeast(line.timeMs + 4000)
                // LRCLIB has line timing, not words: this is an explicitly estimated line sweep.
                val fraction = if (active) ((position - line.timeMs).toFloat() /
                    (end - line.timeMs).coerceAtLeast(1)).coerceIn(0f, 1f) else 0f
                val sweep = animateFloatAsState(fraction, tween(110), label = "lyric_line_sweep")
                val opacity = animateFloatAsState(if (active) 1f else 0.42f, tween(260), label = "lyric_focus")
                Box(Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp))
                    .background(if (active) accent.copy(alpha = 0.12f) else Color.Transparent)
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSeek(line.timeMs)
                    }.padding(12.dp), contentAlignment = Alignment.CenterStart) {
                    Text(line.text, color = Color.White,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.graphicsLayer { alpha = opacity.value }
                            .then(if (active) Modifier else Modifier.blur(0.5.dp)))
                    if (active) Text(line.text, color = accent,
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.drawWithContent {
                            clipRect(right = size.width * sweep.value) { this@drawWithContent.drawContent() }
                        })
                }
            }
        }
        Text("${lyrics.source} · line-timed / estimated sweep", color = Color.White.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.align(Alignment.TopCenter).background(Color(0xD010141C), RoundedCornerShape(12.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp))
    }
}
