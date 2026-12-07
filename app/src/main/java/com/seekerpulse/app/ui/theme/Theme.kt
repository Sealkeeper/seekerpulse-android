package com.seekerpulse.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SeekerColors {
    val Background = Color(0xFF070B12)
    val Surface = Color(0xFF0F1623)
    val SurfaceElevated = Color(0xFF162033)
    val Border = Color(0xFF23324D)
    val SolanaGreen = Color(0xFF14F195)
    val SolanaPurple = Color(0xFF9945FF)
    val CyanAccent = Color(0xFF38BDF8)
    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val RiskLow = Color(0xFF14F195)
    val RiskModerate = Color(0xFF38BDF8)
    val RiskElevated = Color(0xFFFFB020)
    val RiskHigh = Color(0xFFFF4D6D)
}

private val SeekerDarkColorScheme = darkColorScheme(
    primary = SeekerColors.SolanaGreen,
    onPrimary = Color(0xFF031810),
    secondary = SeekerColors.SolanaPurple,
    onSecondary = Color.White,
    tertiary = SeekerColors.CyanAccent,
    background = SeekerColors.Background,
    onBackground = SeekerColors.TextPrimary,
    surface = SeekerColors.Surface,
    onSurface = SeekerColors.TextPrimary,
    surfaceVariant = SeekerColors.SurfaceElevated,
    onSurfaceVariant = SeekerColors.TextSecondary,
    outline = SeekerColors.Border,
    error = SeekerColors.RiskHigh,
)

@Composable
fun SeekerPulseTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SeekerDarkColorScheme,
        content = content,
    )
}
