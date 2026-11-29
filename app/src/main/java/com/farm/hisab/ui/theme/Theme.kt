package com.farm.hisab.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Editorial Harvest Ledger Palette
val CanvasBg = Color(0xFFF7F5F0)
val CardSurface = Color(0xFFFFFFFF)
val CardBorder = Color(0xFFEAE6DD)
val SubtleSurface = Color(0xFFF1EFE9)

val ForestPrimary = Color(0xFF11382B)
val ForestAccent = Color(0xFF1F5C46)
val ForestTint = Color(0xFFE3F2EA)

val HarvestAmber = Color(0xFFC26D1F)
val AmberTint = Color(0xFFFEF3C7)

val SlateInk = Color(0xFF171717)
val MutedInk = Color(0xFF6E6A63)

val PermanentBlue = Color(0xFF1E40AF)
val PermanentTint = Color(0xFFEFF6FF)
val TemporaryOrange = Color(0xFFB45309)
val TemporaryTint = Color(0xFFFFFBEB)

val PresentGreen = Color(0xFF15803D)
val PresentTint = Color(0xFFECFDF5)
val HalfAmber = Color(0xFFD97706)
val HalfTint = Color(0xFFFFFBEB)
val AbsentRed = Color(0xFFDC2626)
val AbsentTint = Color(0xFFFEF2F2)

private val EditorialColorScheme = lightColorScheme(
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

private val EditorialTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun FarmHisabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EditorialColorScheme,
        typography = EditorialTypography,
        content = content
    )
}
