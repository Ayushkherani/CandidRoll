package com.candidroll.app.camera.burst

import android.graphics.PixelFormat
import android.media.AudioManager
import android.media.MediaActionSound
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.candidroll.app.data.model.ResolutionTier
import com.candidroll.app.data.model.ShutterSoundProfile
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Zero-Shutter-Lag (ZSL) 3-frame circular ring buffer fed by CameraX ImageAnalysis
 * (STRATEGY_KEEP_ONLY_LATEST, OUTPUT_IMAGE_FORMAT_RGBA_8888).
 */
class BurstCaptureManager {

    data class BurstCaptureBatch(
        val frames: List<RawBurstCapture>,
        val latencyMs: Long
    )

    private class RingSlot(
        var argb: IntArray = IntArray(0),
        var width: Int = 0,
        var height: Int = 0,
        var rotationDegrees: Int = 0,
        var timestampNs: Long = 0L
    )

    val analysisExecutor: ExecutorService = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "CandidRoll-ZSL-Analysis").apply {
            priority = Thread.NORM_PRIORITY
        }
    }

    private val bufferLock = Any()
    private val slots = Array(RING_BUFFER_CAPACITY) { RingSlot() }
    private var writeIndex = 0
    private var populatedCount = 0
    private var generationId = 0L

    // Reused exclusively on the single-thread analysisExecutor to eliminate per-frame allocations
    private var scratchRowBytes = ByteArray(0)
    private var scratchArgb = IntArray(0)

    @Volatile
    private var shutterSound: MediaActionSound? = null

    init {
        analysisExecutor.execute {
            try {
                shutterSound = MediaActionSound().apply {
                    load(MediaActionSound.SHUTTER_CLICK)
                }
            } catch (_: Exception) {
            }
        }
    }

    fun createAnalyzer(resolutionTierProvider: () -> ResolutionTier): ImageAnalysis.Analyzer {
        return ImageAnalysis.Analyzer { imageProxy ->
            try {
                ingestFrame(imageProxy, resolutionTierProvider().maxLongEdgePx)
            } finally {
                imageProxy.close()
            }
        }
    }

    fun playShutterSound(profile: ShutterSoundProfile = ShutterSoundProfile.MECHANICAL_LEAF) {
        if (profile == ShutterSoundProfile.SILENT) return
        try {
            when (profile) {
                ShutterSoundProfile.MECHANICAL_LEAF -> {
                    val sound = shutterSound ?: MediaActionSound().also {
                        it.load(MediaActionSound.SHUTTER_CLICK)
                        shutterSound = it
                    }
                    sound.play(MediaActionSound.SHUTTER_CLICK)
                }

                ShutterSoundProfile.PLASTIC_DISPOSABLE -> {
                    ToneGenerator(AudioManager.STREAM_SYSTEM, 75).apply {
                        startTone(ToneGenerator.TONE_PROP_ACK, 45)
                        analysisExecutor.execute {
                            Thread.sleep(90L)
                            release()
                        }
                    }
                }

                ShutterSoundProfile.CCD_BEEP -> {
                    ToneGenerator(AudioManager.STREAM_SYSTEM, 80).apply {
                        startTone(ToneGenerator.TONE_PROP_BEEP, 85)
                        analysisExecutor.execute {
                            Thread.sleep(130L)
                            release()
                        }
                    }
                }

                ShutterSoundProfile.SILENT -> Unit
            }
        } catch (_: Exception) {
        }
    }

    /**
     * Quickly estimates average luma (0..255) from the latest ZSL frame for Auto Fill-Flash decisions.
     */
    fun latestSceneLuma(): Double {
        return synchronized(bufferLock) {
            if (populatedCount == 0) return@synchronized 128.0
            val latestIdx = (writeIndex - 1 + RING_BUFFER_CAPACITY) % RING_BUFFER_CAPACITY
            val slot = slots[latestIdx]
            val pixelCount = slot.width * slot.height
            if (pixelCount <= 0 || slot.argb.size < pixelCount) return@synchronized 128.0
            val stride = (pixelCount / 256).coerceAtLeast(1)
            var sum = 0L
            var samples = 0
            var i = 0
            while (i < pixelCount) {
                val px = slot.argb[i]
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF
                sum += (77 * r + 150 * g + 29 * b) ushr 8
                samples++
                i += stride
            }
            if (samples > 0) sum.toDouble() / samples.toDouble() else 128.0
        }
    }

    fun resetBuffer() {
        synchronized(bufferLock) {
            generationId++
            writeIndex = 0
            populatedCount = 0
            for (slot in slots) {
                slot.width = 0
                slot.height = 0
                slot.rotationDegrees = 0
                slot.timestampNs = 0L
            }
        }
    }

    fun currentFrameCount(): Int = synchronized(bufferLock) { populatedCount }

    /**
     * Copies up to the latest 3 frames from the circular ZSL ring buffer in memory
     * without waiting for camera HAL capture callbacks.
     */
    fun captureZslBatch(): BurstCaptureBatch {
        val startNs = SystemClock.elapsedRealtimeNanos()
        val copied = synchronized(bufferLock) {
            if (populatedCount == 0) {
                emptyList()
            } else {
                val count = populatedCount.coerceAtMost(RING_BUFFER_CAPACITY)
                val oldestIdx = (writeIndex - count + RING_BUFFER_CAPACITY) % RING_BUFFER_CAPACITY
                buildList(count) {
                    for (offset in 0 until count) {
                        val slot = slots[(oldestIdx + offset) % RING_BUFFER_CAPACITY]
                        val pixelCount = slot.width * slot.height
                        if (pixelCount > 0 && slot.argb.size >= pixelCount) {
                            add(
                                RawBurstCapture(
                                    index = offset,
                                    argb = slot.argb.copyOf(pixelCount),
                                    width = slot.width,
                                    height = slot.height,
                                    rotationDegrees = slot.rotationDegrees,
                                    timestampNs = slot.timestampNs
                                )
                            )
                        }
                    }
                }
            }
        }
        val elapsedMs = ((SystemClock.elapsedRealtimeNanos() - startNs) / 1_000_000L).coerceAtLeast(1L)
        return BurstCaptureBatch(frames = copied, latencyMs = elapsedMs)
    }

    private fun ingestFrame(image: ImageProxy, maxLongEdgePx: Int) {
        if (image.format != PixelFormat.RGBA_8888) return
        val srcW = image.width
        val srcH = image.height
        if (srcW <= 0 || srcH <= 0) return

        val captureGeneration = synchronized(bufferLock) { generationId }

        val plane = image.planes[0]
        val buffer = plane.buffer
        buffer.rewind()
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        if (pixelStride < 3) return

        val maxSrcSide = max(srcW, srcH)
        val dstW: Int
        val dstH: Int
        if (maxSrcSide > maxLongEdgePx) {
            val scale = maxLongEdgePx.toFloat() / maxSrcSide.toFloat()
            dstW = (srcW * scale).roundToInt().coerceAtLeast(64)
            dstH = (srcH * scale).roundToInt().coerceAtLeast(64)
        } else {
            dstW = srcW
            dstH = srcH
        }

        val dstCount = dstW * dstH
        if (scratchArgb.size < dstCount) {
            scratchArgb = IntArray(dstCount)
        }

        val minFrameBytes = (srcH - 1) * rowStride + srcW * pixelStride
        if (buffer.remaining() < minFrameBytes) return

        val neededRowBytes = srcW * pixelStride
        if (scratchRowBytes.size < neededRowBytes) {
            scratchRowBytes = ByteArray(neededRowBytes)
        }

        if (dstW == srcW && dstH == srcH) {
            var dstIdx = 0
            for (y in 0 until srcH) {
                buffer.position(y * rowStride)
                buffer.get(scratchRowBytes, 0, neededRowBytes)
                var srcOffset = 0
                for (x in 0 until srcW) {
                    val r = scratchRowBytes[srcOffset].toInt() and 0xFF
                    val g = scratchRowBytes[srcOffset + 1].toInt() and 0xFF
                    val b = scratchRowBytes[srcOffset + 2].toInt() and 0xFF
                    scratchArgb[dstIdx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    srcOffset += pixelStride
                }
            }
        } else {
            var lastSrcY = -1
            var dstIdx = 0
            for (dy in 0 until dstH) {
                val srcY = (dy * srcH) / dstH
                if (srcY != lastSrcY) {
                    buffer.position(srcY * rowStride)
                    buffer.get(scratchRowBytes, 0, neededRowBytes)
                    lastSrcY = srcY
                }
                for (dx in 0 until dstW) {
                    val srcX = (dx * srcW) / dstW
                    val srcOffset = srcX * pixelStride
                    val r = scratchRowBytes[srcOffset].toInt() and 0xFF
                    val g = scratchRowBytes[srcOffset + 1].toInt() and 0xFF
                    val b = scratchRowBytes[srcOffset + 2].toInt() and 0xFF
                    scratchArgb[dstIdx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        val rotation = image.imageInfo.rotationDegrees
        val timestampNs = image.imageInfo.timestamp

        synchronized(bufferLock) {
            if (captureGeneration != generationId) return
            val slot = slots[writeIndex]
            if (slot.argb.size < dstCount) {
                slot.argb = IntArray(dstCount)
            }
            System.arraycopy(scratchArgb, 0, slot.argb, 0, dstCount)
            slot.width = dstW
            slot.height = dstH
            slot.rotationDegrees = rotation
            slot.timestampNs = timestampNs

            writeIndex = (writeIndex + 1) % RING_BUFFER_CAPACITY
            if (populatedCount < RING_BUFFER_CAPACITY) {
                populatedCount++
            }
        }
    }

    private companion object {
        const val RING_BUFFER_CAPACITY = 3
    }
}
