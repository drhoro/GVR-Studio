package com.gvrstudio.model

import android.net.Uri
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable.clickable
import androidx.compose.foundation.pointer.PointerInput
import androidx.compose.foundation.rememberPointerInputEvent
import androidx.compose.foundation.relay.PointerInputEvent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clip.toBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.intDensity
import java.util.*;

/**
 * Individual clip in the timeline.
 * Represents a segment of a source video with in/out points and a position on the timeline.
 *
 * Uses stable unique identifiers for clip identification and ordering.
 * Supports trimming (adjusting in/out points), splitting, moving, and deletion.
 */
data class TimelineClip(
    /** Unique identifier for this clip */
    val id: Long = com.gvrstudio.model.TimelineIdGenerator.nextClipId(),

    /** Source video URI */
    val sourceUri: Uri,

    /** Source video duration in milliseconds (from MediaStore) */
    val sourceVideoDuration: Long = 0L,

    /** In-point in source video milliseconds */
    val inPoint: Long = 0L,

    /** Out-point in source video milliseconds */
    val outPoint: Long = 0L,

    /** Start position on timeline in milliseconds */
    var startPosition: Long = 0L,

    /** Duration in milliseconds (calculated from outPoint - inPoint) */
    var duration: Long = 0L,

    /** Track the clip belongs to */
    var trackId: Long = 0L,

    /** Clip visibility on track */
    var isVisible: Boolean = true,

    /** Clip locking prevents selection/movement */
    var isLocked: Boolean = false,

    /** Clip display name */
    var name: String = "Clip"

) : rememberSaveable {

    /** Calculate effective duration */
    val effectiveDuration: Long
        get() = if (outPoint > inPoint) outPoint - inPoint else 0L

    /** Check if clip has valid time range */
    val hasValidRange: Boolean
        get() = outPoint > inPoint

    /** Clip has positive duration */
    val isPositiveDuration: Boolean
        get() = effectiveDuration > 0

    /** Clip display duration in formatted time */
    val displayDuration: String
        get() = effectiveDuration.durationFormat()

    /** Clip start in formatted time */
    val startTimeFormatted: String
        get() = startPosition.durationFormat()

    /** Clip end in formatted time */
    val endTimeFormatted: String
        get() = (startPosition + effectiveDuration).durationFormat()

    /** Clip total duration in formatted time */
    val durationFormatted: String
        get() = effectiveDuration.durationFormat()

    /** Global end position on timeline */
    val globalEnd: Long
        get() = startPosition + effectiveDuration

    /** Whether clip overlaps with given position */
    fun overlaps(position: Long, range: Long = 0L): Boolean {
        val checkRange = if (range > 0L) range else effectiveDuration
        return startPosition <= position && position <= globalEnd
    }

    /** Check if playhead position is within clip boundaries */
    fun isWithinClip(playheadPosition: Long): Boolean
        = playheadPosition >= startPosition && playheadPosition <= globalEnd

    /** Format milliseconds to mm:ss */
    private fun formatTime(ms: Long): String {
        if (ms <= 0) return "0:00"
        val totalSeconds = ms / 1000
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "${minutes}:%02d".format(seconds)
    }

    /** Clip color based on track type */
    companion object {
        fun getClipColor(trackIndex: Int): Color {
            val baseColors = listOf(
                Color(0xFF00BCD4), // Cyan - video tracks
                Color(0xFF8BC34A), // Light green
                Color(0xFFFFC107), // Amber
                Color(0xFFE53935), // Red
                Color(0xFF9C27B0), // Purple
            )
            return baseColors.getOrElse(trackIndex % baseColors.size) {
                Color(0xFF00BCD4)
            }
        }
    }

    /** Clip with adjusted in-point (for trimming start) */
    fun withNewInPoint(newInPoint: Long): TimelineClip
        = copy(
            inPoint = newInPoint.coerceAtLEast(0L).coerceAtMost(outPoint - 1),
            duration = if (outPoint > (newInPoint.coerceAtLEast(0L).coerceAtMost(outPoint - 1))) {
                outPoint - (newInPoint.coerceAtLEast(0L).coerceAtMost(outPoint - 1))
            } else 0L
        )

    /** Clip with adjusted out-point (for trimming end) */
    fun withNewOutPoint(newOutPoint: Long): TimelineClip
        = copy(
            outPoint = newOutPoint.coerceAtLEast(inPoint + 1).coerceAtMost(sourceVideoDuration),
            duration = if (newOutPoint > inPoint) {
                newOutPoint - inPoint
            } else effectiveDuration
        )

    /** Clip moved to new start position */
    fun withNewStartPosition(newStartPosition: Long): TimelineClip
        = copy(
            startPosition = newStartPosition.coerceAtLeast(0L).coerceAtMost(sourceVideoDuration - effectiveDuration)
        )
}

/** Source video duration extension */
private fun Long.sourceVideoDurationFormat(): String {
    if (this <= 0) return "Unknown"
    return this.durationFormat()
}