package com.candidroll.app.camera.effects

import android.content.Context
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt

/**
 * Pure-Kotlin 33x33x33 3D LUT with trilinear interpolation directly over ARGB IntArrays.
 */
class CubeLut(
    val size: Int,
    val title: String,
    val domainMin: FloatArray,
    val domainMax: FloatArray,
    val table: FloatArray
) {
    init {
        require(size == SUPPORTED_SIZE) { "Expected LUT_3D_SIZE $SUPPORTED_SIZE, got $size" }
        require(domainMin.size == 3 && domainMax.size == 3) { "Invalid LUT domain bounds" }
        require(table.size == size * size * size * 3) {
            "Expected ${size * size * size * 3} LUT floats, got ${table.size}"
        }
    }

    /**
     * Applies this 3D LUT in-place across an ARGB_8888 IntArray using trilinear interpolation.
     */
    fun applyInPlace(argbPixels: IntArray, strength: Float = 1f) {
        val clampedStrength = strength.coerceIn(0f, 1f)
        if (clampedStrength <= 0f) return

        val maxIdx = size - 1
        val maxIdxFloat = maxIdx.toFloat()
        val strideG = size
        val strideB = size * size

        val minR = domainMin[0]
        val minG = domainMin[1]
        val minB = domainMin[2]
        val invSpanR = 1f / (domainMax[0] - minR).let { if (it > 1e-5f) it else 1f }
        val invSpanG = 1f / (domainMax[1] - minG).let { if (it > 1e-5f) it else 1f }
        val invSpanB = 1f / (domainMax[2] - minB).let { if (it > 1e-5f) it else 1f }
        val inv255 = 1f / 255f

        for (i in argbPixels.indices) {
            val px = argbPixels[i]
            val a = px and (0xFF shl 24)
            val rIn = (px ushr 16) and 0xFF
            val gIn = (px ushr 8) and 0xFF
            val bIn = px and 0xFF

            val nr = ((rIn * inv255 - minR) * invSpanR).coerceIn(0f, 1f) * maxIdxFloat
            val ng = ((gIn * inv255 - minG) * invSpanG).coerceIn(0f, 1f) * maxIdxFloat
            val nb = ((bIn * inv255 - minB) * invSpanB).coerceIn(0f, 1f) * maxIdxFloat

            val r0 = nr.toInt().coerceIn(0, maxIdx - 1)
            val g0 = ng.toInt().coerceIn(0, maxIdx - 1)
            val b0 = nb.toInt().coerceIn(0, maxIdx - 1)
            val r1 = r0 + 1
            val g1 = g0 + 1
            val b1 = b0 + 1

            val dr = nr - r0
            val dg = ng - g0
            val db = nb - b0

            val o000 = (b0 * strideB + g0 * strideG + r0) * 3
            val o100 = (b0 * strideB + g0 * strideG + r1) * 3
            val o010 = (b0 * strideB + g1 * strideG + r0) * 3
            val o110 = (b0 * strideB + g1 * strideG + r1) * 3
            val o001 = (b1 * strideB + g0 * strideG + r0) * 3
            val o101 = (b1 * strideB + g0 * strideG + r1) * 3
            val o011 = (b1 * strideB + g1 * strideG + r0) * 3
            val o111 = (b1 * strideB + g1 * strideG + r1) * 3

            val outR = trilinearChannel(o000, o100, o010, o110, o001, o101, o011, o111, 0, dr, dg, db) * 255f
            val outG = trilinearChannel(o000, o100, o010, o110, o001, o101, o011, o111, 1, dr, dg, db) * 255f
            val outB = trilinearChannel(o000, o100, o010, o110, o001, o101, o011, o111, 2, dr, dg, db) * 255f

            val finalR = if (clampedStrength < 0.999f) {
                (rIn + (outR - rIn) * clampedStrength).roundToInt().coerceIn(0, 255)
            } else {
                outR.roundToInt().coerceIn(0, 255)
            }
            val finalG = if (clampedStrength < 0.999f) {
                (gIn + (outG - gIn) * clampedStrength).roundToInt().coerceIn(0, 255)
            } else {
                outG.roundToInt().coerceIn(0, 255)
            }
            val finalB = if (clampedStrength < 0.999f) {
                (bIn + (outB - bIn) * clampedStrength).roundToInt().coerceIn(0, 255)
            } else {
                outB.roundToInt().coerceIn(0, 255)
            }

            argbPixels[i] = a or (finalR shl 16) or (finalG shl 8) or finalB
        }
    }

    private fun trilinearChannel(
        o000: Int,
        o100: Int,
        o010: Int,
        o110: Int,
        o001: Int,
        o101: Int,
        o011: Int,
        o111: Int,
        channelOffset: Int,
        dr: Float,
        dg: Float,
        db: Float
    ): Float {
        val c000 = table[o000 + channelOffset]
        val c100 = table[o100 + channelOffset]
        val c010 = table[o010 + channelOffset]
        val c110 = table[o110 + channelOffset]
        val c001 = table[o001 + channelOffset]
        val c101 = table[o101 + channelOffset]
        val c011 = table[o011 + channelOffset]
        val c111 = table[o111 + channelOffset]

        val c00 = c000 + (c100 - c000) * dr
        val c10 = c010 + (c110 - c010) * dr
        val c01 = c001 + (c101 - c001) * dr
        val c11 = c011 + (c111 - c011) * dr

        val c0 = c00 + (c10 - c00) * dg
        val c1 = c01 + (c11 - c01) * dg
        return c0 + (c1 - c0) * db
    }

    companion object {
        const val SUPPORTED_SIZE = 33
    }
}

