package com.gvrstudio.ui.timeline

import androidx.compose.animation.core.ExperimentalAnimationApi
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.gvrstudio.model.*
import com.gvrstudio.ui.theme.DarkPrimary
import com.gvrstudio.ui.theme.DarkSecondary
import kotlin.math.max

/**
 * Main timeline composable component.
 * Provides a functional, non-linear video editing timeline with:
 * - Horizontal timeline with time ruler
 * - Video clip representation on tracks
 * - Playhead synchronized with video player
 * - Horizontal scrolling
 * - Timeline zoom controls
 * - Current position indicator
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun TimelineComponent(
    project: TimelineProject,
    onPlayheadChange: (Long) -> Unit = {},
    onScroll: (Offset) -> Unit = {},
    onZoom: (Float) -> Unit = {},
    isPlaying: Boolean = false,
    onSeekTo: (Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var scrollX by remember { mutableStateOf(0f) }
    var zoom by remember { mutableStateOf(1f) }
    var playheadPosition by rememberSaveable { mutableStateOf(project.currentPosition) }
    var isDraggingPlayhead by remember { mutableStateOf(false) }
    var dragStartX by remember { mutableStateOf(0f) }

    val visibleTimelineRange: Long
        get() = (project.timelineDuration / zoom).coerceIn(0L, Long.MAX_VALUE)

    val zoomFactor: Float
        get() = zoom.coerceIn(0.1f, 4.0f)

    // Helper to format milliseconds to mm:ss
    fun Long.durationFormat(): String {
        if (this <= 0) return "0:00"
        val totalSeconds = this / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }

    // Generate ruler labels based on zoom
    val rulerLabels: List<String>
        get() {
            val step = if (zoom >= 2f) 1000L else if (zoom >= 1f) 5000L else 30000L
            val start = (scrollX / zoomFactor).toLong().coerceIn(0L, project.timelineDuration - visibleTimelineRange)
            val end = start + visibleTimelineRange
            val labels = mutableListOf<String>()
            var current = start
            while (current <= end) {
                labels.add(current.durationFormat())
                current += step
            }
            return labels
        }

    // Width of a clip in Dp based on zoom
    fun clipVisualWidth(clip: TimelineClip): Dp {
        val duration = clip.effectiveDuration
        if (duration <= 0) return 0.dp
        // 0.05px per ms at zoom=1.0 gives reasonable scaling
        val pixels = duration * 0.05f * zoomFactor
        val density = LocalContext.current.resources.displayMetrics.density
        return (pixels / density).dp
    }

    val trackHeight = 100.dp

    // Gesture modifier for horizontal scrolling
    val scrollModifier = Modifier.pointerInput(Unit) {
        detectDragGestures { change, dragAmount ->
            change.consume()
            val newScroll = (scrollX - dragAmount.x).coerceIn(0f, (project.timelineDuration / zoomFactor - 200).coerceAtLeast(0f))
            if (newScroll != scrollX) {
                scrollX = newScroll
                onScroll(Offset(newScroll, 0f))
            }
        }
    }

    // Gesture modifier for pinch-to-zoom
    val zoomModifier = Modifier.pointerInput(Unit) {
        detectTransformGestures { _, _, zoomChange, _ ->
            val newZoom = (zoom * zoomChange).coerceIn(0.1f, 4.0f)
            if (newZoom != zoom) {
                zoom = newZoom
                onZoom(newZoom)
            }
        }
    }

    // Gesture modifier for playhead dragging
    val playheadDragModifier = Modifier.pointerInput(Unit) {
        detectDragGestures(
            onDragStart = { offset ->
                isDraggingPlayhead = true
                dragStartX = offset.x
            },
            onDragEnd = { isDraggingPlayhead = false },
            onDragCancel = { isDraggingPlayhead = false },
            onDrag = { change, dragAmount ->
                change.consume()
                if (isDraggingPlayhead) {
                    val newPos = (playheadPosition - dragAmount.x * zoomFactor).toLong()
                        .coerceIn(0L, project.timelineDuration)
                    if (newPos != playheadPosition) {
                        playheadPosition = newPos
                        onPlayheadChange(newPos)
                        onSeekTo(newPos)
                    }
                }
            }
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Time ruler at top
        TimeRuler(
            scrollX = scrollX,
            zoom = zoom,
            timelineDuration = project.timelineDuration,
            onScrollDelta = { delta ->
                scrollX = (scrollX + delta).coerceIn(0f, (project.timelineDuration / zoomFactor - 200).coerceAtLeast(0f))
            }
        )

        // Canvas for timeline content
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 32.dp)
                .background(DarkSecondary)
                .then(scrollModifier)
                .then(zoomModifier)
                .then(playheadDragModifier)
        ) { scope ->
            // Draw tracks
            val visibleTracks = project.tracks.filter { it.isVisible }
            visibleTracks.forEachIndexed { index, track ->
                val y = index * trackHeight.toPx()
                scope.drawRect(
                    color = track.color.copy(alpha = 0.1f),
                    topLeft = Offset(0f, y),
                    size = Size(scope.size.width, trackHeight.toPx())
                )
                // Separator line
                scope.drawLine(
                    color = Color.LightGray,
                    start = Offset(0f, y + trackHeight.toPx()),
                    end = Offset(scope.size.width, y + trackHeight.toPx()),
                    strokeWidth = 1f
                )
            }

            // Draw clips
            val visibleClips = project.visibleClips.filter { clip ->
                val clipStart = clip.startPosition
                val clipEnd = clip.globalEnd
                val viewStart = (scrollX / zoomFactor).toLong()
                val viewEnd = viewStart + (scope.size.width / zoomFactor).toLong()
                clipEnd >= viewStart && clipStart <= viewEnd
            }
            visibleClips.forEach { clip ->
                val clipX = ((clip.startPosition - scrollX) * zoomFactor).toFloat()
                val clipW = (clip.effectiveDuration * 0.05f * zoomFactor).toFloat()
                val trackIdx = project.tracks.indexOfFirst { it.id == clip.trackId }.coerceAtLeast(0)
                val track = project.tracks.getOrElse(trackIdx) { TimelineTrack(trackType = TimelineClip.TrackType.VIDEO) }
                val y = trackIdx * trackHeight.toPx() + 10f
                scope.drawRect(
                    color = track.color,
                    topLeft = Offset(clipX, y),
                    size = Size(clipW.coerceAtLeast(1f), (trackHeight - 20.dp).toPx())
                )
                // Draw duration label
                scope.drawText(
                    text = clip.displayDuration,
                    x = clipX + 4f,
                    y = y + 30f,
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    alignment = Alignment.Start
                )
            }

            // Playhead line
            val playheadX = ((playheadPosition - scrollX) * zoomFactor).toFloat()
            scope.drawLine(
                color = Color.White,
                start = Offset(playheadX, 0f),
                end = Offset(playheadX, scope.size.height),
                strokeWidth = 2f
            )
            // Playhead label
            scope.drawText(
                text = playheadPosition.durationFormat(),
                x = playheadX + 4f,
                y = 20f,
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                alignment = Alignment.Start
            )
        }
    }
}

/** Time ruler at top of timeline */
@Composable
fun TimeRuler(
    scrollX: Float,
    zoom: Float,
    timelineDuration: Long,
    onScrollDelta: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val visibleRange = (timelineDuration / max(zoom, 0.1f)).coerceAtLeast(1L.toFloat())
    val start = (scrollX / max(zoom, 0.1f)).toLong().coerceAtLeast(0L)
    val end = start + visibleRange
    val labels = generateSequence(start) { it + 1000L }
        .takeWhile { it <= end }
        .map { durationFormat(it) }
        .toList()

    Card(
        modifier = modifier
            .height(32.dp)
            .background(DarkPrimary)
            .padding(horizontal = 4.dp),
        elevation = 1.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Text(
                text = labels.firstOrNull() ?: "0:00",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = labels.lastOrNull() ?: "0:00",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Divider(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .padding(vertical = 8.dp),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.2f)
        )
    }
}

/** Duration format extension for use across composables */
private fun Long.durationFormat(): String {
    if (this <= 0) return "0:00"
    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

/** Rectangular touch target modifier */
private fun rectangularTouchTargetModifier(width: Dp, height: Dp): Modifier =
    Modifier.size(width, height).focusable()
