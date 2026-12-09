package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ProbedMediaInfo(
    val displayName: String,
    val durationMs: Long,
    val width: Int,
    val height: Int,
)

object ThumbnailExtractor {

    suspend fun probeVideo(context: Context, uri: Uri): ProbedMediaInfo =
        withContext(Dispatchers.IO) {
            val displayName = queryDisplayName(context, uri) ?: "BloodStrike_Clip.mp4"
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val dur = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()
                    ?.coerceAtLeast(1000L) ?: 10_000L
                val w = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 1080
                val h = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 1920
                ProbedMediaInfo(
                    displayName = displayName,
                    durationMs = dur,
                    width = w,
                    height = h,
                )
            } catch (_: Throwable) {
                ProbedMediaInfo(
                    displayName = displayName,
                    durationMs = 10_000L,
                    width = 1080,
                    height = 1920,
                )
            } finally {
                runCatching { retriever.release() }
            }
        }

    suspend fun queryAudioDisplayName(context: Context, uri: Uri): String =
        withContext(Dispatchers.IO) {
            queryDisplayName(context, uri) ?: "Custom_Phonk_Beat.mp3"
        }

    suspend fun extractFilmstrip(
        context: Context,
        uri: Uri,
        durationMs: Long,
        frameCount: Int = 6,
    ): List<Bitmap> = withContext(Dispatchers.IO) {
        val frames = mutableListOf<Bitmap>()
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val safeDuration = durationMs.coerceAtLeast(1000L)
            val stepUs = (safeDuration * 1000L) / frameCount.coerceAtLeast(1)
            for (i in 0 until frameCount) {
                val timeUs = (i * stepUs + stepUs / 2L).coerceAtMost(safeDuration * 1000L)
                val raw = retriever.getFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                )
                if (raw != null) {
                    val scaled = Bitmap.createScaledBitmap(raw, 160, 90, true)
                    if (scaled !== raw) raw.recycle()
                    frames += scaled
                }
            }
        } catch (_: Throwable) {
            // Gracefully return any frames already extracted
        } finally {
            runCatching { retriever.release() }
        }
        frames
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        }.getOrNull()
    }
}
