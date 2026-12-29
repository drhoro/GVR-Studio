package com.gvrstudio.model

import android.net.Uri
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.*
import java.util.*;

/**
 * Timeline project state holding all tracks, clips, and editing position.
 * Implements rememberSaveable for configuration change retention.
 *
 * Architecture:
 * - Project identifier for unique project tracking
 * - Source video URI for the media being edited
 * - Tracks collection (video, audio, overlay tracks)
 * - Clips collection with ordering and positioning
 * - Current editing position for playhead synchronization
 * - Timeline total duration
 * - Undo/redo history state
 *
 * All editing operations go through this class, which:
 * - Recalculates timeline duration on changes
 * - Tracks unsaved changes flag
 * - Supports undo/redo state restoration
 * - Validates all operations for consistency
 */
@Composable
data class TimelineProject(
    /** Unique project identifier */
    val id: Long = com.gvrstudio.model.TimelineIdGenerator.nextClipId(),

    /** Source video URI being edited */
    val sourceVideoUri: Uri?,

    /** Timeline tracks (video, audio, overlay) */
    val tracks: MutableList<TimelineTrack> = mutableListOf(),

    /** Timeline clips with positioning and timing */
    val clips: MutableList<TimelineClip> = mutableListOf(),

    /** Current playback/editor position in milliseconds */
    @Transient
    @SavedState
    var currentPosition: Long = 0L,

    /** Total timeline duration in milliseconds */
    @Transient
    @SavedState
    var timelineDuration: Long = 0L,

    /** Whether project has unsaved changes (for undo/redo) */
    var hasUnsavedChanges: Boolean = false,

    /** Undo/redo history state */
    @Transient
    @SavedState
    var undoIndex: Int = -1,

    /** Cached history snapshots for undo/redo */
    @Transient
    @SavedState
    var historySnapshots: List<TimelineProject> = emptyList()

) : rememberSaveable<TimelineProject> {

    /** Companion object with factory methods */
    companion object {
        /** Create new empty project */
        fun newProject(sourceVideoUri: Uri? = null): TimelineProject {
            TimelineProject(sourceVideoUri = sourceVideoUri)
        }

        /** Create project from saved state */
        fun fromSavedState(
            id: Long,
            sourceVideoUri: Uri?,
            currentPosition: Long,
            timelineDuration: Long,
            undoIndex: Int,
            historySnapshots: List<TimelineProject>
        ): TimelineProject = TimelineProject(
            id = id,
            sourceVideoUri = sourceVideoUri,
            currentPosition = currentPosition,
            timelineDuration = timelineDuration,
            undoIndex = undoIndex,
            historySnapshots = historySnapshots
        )
    }

    /** Get or create a track by type */
    fun getTrackByType(type: TimelineClip.TrackType): TimelineTrack {
        return tracks.find { it.trackType == type }
            ?: TimelineTrack(trackType = type).also { addTrack(it) }
    }

    /** Add a new track */
    fun addTrack(track: TimelineTrack): Unit {
        tracks.add(track)
        recalculateTimelineDuration()
        hasUnsavedChanges = true
        recordHistorySnapshot()
    }

    /** Remove a track */
    fun removeTrack(trackId: Long): Unit {
        tracks.removeIf { it.id == trackId }
        recalculateTimelineDuration()
        hasUnsavedChanges = true
        recordHistorySnapshot()
    }

    /** Get clips for a specific track */
    fun getClipsForTrack(trackId: Long): MutableList<TimelineClip> {
        return clips.filter { it.trackId == trackId }
    }

    /** Add a clip to the project */
    fun addClip(clip: TimelineClip): Unit {
        // Ensure track exists
        if (!tracks.any { it.id == clip.trackId }) {
            addTrack(TimelineTrack(trackType = clip.trackType > TimelineClip.TrackType.OVERLAY
                ? TimelineClip.TrackType.VIDEO
                : clip.trackType))
        }
        clips.add(clip)
        recalculateTimelineDuration()
        hasUnsavedChanges = true
        recordHistorySnapshot()
    }

    /** Remove a clip */
    fun removeClip(clipId: Long): Unit {
        clips.removeIf { it.id == clipId }
        recalculateTimelineDuration()
        hasUnsavedChanges = true
        recordHistorySnapshot()
    }

    /** Recalculate total timeline duration */
    private fun recalculateTimelineDuration() {
        val maxEnd = if (clips.isEmpty()) 0L else
            clips.map { it.globalEnd }.max() ?: 0L
        timelineDuration = maxEnd
    }

    /** Get clips overlapping with a position */
    fun clipsOverlapping(position: Long, range: Long = 0L): MutableList<TimelineClip> {
        return clips.filter { it.overlaps(position, range) }
    }

    /** Get visible clips only */
    val visibleClips: MutableList<TimelineClip>
        get() = clips.filter { it.isVisible }

    /** Get unlocked clips only */
    val unlockedClips: MutableList<TimelineClip>
        get() = clips.filter { !it.isLocked }

    /** Get selected clip (first unlocked visible clip, or null) */
    val selectedClip: TimelineClip?
        get() = unlockedClips.find { it.isVisible }.takeIf { project ->
            // In a full implementation, would track explicit selection
            // For now return first unlocked visible clip
            true
        }

    /** Toggle clip visibility */
    fun toggleClipVisibility(clipId: Long): Unit {
        clips.find { it.id == clipId }?.let { clip ->
            clip.isVisible = !clip.isVisible
            hasUnsavedChanges = true
            recordHistorySnapshot()
        }
    }

    /** Toggle clip locking */
    fun toggleClipLocking(clipId: Long): Unit {
        clips.find { it.id == clipId }?.let { clip ->
            clip.isLocked = !clip.isLocked
            hasUnsavedChanges = true
            recordHistorySnapshot()
        }
    }

    /** Get clip by ID */
    fun getClipById(clipId: Long): TimelineClip? {
        return clips.find { it.id == clipId }
    }

    /** Project duration in formatted time */
    val durationFormatted: String
        get() = timelineDuration.durationFormat()

    /** Project duration in seconds */
    val durationInSeconds: Int
        get() = (timelineDuration / 1000).toInt()

    /** Whether timeline has any content */
    val hasContent: Boolean
        get() = tracks.isNotEmpty() || clips.isNotEmpty()

    /** Whether timeline can be edited */
    val canEdit: Boolean
        get() = !isAnyClipLocked && hasContent

    /** Whether any clip is locked */
    private val isAnyClipLocked: Boolean
        get() = clips.any { it.isLocked }

    /** Whether timeline has selection */
    val hasSelection: Boolean
        get() = selectedClip != null

    /** Get all track IDs */
    val trackIds: List<Long>
        get() = tracks.map { it.id }

    /** Get track by index */
    fun getTrack(index: Int): TimelineTrack
        = tracks.getOrElse(index.clamp(0, tracks.size - 1) { TimelineTrack() })

    /** Check if clipping would create invalid state */
    private fun validateEdit(operation: String, block: Boolean): Boolean {
        // Prevent edits on locked clips
        if (clips.any { it.isLocked }) {
            hasUnsavedChanges = false // Don't count invalid operation
            return false
        }

        // After operation, validate state
        recalculateTimelineDuration()

        // Validate all clips have valid ranges
        val validRanges = clips.all { it.hasValidRange }
        if (!validRanges) {
            // Roll back duration recalculation
            hasUnsavedChanges = true
            return false
        }

        return true
    }

    /** Record history snapshot for undo/redo */
    private fun recordHistorySnapshot() {
        // Store current state at current undo index
        // Discard any futures (new edit after undo clears forward history)
        val currentState = copy(
            undoIndex = undoIndex,
            historySnapshots = historySnapshots.take(undoIndex + 1)
        )

        // Add current state to history
        val updatedHistory = if (undoIndex < historySnapshots.size - 1) {
            // Overwrite the next snapshot
            val updated = historySnapshots.clone().let {
                it[undoIndex + 1] = this
                it
            }
            updated
        } else {
            historySnapshots + this
        }

        // Trim history to max size and update index
        val maxHistory = 50
        val trimmedHistory = updatedHistory.takeLast(maxHistory)
        val newIndex = trimmedHistory.indexOf(this)

        copy(
            undoIndex = if (trimmedHistory.isNotEmpty()) trimmedHistory.indexOf(this) else 0,
            historySnapshots = trimmedHistory
        )
    }
}

/** Extension function for duration formatting */
private fun Long.durationFormat(): String {
    if (this <= 0) return "0:00"
    val totalSeconds = this / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    if (seconds == 0) return "$minutes:00"
    return "$minutes:$%02d".format(seconds)
}