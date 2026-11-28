package com.farm.hisab.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Pixlpin-inspired Clean Fintech Light Palette (Wise / Starling / Neo Financial)
val CanvasBg = Color(0xFFF5F6F7)
val CardSurface = Color(0xFFFFFFFF)
val CardBorder = Color(0xFFEAECEF)
val SubtleSurface = Color(0xFFF0F2F4)

val ForestPrimary = Color(0xFF0C3B2E)
val ForestAccent = Color(0xFF196F4E)
val ForestTint = Color(0xFFE6F4EA)

val HarvestAmber = Color(0xFFD97706)
val AmberTint = Color(0xFFFEF3C7)

val SlateInk = Color(0xFF111827)
val MutedInk = Color(0xFF6B7280)

val PermanentBlue = Color(0xFF1D4ED8)
val PermanentTint = Color(0xFFEFF6FF)
val TemporaryOrange = Color(0xFFB45309)
val TemporaryTint = Color(0xFFFFFBEB)

val PresentGreen = Color(0xFF15803D)
val PresentTint = Color(0xFFECFDF5)
val HalfAmber = Color(0xFFD97706)
val HalfTint = Color(0xFFFFFBEB)
val AbsentRed = Color(0xFFDC2626)
val AbsentTint = Color(0xFFFEF2F2)

private val CleanFintechColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = Color.White,
    primaryContainer = ForestTint,
    onPrimaryContainer = ForestPrimary,
    secondary = HarvestAmber,
    onSecondary = Color.White,
    secondaryContainer = AmberTint,
    onSecondaryContainer = TemporaryOrange,
    background = CanvasBg,
    onBackground = SlateInk,
    surface = CardSurface,
    onSurface = SlateInk,
    surfaceVariant = SubtleSurface,
    onSurfaceVariant = MutedInk,
    outline = CardBorder,
    error = AbsentRed,
    errorContainer = AbsentTint,
    onErrorContainer = AbsentRed
)

private val CleanFintechTypography = Typography(
    headlineLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.75).sp
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun FarmHisabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CleanFintechColorScheme,
        typography = CleanFintechTypography,
        content = content
    )
}
