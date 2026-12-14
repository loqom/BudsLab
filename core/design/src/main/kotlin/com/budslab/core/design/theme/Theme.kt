package com.budslab.core.design.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BudsColors {
    val Background = Color(0xFF000000)
    val Surface = Color(0xFF111111)
    val ElevatedSurface = Color(0xFF191919)
    val PrimaryText = Color(0xFFFFFFFF)
    val SecondaryText = Color(0xFFA0A0A0)
    val AccentRed = Color(0xFFE53935)
    val AccentRedDim = Color(0x33E53935)
    val Divider = Color(0xFF292929)
    val SuccessGreen = Color(0xFF4CAF50)
    val WarningAmber = Color(0xFFFFB300)
}

private val BudsDarkColorScheme = darkColorScheme(
    primary = BudsColors.AccentRed,
    onPrimary = BudsColors.PrimaryText,
    secondary = BudsColors.PrimaryText,
    onSecondary = BudsColors.Background,
    background = BudsColors.Background,
    onBackground = BudsColors.PrimaryText,
    surface = BudsColors.Surface,
    onSurface = BudsColors.PrimaryText,
    surfaceVariant = BudsColors.ElevatedSurface,
    onSurfaceVariant = BudsColors.SecondaryText,
    outline = BudsColors.Divider,
    error = BudsColors.AccentRed,
    onError = BudsColors.PrimaryText
)

val BudsTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        letterSpacing = (-0.5).sp,
        color = BudsColors.PrimaryText
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        letterSpacing = (-0.25).sp,
        color = BudsColors.PrimaryText
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = BudsColors.PrimaryText
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        color = BudsColors.PrimaryText
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        color = BudsColors.PrimaryText
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = BudsColors.PrimaryText
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = BudsColors.SecondaryText
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        color = BudsColors.PrimaryText
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.4.sp,
        color = BudsColors.SecondaryText
    )
)

@Composable
fun BudsLabTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BudsDarkColorScheme,
        typography = BudsTypography,
        content = content
    )
}
