package com.cointrend.presentation.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

// Adjustments for the pure white (e-ink) theme. E-ink screens show few shades of grey and
// refresh slowly, so cards are outlined instead of filled and animations are skipped.

private val EinkOutlineWidth = 1.dp

/** Outline of cards and panels in the e-ink theme, null in the other themes. */
@Composable
@ReadOnlyComposable
fun einkCardBorder(): BorderStroke? {
    val colors = CoinTrendTheme.colors
    return if (colors.isEink) BorderStroke(EinkOutlineWidth, colors.primaryText) else null
}

/** Card background of panels (settings, market data), outlined in the e-ink theme. */
fun Modifier.cardSurface(colors: CoinTrendColors, shape: Shape): Modifier {
    val filled = background(color = colors.cardBackground, shape = shape)
    return if (colors.isEink) filled.border(EinkOutlineWidth, colors.primaryText, shape) else filled
}

/** Colours of the price change boxes. */
@Immutable
data class TrendBoxStyle(
    val container: Color,
    val content: Color,
    val border: BorderStroke?
)

/**
 * Price change boxes are filled with the trend colour (green or red) and have white text. On
 * e-ink both colours become similar greys, so the box is outlined in black instead and the sign
 * of the percentage shows the direction.
 */
@Composable
@ReadOnlyComposable
fun trendBoxStyle(trendColor: Color): TrendBoxStyle {
    val colors = CoinTrendTheme.colors
    return if (colors.isEink) {
        TrendBoxStyle(
            container = Color.Transparent,
            content = colors.primaryText,
            border = BorderStroke(EinkOutlineWidth, colors.primaryText)
        )
    } else {
        TrendBoxStyle(container = trendColor, content = Color.White, border = null)
    }
}
