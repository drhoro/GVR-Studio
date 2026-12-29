package com.gvrstudio.player

import android.content.Context
import android.net.Uri
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.MediaItem
import androidx.media3.ui.PlayerView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.*
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import timber.log.Timber

/**
 * Thin wrapper around Media3 ExoPlayer for GVR Studio video playback.
 * Uses the already-declared dependency: androidx.media3:media3-exoplayer:1.1.1
 */
class ExoPlayerWrapper(
    private val playerView: PlayerView,
    private val initialUri: Uri?
) : DefaultLifecycleObserver {

    private var player: ExoPlayer? = null
    private var currentUri: Uri? = initialUri
    private val playerBy = remember { mutableStateOf<ExoPlayer?>(null) }
    private val isPlayingBy = remember { mutableStateOf(false) }

    init {
        // Player will be initialized when attached to lifecycle
        // Use rememberSaveable state to persist across config changes
        val context = LocalContext.current

        // If we have an initial URI, prepare the player
        if (initialUri != null) {
            preparePlayer(initialUri)
        }
    }

    private fun preparePlayer(uri: Uri) {
        player = ExoPlayer.Builder(playerView.context).build()
        playerView.player = player

        val mediaItem = MediaItem.fromUri(uri)
        player?.setMediaItem(mediaItem)
        player?.prepare()

        player?.addListener(object : ExoPlayer.Listener {
            override fun onPlayerError(error: androidx.media3.exoplayer.Error) {
                Timber.e("ExoPlayer error: ${error.message}")
            }

            override fun onIsChangingPlaybackParams() {
                // Update playing state
                isPlayingBy.value = player?.playbackState != ExoPlayer.PLAYBACK_READY
                    && player?.playbackState != ExoPlayer.PLAYBACK_PAUSED
                    && player?.playbackState != ExoPlayer.PLAYBACK_STOPPED
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isPlayingBy.value = playbackState != ExoPlayer.PLAYBACK_PAUSED
                    && playbackState != ExoPlayer.PLAYBACK_STOPPED
            }
        })

        player?.addProgressListener { _, playbackState, currentPosition, durationMs ->
            // Progress updates handled via composition
        }
    }

    override fun onStart() {
        player?.let { p ->
            p.isPlaying ? p.play() : null
            p.setPlaybackSpeed(1.0f)
        }
    }

    override fun onStop() {
        player?.let { p ->
            p.pause()
        }
    }

    /**
     * Play/pause toggle
     */
    fun togglePlayPause() {
        player?.let { p ->
            if (p.playbackState == ExoPlayer.PLAYBACK_READY &&
                p.playbackState != ExoPlayer.PLAYBACK_PAUSED) {
                p.pause()
            } else {
                p.play()
            }
        }
    }

    /**
     * Seek to position in milliseconds
     */
    fun seekTo(positionMs: Long) {
        player?.let { p ->
            p.seekTo(positionMs)
        }
    }

    /**
     * Get current playback position in milliseconds
     */
    val currentPosition: Long
        get() = player?.currentPosition ?: 0

    /**
     * Get total duration in milliseconds
     */
    val totalDuration: Long
        get() = player?.duration ?: 0

    /**
     * Get playback state description
     */
    val playbackStateString: String
        get() = when (player?.playbackState) {
            ExoPlayer.PLAYBACK_PLAYING -> "Playing"
            ExoPlayer.PLAYBACK_PAUSED -> "Paused"
            ExoPlayer.PLAYBACK_END -> "Finished"
            ExoPlayer.PLAYBACK_BUFFERING -> "Buffering"
            else -> "Unknown"
        }

    /**
     * Release player resources
     */
    fun release() {
        player?.release()
        player = null
        currentUri = null
        playerView.player = null
    }

    /**
     * Set a new URI source
     */
    fun setSource(uri: Uri?) {
        if (uri == null) return

        currentUri = uri
        preparePlayer(uri)
    }

    /**
     * Get current URI
     */
    val currentUriValue: Uri?
        get() = currentUri
}

/**
 * Composable that provides ExoPlayer functionality
 */
@Composable
fun ExoPlayerWrapperComposable(
    uri: MutableState<Uri?>,
    onPlayPause: () -> Unit,
    onSeek: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val wrapperState = rememberSaveable { ExoPlayerWrapperState(uri.value) }

    // Initialize wrapper when URI changes
    val effect = remember {
        if (uri.value != null) {
            ExoPlayerWrapper(
                playerView = wrapperState.playerView,
                initialUri = uri.value
            )
        }
        Unit
    }

    // This is a simplified version - full implementation would
    // manage the player lifecycle more carefully
    Column(modifier = modifier) {
        PlayerView(context).also { playerView ->
            playerView.useController = true
            playerView.setControllerVisibilityListener(null)
        }

        PlayButton(onClick = onPlayPause)

        if (wrapperState.currentPosition > 0 || wrapperState.totalDuration > 0) {
            SeekBar(
                currentPosition = wrapperState.currentPosition,
                totalDuration = wrapperState.totalDuration,
                onSeek = onSeek
            )
        }
    }
}

/* Helper data class for remembering player state */
private data class ExoPlayerWrapperState(
    var currentPosition: Long = 0,
    var totalDuration: Long = 0,
    var playerView: android.view.View? = null
)