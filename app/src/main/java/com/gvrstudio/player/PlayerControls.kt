package com.gvrstudio.player

import android.content.Context
import android.net.Uri
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.MediaItem
import androidx.media3.ui.PlayerView
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pointer.PointerInput
import androidx.compose.foundation.rememberPointerInputEvent
import androidx.compose.foundation.relay.PointerInputEvent
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Play/pause button for ExoPlayer playback controls.
 */
@Composable
fun PlayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        modifier = modifier
            .size(48.dp)
            .background(MaterialTheme.colorScheme.surface),
        onClick = onClick,
        enabled = true
    ) {
        val icon = remember {
            when (ExoPlayerWrapperState.currentPlaybackState) {
                ExoPlayer.PLAYBACK_PLAYING -> "pause"
                else -> "play_arrow"
            }
        }
        // Note: In a full implementation, would use VectorPainter or ImageAsset
        Text(
            text = icon,
            style = MaterialTheme.typography.titleMedium
        )
    }
}

/**
 * Seek bar showing playback progress with current time and total duration.
 */
@Composable
fun SeekBar(
    currentPosition: Long = 0,
    totalDuration: Long = 0,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (totalDuration <= 0) {
        // Duration not available yet
        Text(
            text = "0:00",
            modifier = modifier
                .fillMaxWidth()
                .padding(8.dp)
        )
        return
    }

    val progressPercentage = if (totalDuration > 0) {
        currentPosition.toFloat() / totalDuration.toFloat()
    } else 0f

    Slider(
        value = progressPercentage,
        onValueChange = { seekPercentage ->
            val targetMs = (seekPercentage * totalDuration.toFloat()).toLong()
            onSeek(targetMs)
        },
        modifier = modifier
            .fillMaxWidth()
            .height(4.dp)
            .padding(horizontal = 8.dp)
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp)
    ) {
        Text(
            text = formatTime(currentPosition),
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = formatTime(totalDuration),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun formatTime(ms: Long): String {
    val totalSeconds = ms / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "${minutes}:%02d".format(seconds)
}

/* Global playback state tracking */
private object ExoPlayerWrapperState {
    @Volatile
    var currentPlaybackState: Int = ExoPlayer.PLAYBACK_READY
    var currentPosition: Long = 0
    var totalDuration: Long = 0
}