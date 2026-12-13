package com.candidroll.app.camera.burst

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import androidx.exifinterface.media.ExifInterface
import com.candidroll.app.data.model.MergeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

class BurstMerger {

    private data class AlignedPartner(
        val sample: BurstAnalysisSample,
        val shiftX: Int,
        val shiftY: Int
    )

    /**
     * Selects the sharpest anchor frame, performs center-crop translation alignment,
     * and averages aligned frames via bit-shifted IntArray arithmetic in pure Kotlin.
     */
    suspend fun mergeBurst(
        samples: List<BurstAnalysisSample>,
        isFrontCamera: Boolean,
        captureLatencyMs: Long,
        mergeMode: MergeMode = MergeMode.AUTO_LOW_LIGHT
    ): BurstMergeResult = withContext(Dispatchers.Default) {
        require(samples.isNotEmpty()) { "Burst samples cannot be empty" }

        val anchor = samples.maxBy { it.totalScore }
        val w = anchor.raw.width
        val h = anchor.raw.height
        val pixelCount = w * h

        val scoreInfos = samples.map {
            BurstFrameDebugInfo(
                index = it.raw.index,
                sharpnessScore = it.sharpnessScore,
                exposureScore = it.exposureScore,
                totalScore = it.totalScore
            )
        }

        val skipForMode = when (mergeMode) {
            MergeMode.OFF_SINGLE_FRAME -> "Single-frame mode"
            MergeMode.AUTO_LOW_LIGHT -> if (anchor.meanLuma >= LOW_LIGHT_LUMA_THRESHOLD) {
                "Auto bright-light single frame (${anchor.meanLuma.roundToInt()} luma)"
            } else {
                null
            }
            MergeMode.ALWAYS_3_FRAME -> null
        }

        if (samples.size == 1 || skipForMode != null) {
            val oriented = rotateAndMirrorArgb(
                src = anchor.raw.argb,
                width = w,
                height = h,
                rotationDegrees = anchor.raw.rotationDegrees,
                mirrorHorizontal = isFrontCamera
            )
            return@withContext BurstMergeResult(
                mergedArgb = oriented.argb,
                width = oriented.width,
                height = oriented.height,
                bestFrameIndex = anchor.raw.index,
                frameScores = scoreInfos,
                wasMerged = false,
                mergeNote = skipForMode ?: "Single-frame ZSL capture",
                captureLatencyMs = captureLatencyMs
            )
        }

        // Center-crop translation alignment against anchor for up to 2 partners
        val alignedPartners = samples
            .asSequence()
            .filter { candidate ->
                candidate.raw.index != anchor.raw.index &&
                    candidate.raw.width == w &&
                    candidate.raw.height == h &&
                    candidate.width == anchor.width &&
                    candidate.height == anchor.height
            }
            .mapNotNull { candidate -> alignCenterCrop(anchor, candidate, w, h) }
            .take(2)
            .toList()

        if (alignedPartners.isEmpty()) {
            val oriented = rotateAndMirrorArgb(
                src = anchor.raw.argb,
                width = w,
                height = h,
                rotationDegrees = anchor.raw.rotationDegrees,
                mirrorHorizontal = isFrontCamera
            )
            return@withContext BurstMergeResult(
                mergedArgb = oriented.argb,
                width = oriented.width,
                height = oriented.height,
                bestFrameIndex = anchor.raw.index,
                frameScores = scoreInfos,
                wasMerged = false,
                mergeNote = "Best sharp frame (high motion skipped merge)",
                captureLatencyMs = captureLatencyMs
            )
        }

        val anchorPixels = anchor.raw.argb
        val outPixels = IntArray(pixelCount)

        if (alignedPartners.size == 1) {
            val partner = alignedPartners[0]
            val pPixels = partner.sample.raw.argb
            val sx = partner.shiftX
            val sy = partner.shiftY

            for (y in 0 until h) {
                val rowOffset = y * w
                val py = (y + sy).coerceIn(0, h - 1)
                val pRowOffset = py * w
                for (x in 0 until w) {
                    val idx = rowOffset + x
                    val aPx = anchorPixels[idx]
                    val aR = (aPx ushr 16) and 0xFF
                    val aG = (aPx ushr 8) and 0xFF
                    val aB = aPx and 0xFF
                    val aY = (77 * aR + 150 * aG + 29 * aB) ushr 8

                    val px = (x + sx).coerceIn(0, w - 1)
                    val pPx = pPixels[pRowOffset + px]
                    val pR = (pPx ushr 16) and 0xFF
                    val pG = (pPx ushr 8) and 0xFF
                    val pB = pPx and 0xFF
                    val pY = (77 * pR + 150 * pG + 29 * pB) ushr 8

                    outPixels[idx] = if (abs(pY - aY) <= LOCAL_LUMA_GHOST_TOLERANCE) {
                        val r = (aR + pR) ushr 1
                        val g = (aG + pG) ushr 1
                        val b = (aB + pB) ushr 1
                        (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    } else {
                        aPx
                    }
                }
            }
        } else {
            val partner1 = alignedPartners[0]
            val partner2 = alignedPartners[1]
            val p1Pixels = partner1.sample.raw.argb
            val p2Pixels = partner2.sample.raw.argb
            val sx1 = partner1.shiftX
            val sy1 = partner1.shiftY
            val sx2 = partner2.shiftX
            val sy2 = partner2.shiftY

            for (y in 0 until h) {
                val rowOffset = y * w
                val py1 = (y + sy1).coerceIn(0, h - 1)
                val p1RowOffset = py1 * w
                val py2 = (y + sy2).coerceIn(0, h - 1)
                val p2RowOffset = py2 * w
                for (x in 0 until w) {
                    val idx = rowOffset + x
                    val aPx = anchorPixels[idx]
                    val aR = (aPx ushr 16) and 0xFF
                    val aG = (aPx ushr 8) and 0xFF
                    val aB = aPx and 0xFF
                    val aY = (77 * aR + 150 * aG + 29 * aB) ushr 8

                    val px1 = (x + sx1).coerceIn(0, w - 1)
                    val p1Px = p1Pixels[p1RowOffset + px1]
                    var p1R = (p1Px ushr 16) and 0xFF
                    var p1G = (p1Px ushr 8) and 0xFF
                    var p1B = p1Px and 0xFF
                    val p1Y = (77 * p1R + 150 * p1G + 29 * p1B) ushr 8
                    if (abs(p1Y - aY) > LOCAL_LUMA_GHOST_TOLERANCE) {
                        p1R = aR
                        p1G = aG
                        p1B = aB
                    }

                    val px2 = (x + sx2).coerceIn(0, w - 1)
                    val p2Px = p2Pixels[p2RowOffset + px2]
                    var p2R = (p2Px ushr 16) and 0xFF
                    var p2G = (p2Px ushr 8) and 0xFF
                    var p2B = p2Px and 0xFF
                    val p2Y = (77 * p2R + 150 * p2G + 29 * p2B) ushr 8
                    if (abs(p2Y - aY) > LOCAL_LUMA_GHOST_TOLERANCE) {
                        p2R = aR
                        p2G = aG
                        p2B = aB
                    }

                    // Anchor weight 2 + partner1 weight 1 + partner2 weight 1 => divisor 4 (ushr 2)
                    val r = ((aR shl 1) + p1R + p2R) ushr 2
                    val g = ((aG shl 1) + p1G + p2G) ushr 2
                    val b = ((aB shl 1) + p1B + p2B) ushr 2
                    outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                }
            }
        }

        val oriented = rotateAndMirrorArgb(
            src = outPixels,
            width = w,
            height = h,
            rotationDegrees = anchor.raw.rotationDegrees,
            mirrorHorizontal = isFrontCamera
        )
        val mergedCount = 1 + alignedPartners.size

        BurstMergeResult(
            mergedArgb = oriented.argb,
            width = oriented.width,
            height = oriented.height,
            bestFrameIndex = anchor.raw.index,
            frameScores = scoreInfos,
            wasMerged = true,
            mergeNote = "Aligned & merged $mergedCount/${samples.size} ZSL frames",
            captureLatencyMs = captureLatencyMs
        )
    }

    /**
     * Coarse-to-fine center-crop translation alignment over the 240px luma proxy.
     */
    private fun alignCenterCrop(
        anchor: BurstAnalysisSample,
        candidate: BurstAnalysisSample,
        fullWidth: Int,
        fullHeight: Int
    ): AlignedPartner? {
        val lw = anchor.width
        val lh = anchor.height
        val cropMinX = (lw / 4).coerceAtLeast(MAX_LUMA_SHIFT)
        val cropMaxX = ((lw * 3) / 4).coerceAtMost(lw - MAX_LUMA_SHIFT - 1)
        val cropMinY = (lh / 4).coerceAtLeast(MAX_LUMA_SHIFT)
        val cropMaxY = ((lh * 3) / 4).coerceAtMost(lh - MAX_LUMA_SHIFT - 1)
        if (cropMaxX <= cropMinX || cropMaxY <= cropMinY) return null

        var bestDx = 0
        var bestDy = 0
        var bestMad = Double.MAX_VALUE

        // Coarse pass (step = 2)
        for (dy in -MAX_LUMA_SHIFT..MAX_LUMA_SHIFT step 2) {
            for (dx in -MAX_LUMA_SHIFT..MAX_LUMA_SHIFT step 2) {
                val mad = computeCenterCropMad(
                    aLuma = anchor.luma,
                    bLuma = candidate.luma,
                    lw = lw,
                    minX = cropMinX,
                    maxX = cropMaxX,
                    minY = cropMinY,
                    maxY = cropMaxY,
                    dx = dx,
                    dy = dy
                )
                if (mad < bestMad) {
                    bestMad = mad
                    bestDx = dx
                    bestDy = dy
                }
            }
        }

        // Fine pass (+/- 1 around coarse optimum)
        val coarseDx = bestDx
        val coarseDy = bestDy
        for (dy in (coarseDy - 1).coerceAtLeast(-MAX_LUMA_SHIFT)..(coarseDy + 1).coerceAtMost(MAX_LUMA_SHIFT)) {
            for (dx in (coarseDx - 1).coerceAtLeast(-MAX_LUMA_SHIFT)..(coarseDx + 1).coerceAtMost(MAX_LUMA_SHIFT)) {
                if (dx == coarseDx && dy == coarseDy) continue
                val mad = computeCenterCropMad(
                    aLuma = anchor.luma,
                    bLuma = candidate.luma,
                    lw = lw,
                    minX = cropMinX,
                    maxX = cropMaxX,
                    minY = cropMinY,
                    maxY = cropMaxY,
                    dx = dx,
                    dy = dy
                )
                if (mad < bestMad) {
                    bestMad = mad
                    bestDx = dx
                    bestDy = dy
                }
            }
        }

        if (bestMad >= MOTION_MAD_THRESHOLD) return null

        val shiftX = (bestDx * fullWidth.toFloat() / lw.toFloat()).roundToInt()
        val shiftY = (bestDy * fullHeight.toFloat() / lh.toFloat()).roundToInt()
        return AlignedPartner(
            sample = candidate,
            shiftX = shiftX,
            shiftY = shiftY
        )
    }

    private fun computeCenterCropMad(
        aLuma: ByteArray,
        bLuma: ByteArray,
        lw: Int,
        minX: Int,
        maxX: Int,
        minY: Int,
        maxY: Int,
        dx: Int,
        dy: Int
    ): Double {
        var sad = 0L
        var count = 0
        for (y in minY..maxY step 2) {
            val aRow = y * lw
            val bRow = (y + dy) * lw
            for (x in minX..maxX step 2) {
                val ay = aLuma[aRow + x].toInt() and 0xFF
                val by = bLuma[bRow + x + dx].toInt() and 0xFF
                sad += abs(ay - by)
                count++
            }
        }
        return if (count > 0) sad.toDouble() / count.toDouble() else 255.0
    }

    data class OrientedArgb(
        val argb: IntArray,
        val width: Int,
        val height: Int
    )

    companion object {
        private const val MAX_LUMA_SHIFT = 6
        private const val MOTION_MAD_THRESHOLD = 14.0
        private const val LOCAL_LUMA_GHOST_TOLERANCE = 26
        private const val LOW_LIGHT_LUMA_THRESHOLD = 96.0

        fun rotateAndMirrorArgb(
            src: IntArray,
            width: Int,
            height: Int,
            rotationDegrees: Int,
            mirrorHorizontal: Boolean
        ): OrientedArgb {
            val normalizedRot = ((rotationDegrees % 360) + 360) % 360
            if (normalizedRot == 0 && !mirrorHorizontal) {
                return OrientedArgb(src, width, height)
            }

            val outW = if (normalizedRot == 90 || normalizedRot == 270) height else width
            val outH = if (normalizedRot == 90 || normalizedRot == 270) width else height
            val dst = IntArray(outW * outH)

            for (y in 0 until height) {
                val srcRow = y * width
                for (x in 0 until width) {
                    var ux: Int
                    val uy: Int
                    when (normalizedRot) {
                        90 -> {
                            ux = height - 1 - y
                            uy = x
                        }
                        180 -> {
                            ux = width - 1 - x
                            uy = height - 1 - y
                        }
                        270 -> {
                            ux = y
                            uy = width - 1 - x
                        }
                        else -> {
                            ux = x
                            uy = y
                        }
                    }
                    if (mirrorHorizontal) {
                        ux = outW - 1 - ux
                    }
                    dst[uy * outW + ux] = src[srcRow + x]
                }
            }
            return OrientedArgb(dst, outW, outH)
        }

        fun decodeOrientedBitmap(
            jpegBytes: ByteArray,
            fallbackRotationDegrees: Int,
            mirrorHorizontal: Boolean,
            maxDimension: Int
        ): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sampleSize = 1
            val maxSide = max(bounds.outWidth, bounds.outHeight)
            while (maxSide / sampleSize > maxDimension * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
                inMutable = true
            }
            val decoded = BitmapFactory.decodeByteArray(jpegBytes, 0, jpegBytes.size, decodeOpts)
                ?: return null

            val scaled = if (max(decoded.width, decoded.height) > maxDimension) {
                val scale = maxDimension.toFloat() / max(decoded.width, decoded.height).toFloat()
                val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
                val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            val exifOrientation = try {
                ExifInterface(ByteArrayInputStream(jpegBytes)).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_UNDEFINED
                )
            } catch (_: Exception) {
                ExifInterface.ORIENTATION_UNDEFINED
            }

            val matrix = Matrix()
            var needsTransform = false
            when (exifOrientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> {
                    matrix.postRotate(90f)
                    needsTransform = true
                }
                ExifInterface.ORIENTATION_ROTATE_180 -> {
                    matrix.postRotate(180f)
                    needsTransform = true
                }
                ExifInterface.ORIENTATION_ROTATE_270 -> {
                    matrix.postRotate(270f)
                    needsTransform = true
                }
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                    matrix.postScale(-1f, 1f)
                    needsTransform = true
                }
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                    matrix.postScale(1f, -1f)
                    needsTransform = true
                }
                ExifInterface.ORIENTATION_TRANSPOSE -> {
                    matrix.postRotate(90f)
                    matrix.postScale(-1f, 1f)
                    needsTransform = true
                }
                ExifInterface.ORIENTATION_TRANSVERSE -> {
                    matrix.postRotate(270f)
                    matrix.postScale(-1f, 1f)
                    needsTransform = true
                }
                else -> {
                    if (fallbackRotationDegrees != 0) {
                        matrix.postRotate(fallbackRotationDegrees.toFloat())
                        needsTransform = true
                    }
                }
            }

            if (mirrorHorizontal) {
                matrix.postScale(-1f, 1f)
                needsTransform = true
            }

            if (!needsTransform) return scaled

            return Bitmap.createBitmap(
                scaled,
                0,
                0,
                scaled.width,
                scaled.height,
                matrix,
                true
            ).also {
                if (it !== scaled) scaled.recycle()
            }
        }
    }
}