class CubeLutLoader(private val context: Context) {

    private val cache = ConcurrentHashMap<String, CubeLut>()

    fun loadFromAsset(assetPath: String): CubeLut? {
        cache[assetPath]?.let { return it }
        return try {
            context.assets.open(assetPath).use { stream ->
                BufferedReader(InputStreamReader(stream)).use { reader ->
                    parse(reader, defaultTitle = assetPath).also { parsed ->
                        cache.putIfAbsent(assetPath, parsed)
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        fun parse(reader: BufferedReader, defaultTitle: String = "LUT"): CubeLut {
            var title = defaultTitle
            var lutSize = -1
            val domainMin = floatArrayOf(0f, 0f, 0f)
            val domainMax = floatArrayOf(1f, 1f, 1f)
            var table: FloatArray? = null
            var writeIndex = 0
            val expectedFloats = CubeLut.SUPPORTED_SIZE * CubeLut.SUPPORTED_SIZE * CubeLut.SUPPORTED_SIZE * 3

            while (true) {
                val rawLine = reader.readLine() ?: break
                val line = rawLine.substringBefore("#").trim()
                if (line.isEmpty()) continue

                val firstChar = line[0]
                if (!firstChar.isDigit() && firstChar != '-' && firstChar != '+' && firstChar != '.') {
                    val parts = line.split(WHITESPACE_REGEX, limit = 4)
                    when (parts[0].uppercase()) {
                        "TITLE" -> {
                            title = line.substringAfter("TITLE", "").trim().trim('"').ifEmpty { defaultTitle }
                        }
                        "COMMENT", "LUT_3D_INPUT_RANGE" -> Unit
                        "DOMAIN_MIN" -> {
                            if (parts.size >= 4) {
                                domainMin[0] = parts[1].toFloatOrNull() ?: 0f
                                domainMin[1] = parts[2].toFloatOrNull() ?: 0f
                                domainMin[2] = parts[3].toFloatOrNull() ?: 0f
                            }
                        }
                        "DOMAIN_MAX" -> {
                            if (parts.size >= 4) {
                                domainMax[0] = parts[1].toFloatOrNull() ?: 1f
                                domainMax[1] = parts[2].toFloatOrNull() ?: 1f
                                domainMax[2] = parts[3].toFloatOrNull() ?: 1f
                            }
                        }
                        "LUT_3D_SIZE" -> {
                            val parsedSize = parts.getOrNull(1)?.toIntOrNull()
                                ?: throw IllegalArgumentException("Invalid LUT_3D_SIZE line: $line")
                            require(parsedSize == CubeLut.SUPPORTED_SIZE) {
                                "Unsupported LUT_3D_SIZE $parsedSize; expected ${CubeLut.SUPPORTED_SIZE}"
                            }
                            lutSize = parsedSize
                            table = FloatArray(expectedFloats)
                        }
                    }
                    continue
                }

                val target = table ?: FloatArray(expectedFloats).also {
                    lutSize = CubeLut.SUPPORTED_SIZE
                    table = it
                }

                val rgb = line.split(WHITESPACE_REGEX)
                if (rgb.size >= 3 && writeIndex + 2 < target.size) {
                    target[writeIndex] = rgb[0].toFloat().coerceIn(0f, 1f)
                    target[writeIndex + 1] = rgb[1].toFloat().coerceIn(0f, 1f)
                    target[writeIndex + 2] = rgb[2].toFloat().coerceIn(0f, 1f)
                    writeIndex += 3
                }
            }

            require(lutSize == CubeLut.SUPPORTED_SIZE) { "Missing LUT_3D_SIZE 33 header" }
            val resolvedTable = table ?: throw IllegalStateException("Empty .cube LUT data")
            require(writeIndex == expectedFloats) {
                "Incomplete .cube LUT data: expected ${expectedFloats / 3} entries, got ${writeIndex / 3}"
            }

            return CubeLut(
                size = lutSize,
                title = title,
                domainMin = domainMin,
                domainMax = domainMax,
                table = resolvedTable
            )
        }

        private val WHITESPACE_REGEX = Regex("\\s+")
    }
}
