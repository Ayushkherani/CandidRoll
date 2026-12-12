package com.candidroll.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

object CandidColors {
    val DarkroomBg = Color(0xFF0A0A0C)
    val LeatheretteDark = Color(0xFF121216)
    val BodySurface = Color(0xFF17171D)
    val CardSurface = Color(0xFF1F1F27)
    val RecessedSurface = Color(0xFF060608)
    val BrushedMetalLight = Color(0xFF4B4B57)
    val BrushedMetalDark = Color(0xFF23232B)
    val BorderSubtle = Color(0xFF2F2F3A)
    val IvoryText = Color(0xFFF3F0EA)
    val MutedSilver = Color(0xFF9494A0)
    val AmberQuartz = Color(0xFFFF6A1A)
    val AmberGlow = Color(0xFFFF9345)
    val ShutterCrimson = Color(0xFFD93829)
    val DevelopedGreen = Color(0xFF4CAF50)
}

private val DarkColorScheme = darkColorScheme(
    primary = CandidColors.AmberQuartz,
    onPrimary = Color(0xFF120A04),
    secondary = CandidColors.IvoryText,
    onSecondary = CandidColors.DarkroomBg,
    background = CandidColors.DarkroomBg,
    onBackground = CandidColors.IvoryText,
    surface = CandidColors.BodySurface,
    onSurface = CandidColors.IvoryText,
    surfaceVariant = CandidColors.CardSurface,
    onSurfaceVariant = CandidColors.MutedSilver,
    outline = CandidColors.BorderSubtle,
    error = CandidColors.ShutterCrimson,
    onError = CandidColors.IvoryText
)

private val CandidTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        letterSpacing = 0.5.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        letterSpacing = 0.3.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        letterSpacing = 0.6.sp
    )
)

@Composable
fun CandidRollTheme(content: @Composable () -> Unit) {
    val currentDensity = LocalDensity.current
    val regulatedDensity = Density(
        density = currentDensity.density,
        fontScale = 1.0f
    )
    CompositionLocalProvider(LocalDensity provides regulatedDensity) {
        MaterialTheme(
            colorScheme = DarkColorScheme,
            typography = CandidTypography,
            content = content
        )
    }
}
