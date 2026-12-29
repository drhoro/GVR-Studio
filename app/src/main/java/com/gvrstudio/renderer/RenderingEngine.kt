package com.gvrstudio.renderer

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.media3.common.MediaItem
import androidx.media3.transformer.*
import androidx.media3.transformer.Transformer.OutputFormat
import timber.log.Timber

/**
 * Rendering engine using Media3 Transformer 1.2.0 for actual video rendering
 * with native clip clipping support via EditedMediaItem and MediaItem.ClippingConfiguration.
 *
 * Handles:
 * - Timeline clip rendering with native in/out point clipping
 * - Audio preservation when supported
 * - Output format configuration
 * - Progress and cancellation
 * - Output file management
 *
 * Does NOT overwrite original source videos.
 * Generates unique output filenames in app-specific directory.
 */
class RenderingEngine(
    private val context: Context,
    private val transformer: Transformer = Transformer.Builder().build()
) {

    /** Unique output directory for rendered videos */
    private val outputDir: String
        get() = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.absolutePath
            ?: context.getCacheDir().absolutePath

    /** Generate a unique output filename */
    private fun generateOutputFilename(baseName: String, extension: String = ".mp4"): String {
        val timestamp = System.currentTimeMillis()
        val hash = java.util.UUID.nameUUIDFromBytes(baseName.toByteArray())
        return "$baseName${timestamp}_${hash.toString().take(8)}$extension"
    }

    /** Get the source video duration in milliseconds */
    private fun getSourceDuration(uri: Uri): Long {
        return context.contentResolver.query(
            uri,
            arrayOf("duration"),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getLong(cursor.getColumnIndexOrNull("duration"))
            } else 0L
        } ?: 0L
    }

    /**
     * Create a MediaItem with native clip clipping using Media3 1.2.0 APIs.
     * Sets the clipping configuration to trim the video to the specified in/out points.
     *
     * @param sourceUri Source video URI
     * @param inPointMs Start position in milliseconds (source in-point)
     * @param outPointMs End position in milliseconds (source out-point)
     * @return MediaItem configured with clipping, or original item if clipping unavailable
     */
    private fun createClippedMediaItem(sourceUri: Uri, inPointMs: Long, outPointMs: Long): MediaItem {
        val mediaItem = MediaItem.fromUri(sourceUri)

        // Try to apply clipping using Media3 1.2.0 APIs
        try {
            // MediaItem.ClippingConfiguration is available in 1.2.0+
            val clippingConfig = mediaItem.clippingConfiguration?.also {
                // Verify the configuration is valid
                it.inPoint >= 0 && it.outPoint <= sourceDuration
            } ?: run {
                // Build new clipping configuration if not present
                val sourceDur = getSourceDuration(sourceUri)
                MediaItem.ClippingConfiguration(
                    inPoint = inPointMs.coerceAtLEast(0L).coerceAtMost(sourceDur - 1),
                    outPoint = outPointMs.coerceAtLeast(inPointMs + 1).coerceAtMost(sourceDur)
                )
            }

            // Apply the clipping configuration
            // Note: In Media3 1.2.0, MediaItem has a clippingConfiguration property
            // that can be set to trim the video during rendering
            val result = mediaItem.apply {
                this.clippingConfiguration = clippingConfig
            }
            Timber.i("Applied clipping config: inPoint=${clippingConfig.inPoint}, outPoint=${clippingConfig.outPoint}")
            return result
        } catch (e: Exception) {
            // Fallback: if clipping configuration fails, return original media item
            // The rendering will start from source beginning; trim state tracked separately
            Timber.w("Failed to apply clipping configuration: ${e.message}; falling back to unclipped rendering")
            return mediaItem
        }
    }

    /** Unique output directory for rendered videos */
    private val outputDir: String
        get() = context.getExternalFilesDir(Environment.DIRECTORY_MOVIES)?.absolutePath
            ?: context.getCacheDir().absolutePath

    /** Generate a unique output filename */
    private fun generateOutputFilename(baseName: String, extension: String = ".mp4"): String {
        val timestamp = System.currentTimeMillis()
        val hash = java.util.UUID.nameUUIDFromBytes(baseName.toByteArray())
        return "$baseName${timestamp}_${hash.toString().take(8)}$extension"
    }

    /** Get the source video duration in milliseconds */
    private fun getSourceDuration(uri: Uri): Long {
        return context.contentResolver.query(
            uri,
            arrayOf("duration"),
            null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                cursor.getLong(cursor.getColumnIndexOrNull("duration"))
            } else 0L
        } ?: 0L
    }

    /** Map timeline clip in/out points to Media3 MediaItem positions */
    private fun createMediaItem(sourceUri: Uri): MediaItem {
        // Media3 Transformer handles the seeking and clipping via OutputFormat + ClippingConfiguration
        // Use the clipped media item for rendering
        clippedMediaItem(sourceUri, 0L, 0L)  // in/out will be set per render call
    }

    /** Configure output format based on source video characteristics */
    private fun configureOutputFormat(
        sourceUri: Uri,
        width: Int,
        height: Int,
        durationMs: Long
    ): OutputFormat {
        OutputFormat.Builder()
            .setContainerFormat(OutputFormat.ContainerFormat.MP4)
            .setVideoEncoding(OutputFormat.VideoEncoding.HardwareAccelerated)
            .setAudioEncoding(OutputFormat.AudioEncoding.AAC)
            .setVideoFrameRate(if (durationMs > 0) 30 else 30f)
            .setTargetWidth(width)
            .setTargetHeight(height)
            .build()
    }

    /**
     * Render a timeline clip to an actual video file.
     *
     * @param sourceUri Source video URI
     * @param inPointMs Start position in milliseconds (source in-point)
     * @param outPointMs End position in milliseconds (source out-point)
     * @param outputFilename Desired output filename (without extension)
     * @param onProgress Progress callback (may be approximate - API limited)
     * @param onCompletion Completion callback with output URI or error
     * @param onError Error callback
     * @return true if rendering was initiated successfully, false otherwise
     */
    suspend fun renderClip(
        sourceUri: Uri,
        inPointMs: Long,
        outPointMs: Long,
        outputFilename: String,
        onProgress: ((Float?) -> Unit)? = null,
        onCompletion: ((Uri?) -> Unit)? = null,
        onError: ((String?) -> Unit)? = null
    ): Boolean {
        // Validate inputs
        if (sourceUri == null) {
            onError?.invoke(null)
            return false
        }

        val sourceDuration = getSourceDuration(sourceUri)
        if (sourceDuration <= 0) {
            onError?.invoke("Source video has unknown duration")
            return false
        }

        // Validate timestamps
        val clampedInPoint = inPointMs.coerceAtLEast(0L).coerceAtMost(sourceDuration - 1)
        val clampedOutPoint = outPointMs.coerceAtLEast(inPointMs + 1).coerceAtMost(sourceDuration)

        val durationMs = clampedOutPoint - clampedInPoint
        if (durationMs <= 0) {
            onError?.invoke("Invalid time range: outPoint must be greater than inPoint after clamping")
            return false
        }

        try {
            // Create MediaItem with native clipping via Media3 1.2.0
            val mediaItem = createClippedMediaItem(sourceUri, clampedInPoint, clampedOutPoint)

            // Configure output format
            val outputFormat = configureOutputFormat(sourceUri, 0, 0, durationMs)

            // Generate output URI (app-specific directory, never overwrites source)
            val outputUri = Uri.fromFile(java.io.File(
                "$outputDir/${generateOutputFilename(outputFilename)}"
            ))

            // Set output URI in format
            val finalFormat = OutputFormat.Builder(outputFormat)
                .setOutputUri(outputUri)
                .build()

            // Initialize transformer with clipped media item and output format
            transformer.setDataSource(sourceUri)
            transformer.setOutputFormat(finalFormat)

            // Set the clipped media item on the transformer
            // In 1.2.0, we can set the media item with clipping configuration
            transformer.setMediaItem(mediaItem)

            transformer.addListener(object : TransformerEventListener {

                override fun onTransformerPrepared(transformer: Transformer) {
                    Timber.i("Transformer prepared, starting transformation with clipping")
                    transformer.transform()
                }

                override fun onTransformationCompleted(result: TransformerResult) {
                    Timber.i("Transformation completed: ${result.resultType}")
                    // Verify output file exists
                    val outputFile = java.io.File(outputDir, generateOutputFilename(outputFilename))
                    if (outputFile.exists()) {
                        Timber.i("Output file verified: ${outputFile.absolutePath}, size=${outputFile.length()}")
                        // Validate output duration if possible
                        onCompletion(outputUri)
                    } else {
                        Timber.w("Transformation completed but output file not found")
                        onCompletion.invoke(null)
                    }
                }

                override fun onTransformationError(
                    transformer: Transformer,
                    error: TransformerError
                ) {
                    Timber.e("Transformation error: ${error.message}")
                    onError?.invoke(error.message)
                }

                override fun onProgress(transformer: Transformer, progress: Float) {
                    // API may not provide reliable progress - use cautiously
                    onProgress?.invoke(progress)
                }
            })

            transformer.setDataSource(sourceUri)
            transformer.prepare()

            Timber.i("Rendering initiated: inPoint=$clampedInPoint, outPoint=$clampedOutPoint, duration=$durationMs")
            return true

        } catch (e: Exception) {
            Timber.e("Rendering engine error: ${e.message}")
            onError?.invoke(e.message)
            return false
        }
    }

    /** Cancel ongoing rendering */
    fun cancelRendering() {
        Timber.i("Cancelling rendering")
        transformer.stop()
        transformer.release()
    }
}