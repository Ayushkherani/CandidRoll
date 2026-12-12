package com.candidroll.app.data.model

enum class CameraFamily(
    val displayName: String,
    val badgeLabel: String
) {
    FILM_35MM("35mm & Disposable Film", "35MM FILM"),
    POLAROID("Polaroid / Instant", "INSTANT"),
    DIGITAL_CCD("Early-2000s CCD Digital", "CCD DIGI")
}

enum class PrintFrameStyle(
    val code: String,
    val displayName: String
) {
    NONE("F0", "Borderless"),
    POLAROID_WHITE("F1", "Polaroid Classic"),
    POLAROID_CREAM("F2", "Polaroid Warm"),
    FILM_SPROCKET("F3", "35mm Sprocket"),
    MINIMAL_BORDER("F4", "Clean Border")
}

enum class FilmStock(
    val displayName: String,
    val shortSubtitle: String,
    val isoLabel: String,
    val description: String,
    val accentColorHex: Long,
    val bodyColorHex: Long,
    val family: CameraFamily,
    val viewfinderAspectRatio: Float,
    val defaultFrameStyle: PrintFrameStyle,
    val requiresUnlock: Boolean = false,
    val lutAssetPath: String? = null
) {
    WARM_DAYLIGHT_400(
        displayName = "Warm Daylight 400",
        shortSubtitle = "Classic 90s Disposable",
        isoLabel = "ISO 400",
        description = "Punchy greens, warm golden-yellow highlights, organic medium grain.",
        accentColorHex = 0xFFE89A3C,
        bodyColorHex = 0xFFD9A62E,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = false
    ),
    COOL_NIGHT_800(
        displayName = "Cool Night 800",
        shortSubtitle = "Cine Tungsten",
        isoLabel = "ISO 800",
        description = "Cool teal-blue shadows, tungsten highlights, subtle red highlight halation.",
        accentColorHex = 0xFF4CA3DD,
        bodyColorHex = 0xFF23394D,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = false
    ),
    GOLD_200(
        displayName = "Gold 200",
        shortSubtitle = "Nostalgic Color Negative",
        isoLabel = "ISO 200",
        description = "Rich amber midtones, soft contrast, warm skin tones.",
        accentColorHex = 0xFFF0B43A,
        bodyColorHex = 0xFFB88728,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = false
    ),
    SUPERIA_400(
        displayName = "Superia 400",
        shortSubtitle = "Crisp Everyday Film",
        isoLabel = "ISO 400",
        description = "Vibrant greens and magentas with clean shadow separation.",
        accentColorHex = 0xFF4CC47B,
        bodyColorHex = 0xFF254D38,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.FILM_SPROCKET,
        requiresUnlock = true
    ),
    HP5_400_BW(
        displayName = "HP5 400 B&W",
        shortSubtitle = "Silver-Halide Monochrome",
        isoLabel = "ISO 400 B&W",
        description = "High-contrast black-and-white with authentic silver grain.",
        accentColorHex = 0xFFD4D2CC,
        bodyColorHex = 0xFF333338,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = false
    ),
    NYC_STREET_90S(
        displayName = "90s NYC Street",
        shortSubtitle = "Gritty High-Contrast Stock",
        isoLabel = "ISO 400",
        description = "Gritty high-contrast vintage stock with bold shadows.",
        accentColorHex = 0xFFE6673A,
        bodyColorHex = 0xFF46281F,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.FILM_SPROCKET,
        requiresUnlock = true
    ),
    INSTANT_600(
        displayName = "Instant 600",
        shortSubtitle = "Classic Square Instant",
        isoLabel = "ISO 640",
        description = "1:1 instant framing, creamy pastel highlights, soft vignette, white Polaroid border.",
        accentColorHex = 0xFFEAE4D7,
        bodyColorHex = 0xFF28282E,
        family = CameraFamily.POLAROID,
        viewfinderAspectRatio = 1f,
        defaultFrameStyle = PrintFrameStyle.POLAROID_WHITE,
        requiresUnlock = false
    ),
    SX_70_CLASSIC(
        displayName = "SX-70 Classic",
        shortSubtitle = "Warm Vintage Instant",
        isoLabel = "ISO 160",
        description = "4:5 instant framing, warm sepia-pastel fade, textured cream instant frame.",
        accentColorHex = 0xFFDCC9A8,
        bodyColorHex = 0xFF5A4532,
        family = CameraFamily.POLAROID,
        viewfinderAspectRatio = 4f / 5f,
        defaultFrameStyle = PrintFrameStyle.POLAROID_CREAM,
        requiresUnlock = true
    ),
    CYBER_CCD_2003(
        displayName = "Cyber CCD 2003",
        shortSubtitle = "Early-2000s Digicam",
        isoLabel = "3.2MP CCD",
        description = "CCD color curve, crisp highlight bloom, edge chromatic aberration, amber date stamp.",
        accentColorHex = 0xFF69B4FF,
        bodyColorHex = 0xFF5A606B,
        family = CameraFamily.DIGITAL_CCD,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = false
    ),
    COOLPIX_DIGICAM(
        displayName = "CoolPix Digicam",
        shortSubtitle = "2004 Compact CCD",
        isoLabel = "4.0MP CCD",
        description = "Punchy flash bloom, cool-cyan CCD highlights, subtle edge CA, digital date stamp.",
        accentColorHex = 0xFF8CD3C5,
        bodyColorHex = 0xFF3E4A52,
        family = CameraFamily.DIGITAL_CCD,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = true
    ),
    PORTRA_400(
        displayName = "Portra 400 LUT",
        shortSubtitle = "Natural Skin Color Film",
        isoLabel = "ISO 400",
        description = "33x33x33 .cube LUT: creamy midtones, natural skin warmth, gentle shadow rolloff.",
        accentColorHex = 0xFFF2B880,
        bodyColorHex = 0xFF7A5A3E,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.MINIMAL_BORDER,
        requiresUnlock = true,
        lutAssetPath = "luts/portra_400.cube"
    ),
    FADED_KODAK(
        displayName = "Faded Kodak 200",
        shortSubtitle = "Sun-Washed Analog Print",
        isoLabel = "ISO 200",
        description = "33x33x33 .cube LUT: lifted matte shadows, nostalgic amber fade, soft contrast.",
        accentColorHex = 0xFFE3A65B,
        bodyColorHex = 0xFF6B5335,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = true,
        lutAssetPath = "luts/faded_kodak.cube"
    ),
    KODAK_2383_CINE(
        displayName = "CinePrint 2383",
        shortSubtitle = "Motion Picture Print LUT",
        isoLabel = "2383 PRINT",
        description = "33x33x33 .cube LUT: deep cinematic blacks, rich teal-gold print separation.",
        accentColorHex = 0xFFE07A3F,
        bodyColorHex = 0xFF2B2D36,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.FILM_SPROCKET,
        requiresUnlock = true,
        lutAssetPath = "luts/kodak_2383_print.cube"
    ),
    GOLDEN_HOUR_400(
        displayName = "Golden Hour 400",
        shortSubtitle = "Warm Sunset Emulsion",
        isoLabel = "ISO 400",
        description = "33x33x33 .cube LUT: glowing amber highlights, warm golden cast, smooth contrast.",
        accentColorHex = 0xFFFFAD42,
        bodyColorHex = 0xFF8C5A23,
        family = CameraFamily.FILM_35MM,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = true,
        lutAssetPath = "luts/warm_golden_hour.cube"
    ),
    INSTANT_680_WARM(
        displayName = "SLR 680 Warm",
        shortSubtitle = "Vintage Instant Fade",
        isoLabel = "ISO 600",
        description = "33x33x33 .cube LUT: warm instant emulsion with milky shadows and pastel highlights.",
        accentColorHex = 0xFFE8CEAA,
        bodyColorHex = 0xFF332A24,
        family = CameraFamily.POLAROID,
        viewfinderAspectRatio = 1f,
        defaultFrameStyle = PrintFrameStyle.POLAROID_CREAM,
        requiresUnlock = true,
        lutAssetPath = "luts/instant_680_warm.cube"
    ),
    CCD_2005_CRISP(
        displayName = "2005 PowerCCD",
        shortSubtitle = "High-Contrast Compact CCD",
        isoLabel = "5.0MP CCD",
        description = "33x33x33 .cube LUT: punchy cool-blue digicam contrast, highlight bloom, edge CA.",
        accentColorHex = 0xFF72C6FF,
        bodyColorHex = 0xFF475563,
        family = CameraFamily.DIGITAL_CCD,
        viewfinderAspectRatio = 3f / 4f,
        defaultFrameStyle = PrintFrameStyle.NONE,
        requiresUnlock = true,
        lutAssetPath = "luts/ccd_2005_crisp.cube"
    );

    companion object {
        fun fromStoredName(name: String): FilmStock {
            return when (name) {
                "NOIR_MONO_400" -> HP5_400_BW
                else -> entries.firstOrNull { it.name == name } ?: WARM_DAYLIGHT_400
            }
        }
    }
}
