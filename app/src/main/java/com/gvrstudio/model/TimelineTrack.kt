package com.gvrstudio.model

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Track in the timeline representing a video or audio track.
 *
 * Supports visibility and locking for clip management.
 * Uses stable unique identifiers for track identification.
 */
data class TimelineTrack(
    /** Unique identifier for this track */
    val id: Long = com.gvrstudio.model.TimelineIdGenerator.nextTrackId(),

    /** Track type (VIDEO, AUDIO, OVERLAY) */
    val trackType: TimelineClip.TrackType = TimelineClip.TrackType.VIDEO,

    /** Track visibility */
    var isVisible: Boolean = true,

    /** Track locking prevents clip selection/movement */
    var isLocked: Boolean = false,

    /** Track display name */
    val name: String = when (trackType) {
        TimelineClip.TrackType.VIDEO -> "Video Track"
        TimelineClip.TrackType.AUDIO -> "Audio Track"
        else -> "Overlay Track"
    },

    /** Track color for UI visualization */
    val color: Color
        get() = when (trackType) {
            TimelineClip.TrackType.VIDEO -> Color(0xFF00BCD4) // Cyan
            TimelineClip.TrackType.AUDIO -> Color(0xFF8BC34A) // Light green
            else -> Color(0xFFFFC107) // Amber
        },

    /** Fixed track height in dp */
    val trackHeight: Dp
        get() = 100.dp

    /** Whether track can accept new clips */
    val canAcceptClips: Boolean
        get() = trackType != TimelineClip.TrackType.OVERLAY || isVisible

    /** Track height in mutable form for layout */
    data class TrackState(
        val id: Long,
        var isVisible: Boolean = true,
        var isLocked: Boolean = false,
        val color: Color,
        val trackHeight: Dp = 100.dp
    )

    /** Create track state for composition */
    @Composable
    fun composeTrackHeader(modifier: Modifier = Modifier, showColor: Boolean = true) {
        Row(
            modifier = modifier
                .height(trackHeight)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Track name
            Text(
                text = name,
                style = androidx.compose.material3.typography.bodySmall,
                color = Color(0xFFB0B0B0),
                maxLines = 1,
                overflow = androidx.compose.ui.text.TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 4.dp)
            )

            // Visibility toggle
            if (!isLocked) {
                IconButton(
                    onClick = { isVisible = !isVisible },
                    modifier = Modifier.size(24.dp),
                    contentDescription = "Track visibility: ${if (isVisible) "on" else "off"}"
                ) {
                    Icon(
                        imageVector = if (isVisible) Icons.Default.Visible : Icons.Default.VisibleOff,
                        contentDescription = "Track visibility",
                        tint = if (isVisible) Color(0xFF4CAF50) else Color(0xFFFF5252)
                    )
                }
            }

            // Color indicator
            if (showColor) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(color.copy(alpha = 0.8f)),
                    contentAlignment = Alignment.Center
                )
            }
        }
    }