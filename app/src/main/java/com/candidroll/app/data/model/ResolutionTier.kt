package com.candidroll.app.data.model

enum class ResolutionTier(
    val displayName: String,
    val shortLabel: String,
    val maxLongEdgePx: Int
) {
    CLASSIC_2MP("Classic 2MP", "2MP", 1600),
    STANDARD_4MP("Standard 4MP", "4MP", 2304),
    CRISP_8MP("Crisp 8MP", "8MP", 3264)
}
