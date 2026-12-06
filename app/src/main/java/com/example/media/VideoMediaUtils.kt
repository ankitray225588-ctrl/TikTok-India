package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

private const val TAG = "VideoMediaUtils"

data class ProbedVideoInfo(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val isVideo: Boolean,
    val coverFramePaths: List<String>
)

object VideoMediaUtils {

    suspend fun probeVideoAndExtractCovers(
        context: Context,
        uri: Uri,
        frameCount: Int = 5
    ): ProbedVideoInfo = withContext(Dispatchers.IO) {
        val mime = runCatching { context.contentResolver.getType(uri) }.getOrNull()
        val isLikelyImage = mime?.startsWith("image/") == true
        if (isLikelyImage) {
            return@withContext ProbedVideoInfo(
                durationMs = 10_000L,
                width = 0,
                height = 0,
                isVideo = false,
                coverFramePaths = emptyList()
            )
        }

        val retriever = MediaMetadataRetriever()
        val coverPaths = mutableListOf<String>()
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.coerceAtLeast(1000L)
                ?: 10_000L
            val width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 0
            val height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 0

            val coverDir = File(context.cacheDir, "reel_covers").apply {
                if (!exists()) mkdirs()
            }
            // Clear stale temporary cover thumbnails before extracting fresh ones
            coverDir.listFiles()?.forEach { runCatching { it.delete() } }

            val steps = frameCount.coerceIn(1, 6)
            for (i in 0 until steps) {
                val ratio = if (steps == 1) 0.25 else i.toDouble() / steps.toDouble()
                val timeUs = (durationMs * ratio).toLong().coerceIn(0L, durationMs - 100L) * 1000L
                val rawBitmap = runCatching {
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                }.getOrNull()
                if (rawBitmap != null) {
                    val outFile = File(coverDir, "cover_${System.currentTimeMillis()}_$i.jpg")
                    runCatching {
                        FileOutputStream(outFile).use { fos ->
                            rawBitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                        }
                        coverPaths.add(outFile.absolutePath)
                    }
                    rawBitmap.recycle()
                }
            }

            ProbedVideoInfo(
                durationMs = durationMs,
                width = width,
                height = height,
                isVideo = true,
                coverFramePaths = coverPaths
            )
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to probe video metadata for $uri", t)
            ProbedVideoInfo(
                durationMs = 12_000L,
                width = 0,
                height = 0,
                isVideo = mime?.startsWith("video/") == true || uri.toString().endsWith(".mp4", true),
                coverFramePaths = coverPaths
            )
        } finally {
            runCatching { retriever.release() }
        }
    }
}

object VideoTrimmer {

    fun trimVideoToCache(
        context: Context,
        sourceUri: Uri,
        startMs: Long,
        endMs: Long
    ): Uri? {
        if (endMs <= startMs + 300L) return null

        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        val outDir = File(context.cacheDir, "trimmed_videos").apply { if (!exists()) mkdirs() }
        val outFile = File(outDir, "trimmed_${System.currentTimeMillis()}.mp4")

        return try {
            extractor.setDataSource(context, sourceUri, null)
            val trackCount = extractor.trackCount
            if (trackCount <= 0) return null

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val indexMap = HashMap<Int, Int>(trackCount)
            var maxInputSize = 256 * 1024

            for (i in 0 until trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    indexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxInputSize = maxOf(maxInputSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }

            if (indexMap.isEmpty()) return null

            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(context, sourceUri)
                val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                    ?.toIntOrNull()
                if (rotation != null) {
                    muxer.setOrientationHint(rotation)
                }
            }
            runCatching { retriever.release() }

            muxer.start()
            val startUs = startMs.coerceAtLeast(0L) * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val buffer = ByteBuffer.allocate(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()
            var sharedBasePts: Long? = null

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) {
                    break
                }
                val sampleTimeUs = extractor.sampleTime
                if (sampleTimeUs < 0) break
                if (endUs > 0 && sampleTimeUs > endUs) {
                    break
                }
                val trackIndex = extractor.sampleTrackIndex
                val dstTrack = indexMap[trackIndex]
                if (dstTrack != null) {
                    val base = sharedBasePts ?: sampleTimeUs.also { sharedBasePts = it }
                    bufferInfo.presentationTimeUs = (sampleTimeUs - base).coerceAtLeast(0L)
                    bufferInfo.flags = extractor.sampleFlags
                    muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                }
                extractor.advance()
            }

            muxer.stop()
            if (outFile.exists() && outFile.length() > 1024L) Uri.fromFile(outFile) else null
        } catch (t: Throwable) {
            Log.w(TAG, "Trimming failed; falling back to source URI", t)
            runCatching { outFile.delete() }
            null
        } finally {
            runCatching { muxer?.release() }
            runCatching { extractor.release() }
        }
    }
}
