package com.farm.hisab.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val LocalIsDarkTheme = compositionLocalOf { false }

// Synced with Figma "FarmHisab Tokens" & "FarmHisab Dark Tokens"
val CanvasBg: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF0F141A) else Color(0xFFFAF7F2)

val CardSurface: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF18202A) else Color(0xFFFFFFFF)

val CardBorder: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF2C3847) else Color(0xFFE6DFD2)

val SubtleSurface: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF222C38) else Color(0xFFF2ECE1)

val ForestPrimary: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF5B8DEF) else Color(0xFF1B365D)

val ForestAccent: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF7AA5F8) else Color(0xFF294D82)

val ForestTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF1D2C42) else Color(0xFFEBF1F8)

val HarvestAmber: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFF5B841) else Color(0xFFD99B26)

val AmberTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF332815) else Color(0xFFFDF4E1)

val SlateInk: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFF2F5F9) else Color(0xFF181D24)

val MutedInk: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF9BA6B4) else Color(0xFF68707A)

val PermanentBlue: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF60A5FA) else Color(0xFF1D4ED8)

val PermanentTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF1C2B45) else Color(0xFFEFF4FF)

val TemporaryOrange: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFBBF24) else Color(0xFFB45309)

val TemporaryTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF332917) else Color(0xFFFFF6E5)

val PresentGreen: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF2DD4BF) else Color(0xFF0F766E)

val PresentTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF142E2C) else Color(0xFFE6F4F1)

val HalfAmber: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFF5B841) else Color(0xFFD99B26)

val HalfTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF332815) else Color(0xFFFDF4E1)

val AbsentRed: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFB8C66) else Color(0xFFC85A32)

val AbsentTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF361F18) else Color(0xFFFBECE7)

private val EditorialColorScheme = lightColorScheme(
    primary = Color(0xFF1B365D),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEBF1F8),
    onPrimaryContainer = Color(0xFF1B365D),
    secondary = Color(0xFFD99B26),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDF4E1),
    onSecondaryContainer = Color(0xFFB45309),
    background = Color(0xFFFAF7F2),
    onBackground = Color(0xFF181D24),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF181D24),
    surfaceVariant = Color(0xFFF2ECE1),
    onSurfaceVariant = Color(0xFF68707A),
    outline = Color(0xFFE6DFD2),
    error = Color(0xFFC85A32),
    errorContainer = Color(0xFFFBECE7),
    onErrorContainer = Color(0xFFC85A32)
)

private val EditorialTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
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

private val DarkEditorialColorScheme = darkColorScheme(
    primary = Color(0xFF4B7BB8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1F2E42),
    onPrimaryContainer = Color(0xFFE9EFF6),
    secondary = Color(0xFFF0B43B),
    onSecondary = Color(0xFF1A1F24),
    background = Color(0xFF11161C),
    onBackground = Color(0xFFF2F4F8),
    surface = Color(0xFF1B222B),
    onSurface = Color(0xFFF2F4F8),
    surfaceVariant = Color(0xFF242D38),
    onSurfaceVariant = Color(0xFFA0AAB6),
    outline = Color(0xFF2D3744),
    error = Color(0xFFF07855),
    errorContainer = Color(0xFF382019),
    onErrorContainer = Color(0xFFF07855)
)

@Composable
fun FarmHisabTheme(
    themeMode: String = "LIGHT",
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        "DARK" -> true
        "SYSTEM" -> isSystemInDarkTheme()
        else -> false
    }
    CompositionLocalProvider(LocalIsDarkTheme provides useDark) {
        MaterialTheme(
            colorScheme = if (useDark) DarkEditorialColorScheme else EditorialColorScheme,
            typography = EditorialTypography,
            content = content
        )
    }
}
