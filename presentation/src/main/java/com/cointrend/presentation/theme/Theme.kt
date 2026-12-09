package com.cointrend.presentation.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * App specific colors that are not covered by the Material color scheme.
 * Access them from Composables through [CoinTrendTheme.colors].
 */
@Immutable
data class CoinTrendColors(
    val background: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val navigationBar: Color,
    val selectedChip: Color,
    val selectedCard: Color,
    val cardBackground: Color,
    val isDark: Boolean
)

private val DarkCoinTrendColors = CoinTrendColors(
    background = StocksDarkBackground,
    primaryText = StocksDarkPrimaryText,
    secondaryText = StocksDarkSecondaryText,
    navigationBar = StocksDarkTopAppBarCollapsed,
    selectedChip = StocksDarkSelectedChip,
    selectedCard = StocksDarkSelectedCard,
    cardBackground = StocksDarkBackgroundTranslucent,
    isDark = true
)

private val LightCoinTrendColors = CoinTrendColors(
    background = StocksLightBackground,
    primaryText = StocksLightPrimaryText,
    secondaryText = StocksLightSecondaryText,
    navigationBar = StocksLightTopAppBarCollapsed,
    selectedChip = StocksLightSelectedChip,
    selectedCard = StocksLightSelectedCard,
    cardBackground = StocksLightBackgroundTranslucent,
    isDark = false
)

private val LocalCoinTrendColors = staticCompositionLocalOf { DarkCoinTrendColors }

object CoinTrendTheme {
    val colors: CoinTrendColors
        @Composable
        @ReadOnlyComposable
        get() = LocalCoinTrendColors.current
}

private val StocksDarkColorScheme = darkColorScheme(
    background = StocksDarkBackground,
    onBackground = StocksDarkPrimaryText,
    surface = StocksDarkBackground,
    surfaceVariant = StocksDarkSelectedChip,
    onSurfaceVariant = StocksDarkPrimaryText,
    primary = StocksDarkBackground,
    secondary = StocksDarkBackground,
    tertiary = StocksDarkSelectedCard,
    onSurface = StocksDarkPrimaryText,
    onPrimaryContainer = StocksDarkPrimaryText,
    primaryContainer = StocksDarkSelectedCard,
    onSecondaryContainer = StocksDarkSecondaryText,
    onPrimary = StocksDarkSecondaryText // For Modifier.selectable() items in SettingsScreen
)

private val StocksLightColorScheme = lightColorScheme(
    background = StocksLightBackground,
    onBackground = StocksLightPrimaryText,
    surface = StocksLightBackground,
    surfaceVariant = StocksLightSelectedChip,
    onSurfaceVariant = StocksLightPrimaryText,
    primary = StocksLightBackground,
    secondary = StocksLightBackground,
    tertiary = StocksLightSelectedCard,
    onSurface = StocksLightPrimaryText,
    onPrimaryContainer = StocksLightPrimaryText,
    primaryContainer = StocksLightSelectedCard,
    onSecondaryContainer = StocksLightSecondaryText,
    onPrimary = StocksLightSecondaryText,
    // Neutral containers so that cards and dialogs are white instead of the default purple tint
    surfaceContainerLowest = StocksLightCard,
    surfaceContainerLow = StocksLightCard,
    surfaceContainer = StocksLightCard,
    surfaceContainerHigh = StocksLightCard,
    surfaceContainerHighest = StocksLightCard
)

@Composable
fun CoinTrendTheme(
    darkTheme: Boolean = true,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> StocksDarkColorScheme
        else -> StocksLightColorScheme
    }

    CompositionLocalProvider(
        LocalCoinTrendColors provides if (darkTheme) DarkCoinTrendColors else LightCoinTrendColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
