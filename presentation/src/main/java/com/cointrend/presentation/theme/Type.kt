package com.cointrend.presentation.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val DefaultTypography = Typography()

/**
 * Tabular figures: all digits have the same width, so that prices and values line up in lists
 * and don't change width when they are refreshed. Letters are not affected.
 */
private fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

// Material typography with tabular figures in every style
val Typography = Typography(
    displayLarge = DefaultTypography.displayLarge.tabular(),
    displayMedium = DefaultTypography.displayMedium.tabular(),
    displaySmall = DefaultTypography.displaySmall.tabular(),
    headlineLarge = DefaultTypography.headlineLarge.tabular(),
    headlineMedium = DefaultTypography.headlineMedium.tabular(),
    headlineSmall = DefaultTypography.headlineSmall.tabular(),
    titleLarge = DefaultTypography.titleLarge.tabular(),
    titleMedium = DefaultTypography.titleMedium.tabular(),
    titleSmall = DefaultTypography.titleSmall.tabular(),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ).tabular(),
    bodyMedium = DefaultTypography.bodyMedium.tabular(),
    bodySmall = DefaultTypography.bodySmall.tabular(),
    labelLarge = DefaultTypography.labelLarge.tabular(),
    labelMedium = DefaultTypography.labelMedium.tabular(),
    labelSmall = DefaultTypography.labelSmall.tabular()
)
