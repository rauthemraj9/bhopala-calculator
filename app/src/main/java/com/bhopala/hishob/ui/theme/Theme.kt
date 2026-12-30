package com.bhopala.hishob.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val BgOffWhite = Color(0xFFF7F8F4)
val CardWhite = Color(0xFFFFFFFF)
val CardBorder = Color(0xFFDDE3D9)
val GourdGreen = Color(0xFF1F6B3B)
val GourdGreenSoft = Color(0xFFE5F2EA)
val EarthyAmber = Color(0xFF9C610C)
val EarthyAmberSoft = Color(0xFFFBF1E1)
val ClayRed = Color(0xFFB43B2F)
val ClayRedSoft = Color(0xFFFAE8E6)
val TextCharcoal = Color(0xFF1C201D)
val TextMuted = Color(0xFF536255)

private val DaylightColors = lightColorScheme(
    primary = GourdGreen,
    onPrimary = Color.White,
    primaryContainer = GourdGreenSoft,
    onPrimaryContainer = GourdGreen,
    secondary = EarthyAmber,
    onSecondary = Color.White,
    secondaryContainer = EarthyAmberSoft,
    onSecondaryContainer = EarthyAmber,
    error = ClayRed,
    onError = Color.White,
    errorContainer = ClayRedSoft,
    onErrorContainer = ClayRed,
    background = BgOffWhite,
    onBackground = TextCharcoal,
    surface = CardWhite,
    onSurface = TextCharcoal,
    surfaceVariant = Color(0xFFEEF2EB),
    onSurfaceVariant = TextMuted,
    outline = CardBorder
)

val TabularNumberStyle = TextStyle(
    fontFeatureSettings = "tnum"
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        color = TextCharcoal
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = TextCharcoal
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        color = TextCharcoal
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = TextMuted
    )
)

@Composable
fun BhopalaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DaylightColors,
        typography = AppTypography,
        content = content
    )
}
