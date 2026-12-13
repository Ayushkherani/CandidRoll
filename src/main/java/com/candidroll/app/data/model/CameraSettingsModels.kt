package com.candidroll.app.data.model

enum class MergeMode(
    val displayName: String,
    val description: String
) {
    AUTO_LOW_LIGHT(
        displayName = "Auto Low-Light",
        description = "1 frame in bright light; 3-frame aligned merge in low luma."
    ),
    ALWAYS_3_FRAME(
        displayName = "Always 3-Frame",
        description = "Always align and merge 3 ZSL frames."
    ),
    OFF_SINGLE_FRAME(
        displayName = "Off (Single Frame)",
        description = "Use only the sharpest single ZSL frame."
    )
}

enum class QuartzDateColor(
    val displayName: String,
    val argbColor: Int
) {
    AMBER_LED("Amber LED", android.graphics.Color.argb(242, 255, 134, 34)),
    CLASSIC_WHITE("Classic White", android.graphics.Color.argb(240, 246, 244, 238)),
    OFF_FRAME_PRINT("Off-Frame Print", android.graphics.Color.argb(225, 255, 146, 52))
}

enum class QuartzDateFormat(
    val displayName: String,
    val pattern: String
) {
    DD_MM_YY("DD.MM.YY", "dd.MM.yy"),
    YY_MM_DD("YY MM DD", "''yy MM dd")
}

enum class ShutterSoundProfile(
    val displayName: String
) {
    MECHANICAL_LEAF("Mechanical Leaf"),
    PLASTIC_DISPOSABLE("Plastic Disposable"),
    CCD_BEEP("CCD Beep"),
    SILENT("Silent")
}

enum class AspectRatioMask(
    val label: String,
    val portraitRatio: Float,
    val landscapeRatio: Float
) {
    RATIO_4_3("4:3", 3f / 4f, 4f / 3f),
    RATIO_3_2("3:2", 2f / 3f, 3f / 2f),
    RATIO_1_1("1:1", 1f, 1f),
    RATIO_16_9("16:9", 9f / 16f, 16f / 9f)
}

enum class FocalFrameLine(
    val label: String,
    val cropFraction: Float
) {
    NONE("FULL", 1.0f),
    MM_28("28mm", 0.90f),
    MM_35("35mm", 0.76f),
    MM_50("50mm", 0.58f);

    fun next(): FocalFrameLine = when (this) {
        NONE -> MM_28
        MM_28 -> MM_35
        MM_35 -> MM_50
        MM_50 -> NONE
    }
}

enum class SelfTimerOption(
    val seconds: Int,
    val label: String
) {
    OFF(0, "OFF"),
    THREE_SEC(3, "3S"),
    TEN_SEC(10, "10S");

    fun next(): SelfTimerOption = when (this) {
        OFF -> THREE_SEC
        THREE_SEC -> TEN_SEC
        TEN_SEC -> OFF
    }
}

enum class CompositionOverlayMode(
    val displayName: String,
    val shortLabel: String
) {
    OFF("Off", "OFF"),
    PLUS_GUIDES("Plus Guides (+)", "PLUS"),
    RULE_OF_THIRDS("Rule of Thirds", "3x3"),
    GOLDEN_RATIO("Golden Ratio (Phi)", "PHI"),
    GOLDEN_SPIRAL("Golden Spiral", "SPIRAL"),
    CENTER_DIAGONALS("Center & Diagonals", "DIAG");

    fun next(): CompositionOverlayMode {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}

enum class GoldenSpiralOrientation(
    val displayName: String,
    val shortLabel: String
) {
    BOTTOM_RIGHT("Bottom-Right", "BR"),
    BOTTOM_LEFT("Bottom-Left", "BL"),
    TOP_LEFT("Top-Left", "TL"),
    TOP_RIGHT("Top-Right", "TR");

    fun next(): GoldenSpiralOrientation {
        val all = entries
        return all[(ordinal + 1) % all.size]
    }
}
