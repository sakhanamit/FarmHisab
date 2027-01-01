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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val LocalIsDarkTheme = compositionLocalOf { false }

// Strict 8-Point Grid Spacing System
object GridSpacing {
    val xs = 8.dp
    val sm = 16.dp
    val md = 24.dp
    val lg = 32.dp
    val screenPadding = 16.dp
    val sectionGap = 16.dp
    val cardPadding = 16.dp
    val cardRadius = 24.dp
    val tileRadius = 16.dp
    val pillRadius = 999.dp
}

// Synced with Figma "FarmHisab Tokens" & "FarmHisab Dark Tokens" + Layered Glassmorphism tokens
val CanvasBg: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF0F141A) else Color(0xFFF8F5EE)

val CardSurface: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF18202A) else Color(0xFFFFFFFF)

val GlassCardSurface: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xA6192330) else Color(0xB3FFFFFF)

val GlassHighlightTop: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0x2EFFFFFF) else Color(0xEEFFFFFF)

val GlassCardElevated: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xCC1E2936) else Color(0xD9FFFFFF)

val GlassBorder: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0x38FFFFFF) else Color(0xF0FFFFFF)

val AmbientGreenGlow: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0x3D52B788) else Color(0x33235D3A)

val AmbientAmberGlow: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0x2EF5B841) else Color(0x2AD99B26)

val AmbientTealGlow: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0x2B2DD4BF) else Color(0x261E7B47)

val AmbientHighlightGlow: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0x1694A3B8) else Color(0x4DFFFFFF)

val CardBorder: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF2C3847) else Color(0xFFE6DFD2)

val SubtleSurface: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF222C38) else Color(0xFFF2ECE1)

val ForestPrimary: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF52B788) else Color(0xFF235D3A)

val ForestAccent: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF74C69D) else Color(0xFF2E7D4F)

val ForestTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF183123) else Color(0xFFE8F3EC)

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
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF52B788) else Color(0xFF1E7B47)

val PresentTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF163322) else Color(0xFFE7F5ED)

val HalfAmber: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFF5B841) else Color(0xFFD99B26)

val HalfTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF332815) else Color(0xFFFDF4E1)

val AbsentRed: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFFFB8C66) else Color(0xFFB84A22)

val AbsentTint: Color
    @Composable get() = if (LocalIsDarkTheme.current) Color(0xFF361F18) else Color(0xFFFBECE7)

private val EditorialColorScheme = lightColorScheme(
    primary = Color(0xFF235D3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F3EC),
    onPrimaryContainer = Color(0xFF1B4332),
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

// Strictly 4 font sizes across the entire design system:
// 1. Hero KPI: 32.sp   2. Heading: 20.sp   3. Body/Item: 15.sp   4. Caption/Pill: 12.sp
private val EditorialTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.2.sp
    )
)

private val DarkEditorialColorScheme = darkColorScheme(
    primary = Color(0xFF52B788),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF183123),
    onPrimaryContainer = Color(0xFFE8F3EC),
    secondary = Color(0xFFF0B43B),
    onSecondary = Color(0xFF1A1F24),
    background = Color(0xFF0F141A),
    onBackground = Color(0xFFF2F5F9),
    surface = Color(0xFF18202A),
    onSurface = Color(0xFFF2F5F9),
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
