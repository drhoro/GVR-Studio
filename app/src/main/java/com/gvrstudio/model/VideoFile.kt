package com.gvrstudio.model

import android.net.Uri
import androidx.compose.runtime.saveable.rememberSaveable

data class VideoFile(
    val uri: Uri,
    val filename: String,
    val durationMs: Long,
    val resolution: String,
    val fileSize: Long,
    val mimeType: String
) : rememberSaveable {

    companion object {
        @Composable
        fun createFromUri(
            context: android.content.Context,
            uri: Uri?
        ): VideoFile? = uri?.let { u ->
            try {
                val resolver = context.contentResolver
                val displayName = resolver.query(
                    u, null, null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(
                            cursor.getColumnIndexOrThrow(
                                android.provider.MediaStore.Video.VideoColumns.DISPLAY_NAME
                            )
                        )
                    } else "unknown_video"
                }

                val title = resolver.query(
                    u, null, null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(
                            cursor.getColumnIndexOrThrow(
                                android.provider.MediaStore.Video.VideoColumns.TITLE
                            )
                        )
                    } else displayName
                }

                val duration = resolver.query(
                    u, null, null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                android.provider.MediaStore.Video.VideoColumns.DURATION
                            )
                        ) ?: 0L
                    } else 0L
                }

                val resolutionPair = resolver.query(
                    u, null, null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        Pair(
                            cursor.getInt(
                                cursor.getColumnIndexOrThrow(
                                    android.provider.MediaStore.Video.VideoColumns.WIDTH
                                )
                            ),
                            cursor.getInt(
                                cursor.getColumnIndexOrThrow(
                                    android.provider.MediaStore.Video.VideoColumns.HEIGHT
                                )
                            )
                        )
                    } else Pair(0, 0)
                }

                val size = resolver.query(
                    u, null, null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getLong(
                            cursor.getColumnIndexOrThrow(
                                android.provider.MediaStore.Video.VideoColumns.SIZE
                            )
                        )
                    } else 0L
                }

                val mime = resolver.query(
                    u, null, null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        cursor.getString(
                            cursor.getColumnIndexOrThrow(
                                android.provider.MediaStore.Video.VideoColumns.MIME_TYPE
                            )
                        )
                    } else "video/unknown"
                }

                VideoFile(
                    uri = u,
                    filename = displayName ?: "unknown_video",
                    durationMs = duration,
                    resolution = "${resolutionPair.first}x${resolutionPair.second}",
                    fileSize = size,
                    mimeType = mime ?: "video/unknown"
                )
            } catch (e: Exception) {
                // Fallback with minimal info from URI
                val lastSegment = uri.lastPathSegment ?: "unknown"
                VideoFile(
                    uri = uri!!,
                    filename = lastSegment,
                    durationMs = 0L,
                    resolution = "0x0",
                    fileSize = 0L,
                    mimeType = "video/unknown"
                )
            }
        }
    }
}