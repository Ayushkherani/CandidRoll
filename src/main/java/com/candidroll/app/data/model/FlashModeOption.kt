package com.candidroll.app.data.model

enum class FlashModeOption(
    val label: String,
    val displayName: String
) {
    OFF("OFF", "Off"),
    AUTO("AUTO", "Auto"),
    ON("FILL", "Forced Fill-Flash");

    fun next(): FlashModeOption = when (this) {
        OFF -> AUTO
        AUTO -> ON
        ON -> OFF
    }
}
