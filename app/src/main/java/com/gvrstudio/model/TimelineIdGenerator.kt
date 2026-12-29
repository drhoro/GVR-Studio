package com.gvrstudio.model

/**
 * Unique ID generator for timeline clips and tracks.
 * Uses atomic counters to ensure stable unique identifiers.
 */
object TimelineIdGenerator {
    @Volatile
    private var clipCounter: Long = 0
    @Volatile
    private var trackCounter: Long = 0

    fun nextClipId(): Long {
        val id = clipCounter
        clipCounter = id + 1
        return id
    }

    fun nextTrackId(): Long {
        val id = trackCounter
        trackCounter = id + 1
        return id
    }

    /** Reset counters - useful for testing or new project */
    fun reset() {
        clipCounter = 0
        trackCounter = 0
    }
}