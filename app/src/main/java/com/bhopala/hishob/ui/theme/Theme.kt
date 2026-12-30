package com.bhopala.hishob.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import com.bhopala.hishob.data.FontScalePref
import com.bhopala.hishob.data.ThemeAccent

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

private val BlueAccent = Color(0xFF1D5B8A)
private val BlueAccentSoft = Color(0xFFE6F0F8)
private val BrownAccent = Color(0xFF6B4423)
private val BrownAccentSoft = Color(0xFFF5ECE4)

val TabularNumberStyle = TextStyle(
    fontFeatureSettings = "tnum"
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 21.sp,
        lineHeight = 27.sp,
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
fun BhopalaTheme(
    accent: ThemeAccent = ThemeAccent.GREEN,
    fontScale: FontScalePref = FontScalePref.NORMAL,
    content: @Composable () -> Unit
) {
    val (primary, primarySoft) = when (accent) {
        ThemeAccent.GREEN -> GourdGreen to GourdGreenSoft
        ThemeAccent.BLUE -> BlueAccent to BlueAccentSoft
        ThemeAccent.BROWN -> BrownAccent to BrownAccentSoft
    }

    val scheme = lightColorScheme(
        primary = primary,
        onPrimary = Color.White,
        primaryContainer = primarySoft,
        onPrimaryContainer = primary,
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

    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontScale.scale
    )

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = scheme,
            typography = AppTypography,
            content = content
        )
    }
}
