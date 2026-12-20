@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package com.darayi.app.ui.theme

import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.darayi.app.R

object DarayiColors {
    val Background = Color(0xFF090F1A)
    val Surface = Color(0xFF101827)
    val SurfaceCard = Color(0xFF131E31)
    val SurfaceElevated = Color(0xFF1A2740)
    val CardBorder = Color(0xFF21314C)
    val HeroGradientTop = Color(0xFF172742)
    val HeroGradientBottom = Color(0xFF0F192B)
    val HeroBorder = Color(0xFF283D61)

    val Mint = Color(0xFF5FE3B5)
    val OnMint = Color(0xFF003828)
    val MintContainer = Color(0xFF143A31)
    val Negative = Color(0xFFFF7A8F)
    val NegativeContainer = Color(0xFF3A1A26)
    val Warning = Color(0xFFF3C86A)
    val WarningContainer = Color(0xFF382C16)

    val TextPrimary = Color(0xFFF3F6FC)
    val TextSecondary = Color(0xFF9EB0CA)
    val TextMuted = Color(0xFF7385A2)

    val CategoryPalette = listOf(
        Color(0xFFF3C86A), // طلا و سکه
        Color(0xFF6BB9FF), // ارز
        Color(0xFF5FE3B5), // بورس ایران
        Color(0xFFB79CFF), // رمزارز
        Color(0xFF94A6C2)  // سایر دارایی‌ها
    )
}

private val DarayiDarkScheme = darkColorScheme(
    primary = DarayiColors.Mint,
    onPrimary = DarayiColors.OnMint,
    primaryContainer = DarayiColors.MintContainer,
    onPrimaryContainer = DarayiColors.Mint,
    secondary = Color(0xFFB3C7BE),
    onSecondary = Color(0xFF1E352D),
    secondaryContainer = DarayiColors.SurfaceElevated,
    onSecondaryContainer = DarayiColors.TextPrimary,
    tertiary = Color(0xFFB79CFF),
    background = DarayiColors.Background,
    onBackground = DarayiColors.TextPrimary,
    surface = DarayiColors.Surface,
    onSurface = DarayiColors.TextPrimary,
    surfaceVariant = DarayiColors.SurfaceElevated,
    onSurfaceVariant = DarayiColors.TextSecondary,
    surfaceContainerLowest = DarayiColors.Background,
    surfaceContainerLow = DarayiColors.Surface,
    surfaceContainer = DarayiColors.SurfaceCard,
    surfaceContainerHigh = DarayiColors.SurfaceElevated,
    surfaceContainerHighest = Color(0xFF223352),
    outline = DarayiColors.CardBorder,
    outlineVariant = Color(0xFF1A273D),
    error = DarayiColors.Negative,
    onError = Color(0xFF4F0E1B),
    errorContainer = DarayiColors.NegativeContainer,
    onErrorContainer = Color(0xFFFFD9DF)
)

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private val TabularNumbers = "tnum"

val DarayiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 42.sp,
        fontFeatureSettings = TabularNumbers
    ),
    headlineLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontFeatureSettings = TabularNumbers
    ),
    headlineMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontFeatureSettings = TabularNumbers
    ),
    headlineSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 28.sp
    ),
    titleLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        fontFeatureSettings = TabularNumbers
    ),
    titleMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontFeatureSettings = TabularNumbers
    ),
    titleSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = TabularNumbers
    ),
    bodyLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        fontFeatureSettings = TabularNumbers
    ),
    bodySmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = TabularNumbers
    ),
    labelLarge = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = TabularNumbers
    ),
    labelMedium = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = TabularNumbers
    ),
    labelSmall = TextStyle(
        fontFamily = VazirmatnFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        fontFeatureSettings = TabularNumbers
    )
)

@Composable
fun DarayiTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialExpressiveTheme(
            colorScheme = DarayiDarkScheme,
            typography = DarayiTypography,
            content = content
        )
    }
}
