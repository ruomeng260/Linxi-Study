package com.apps.adrcotfas.goodtime.study

import android.graphics.ImageFormat
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.SystemClock
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

internal const val VIDEO_WIDTH = 384
internal const val VIDEO_HEIGHT = 448

/** The two halves share one timestamp, including during seeks or dropped display frames. */
internal suspend fun playCompanionVideo(
    pack: CompanionPack, name: String,
    display: suspend (IntArray, Long, Long) -> Unit,
) = withContext(Dispatchers.Default) {
    val extractor = MediaExtractor()
    try {
        extractor.setDataSource(pack.source("travel/video/$name.mp4"))
        extractor.selectTrack(0)
        val format = extractor.getTrackFormat(0)
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
        val decoder = MediaCodec.createDecoderByType(requireNotNull(format.getString(MediaFormat.KEY_MIME)))
        try {
            decoder.configure(format, null, null, 0)
            decoder.start()
            val matte = MatteFrame()
            val info = MediaCodec.BufferInfo()
            var inputEnded = false
            val duration = format.getLong(MediaFormat.KEY_DURATION) / 1000
            var clockStart = -1L
            while (true) {
                currentCoroutineContext().ensureActive()
                if (!inputEnded) {
                    val index = decoder.dequeueInputBuffer(1_000)
                    if (index >= 0) {
                        val size = extractor.readSampleData(requireNotNull(decoder.getInputBuffer(index)), 0)
                        inputEnded = size < 0
                        if (inputEnded) decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        else {
                            decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
                            extractor.advance()
                        }
                    }
                }
                val index = decoder.dequeueOutputBuffer(info, 5_000)
                if (index < 0) continue
                val time = info.presentationTimeUs / 1000
                try {
                    if (info.size > 0) {
                        // Decode the first frame before starting the playback clock. Always land on
                        // the closing pose, even when a tablet misses a presentation deadline.
                        if (clockStart < 0 || duration - time <= 45L ||
                            SystemClock.uptimeMillis() - (clockStart + time) <= 40L) {
                            requireNotNull(decoder.getOutputImage(index)).use(matte::read)
                            if (clockStart < 0) clockStart = SystemClock.uptimeMillis() - time
                            delay((clockStart + time - SystemClock.uptimeMillis()).coerceAtLeast(0))
                            val paused = withContext(Dispatchers.Main.immediate) {
                                val before = SystemClock.uptimeMillis()
                                display(matte.pixels, time, duration - time)
                                SystemClock.uptimeMillis() - before
                            }
                            if (paused > 45L) clockStart += paused
                        }
                    }
                } finally {
                    decoder.releaseOutputBuffer(index, false)
                }
                if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
            }
            if (clockStart >= 0) delay((clockStart + duration -
                SystemClock.uptimeMillis()).coerceAtLeast(0))
        } finally {
            decoder.release()
        }
    } finally {
        extractor.release()
    }
}

private class MatteFrame {
    val pixels = IntArray(VIDEO_WIDTH * VIDEO_HEIGHT)
    private val buffer = Array(3) { ByteArray(0) }

    fun read(image: Image) {
        require(image.format == ImageFormat.YUV_420_888)
        val rect = image.cropRect
        require(rect.width() == VIDEO_WIDTH && rect.height() == 2 * VIDEO_HEIGHT)
        val planes = image.planes
        planes.forEachIndexed { i, plane ->
            val bytes = plane.buffer
            val size = bytes.remaining()
            if (buffer[i].size < size) buffer[i] = ByteArray(size)
            bytes.get(buffer[i], 0, size)
        }
        val (ys, us, vs) = buffer
        val yStride = planes[0].rowStride
        val uStep = planes[1].pixelStride
        val vStep = planes[2].pixelStride
        val matteOffset = VIDEO_HEIGHT * yStride
        var pixel = 0
        for (row in rect.top until rect.top + VIDEO_HEIGHT) {
            var yi = row * yStride + rect.left
            val uRow = (row / 2) * planes[1].rowStride
            val vRow = (row / 2) * planes[2].rowStride
            for (x in rect.left until rect.right) {
                val level = (ys[yi + matteOffset].toInt() and 255) - 16
                // H.264 quantisation leaves faint, independently coloured dots on clear pixels.
                pixels[pixel++] = if (level <= 6) 0 else {
                    val a = ((level * 255 + 109) / 219).coerceAtMost(255)
                    val y = 298 * ((ys[yi].toInt() and 255) - 16) + 128
                    val u = (us[uRow + (x / 2) * uStep].toInt() and 255) - 128
                    val v = (vs[vRow + (x / 2) * vStep].toInt() and 255) - 128
                    val r = ((y + 409 * v) shr 8).coerceIn(0, 255)
                    val g = ((y - 100 * u - 208 * v) shr 8).coerceIn(0, 255)
                    val b = ((y + 516 * u) shr 8).coerceIn(0, 255)
                    (a shl 24) or (r shl 16) or (g shl 8) or b
                }
                yi++
            }
        }
    }
}
