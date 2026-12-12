package com.candidroll.app.camera.burst

import org.json.JSONArray
import org.json.JSONObject

data class RawBurstCapture(
    val index: Int,
    val argb: IntArray,
    val width: Int,
    val height: Int,
    val rotationDegrees: Int,
    val timestampNs: Long = 0L
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RawBurstCapture) return false
        return index == other.index &&
            width == other.width &&
            height == other.height &&
            rotationDegrees == other.rotationDegrees &&
            timestampNs == other.timestampNs &&
            argb.contentEquals(other.argb)
    }

    override fun hashCode(): Int {
        var result = index
        result = 31 * result + argb.contentHashCode()
        result = 31 * result + width
        result = 31 * result + height
        result = 31 * result + rotationDegrees
        result = 31 * result + timestampNs.hashCode()
        return result
    }
}

data class BurstFrameDebugInfo(
    val index: Int,
    val sharpnessScore: Double,
    val exposureScore: Double,
    val totalScore: Double,
    val alternateFilePath: String? = null
)

data class BurstAnalysisSample(
    val raw: RawBurstCapture,
    val luma: ByteArray,
    val width: Int,
    val height: Int,
    val meanLuma: Double,
    val sharpnessScore: Double,
    val exposureScore: Double,
    val totalScore: Double
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BurstAnalysisSample) return false
        return raw == other.raw &&
            width == other.width &&
            height == other.height &&
            meanLuma == other.meanLuma &&
            sharpnessScore == other.sharpnessScore &&
            exposureScore == other.exposureScore &&
            totalScore == other.totalScore &&
            luma.contentEquals(other.luma)
    }

    override fun hashCode(): Int {
        var result = raw.hashCode()
        result = 31 * result + luma.contentHashCode()
        result = 31 * result + width
        result = 31 * result + height
        result = 31 * result + meanLuma.hashCode()
        result = 31 * result + sharpnessScore.hashCode()
        result = 31 * result + exposureScore.hashCode()
        result = 31 * result + totalScore.hashCode()
        return result
    }
}

data class BurstMergeResult(
    val mergedArgb: IntArray,
    val width: Int,
    val height: Int,
    val bestFrameIndex: Int,
    val frameScores: List<BurstFrameDebugInfo>,
    val wasMerged: Boolean,
    val mergeNote: String,
    val captureLatencyMs: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BurstMergeResult) return false
        return width == other.width &&
            height == other.height &&
            bestFrameIndex == other.bestFrameIndex &&
            frameScores == other.frameScores &&
            wasMerged == other.wasMerged &&
            mergeNote == other.mergeNote &&
            captureLatencyMs == other.captureLatencyMs &&
            mergedArgb.contentEquals(other.mergedArgb)
    }

    override fun hashCode(): Int {
        var result = mergedArgb.contentHashCode()
        result = 31 * result + width
        result = 31 * result + height
        result = 31 * result + bestFrameIndex
        result = 31 * result + frameScores.hashCode()
        result = 31 * result + wasMerged.hashCode()
        result = 31 * result + mergeNote.hashCode()
        result = 31 * result + captureLatencyMs.hashCode()
        return result
    }
}

data class ParsedBurstMetadata(
    val captureLatencyMs: Long,
    val mergeNote: String,
    val frames: List<BurstFrameDebugInfo>
)

object BurstMetadataSerializer {
    fun encode(
        captureLatencyMs: Long,
        mergeNote: String,
        frames: List<BurstFrameDebugInfo>
    ): String {
        val root = JSONObject()
        root.put("latencyMs", captureLatencyMs)
        root.put("mergeNote", mergeNote)
        val arr = JSONArray()
        for (frame in frames) {
            val obj = JSONObject()
            obj.put("index", frame.index)
            obj.put("sharpness", frame.sharpnessScore)
            obj.put("exposure", frame.exposureScore)
            obj.put("total", frame.totalScore)
            if (frame.alternateFilePath != null) {
                obj.put("path", frame.alternateFilePath)
            }
            arr.put(obj)
        }
        root.put("frames", arr)
        return root.toString()
    }

    fun decode(json: String?): ParsedBurstMetadata? {
        if (json.isNullOrBlank()) return null
        return try {
            val root = JSONObject(json)
            val latencyMs = root.optLong("latencyMs", 0L)
            val mergeNote = root.optString("mergeNote", "")
            val arr = root.optJSONArray("frames") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        BurstFrameDebugInfo(
                            index = obj.optInt("index", i),
                            sharpnessScore = obj.optDouble("sharpness", 0.0),
                            exposureScore = obj.optDouble("exposure", 0.0),
                            totalScore = obj.optDouble("total", 0.0),
                            alternateFilePath = obj.optString("path", "").ifEmpty { null }
                        )
                    )
                }
            }
            ParsedBurstMetadata(
                captureLatencyMs = latencyMs,
                mergeNote = mergeNote,
                frames = list
            )
        } catch (_: Exception) {
            null
        }
    }
}
