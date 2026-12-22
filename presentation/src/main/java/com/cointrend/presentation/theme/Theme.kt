package com.cointrend.presentation.theme

import androidx.compose.material3.ColorScheme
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
    val isDark: Boolean,
    /** Pure white theme for e-ink screens: outlines instead of fills, no animations. */
    val isEink: Boolean = false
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

private val OledCoinTrendColors = DarkCoinTrendColors.copy(
    background = StocksOledBackground,
    navigationBar = StocksOledNavigationBar,
    selectedChip = StocksOledSelectedChip,
    selectedCard = StocksOledSelectedCard,
    cardBackground = StocksOledCard
)

private val EinkCoinTrendColors = LightCoinTrendColors.copy(
    background = StocksEinkBackground,
    primaryText = StocksEinkPrimaryText,
    secondaryText = StocksEinkSecondaryText,
    navigationBar = StocksEinkNavigationBar,
    selectedChip = StocksEinkSelectedChip,
    selectedCard = StocksEinkSelectedCard,
    cardBackground = StocksEinkCard,
    isEink = true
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

private val StocksOledColorScheme = StocksDarkColorScheme.copy(
    background = StocksOledBackground,
    surface = StocksOledBackground,
    primary = StocksOledBackground,
    secondary = StocksOledBackground,
    surfaceVariant = StocksOledSelectedChip,
    tertiary = StocksOledSelectedCard,
    primaryContainer = StocksOledSelectedCard,
    // Cards and dialogs
    surfaceContainerLowest = StocksOledCard,
    surfaceContainerLow = StocksOledCard,
    surfaceContainer = StocksOledCard,
    surfaceContainerHigh = StocksOledCard,
    surfaceContainerHighest = StocksOledCard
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

private val StocksEinkColorScheme = StocksLightColorScheme.copy(
    background = StocksEinkBackground,
    onBackground = StocksEinkPrimaryText,
    surface = StocksEinkBackground,
    onSurface = StocksEinkPrimaryText,
    surfaceVariant = StocksEinkSelectedChip,
    onSurfaceVariant = StocksEinkPrimaryText,
    primary = StocksEinkBackground,
    secondary = StocksEinkBackground,
    tertiary = StocksEinkSelectedCard,
    primaryContainer = StocksEinkSelectedCard,
    onPrimaryContainer = StocksEinkPrimaryText,
    onSecondaryContainer = StocksEinkSecondaryText,
    onPrimary = StocksEinkSecondaryText,
    // Cards and dialogs
    surfaceContainerLowest = StocksEinkCard,
    surfaceContainerLow = StocksEinkCard,
    surfaceContainer = StocksEinkCard,
    surfaceContainerHigh = StocksEinkCard,
    surfaceContainerHighest = StocksEinkCard
)

@Composable
fun CoinTrendTheme(
    darkTheme: Boolean = true,
    // Pure black backgrounds for OLED screens, only used with the dark theme
    pureBlack: Boolean = false,
    // Pure white backgrounds and black text for e-ink screens, only used with the light theme
    pureWhite: Boolean = false,
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    // Wallpaper colors (Material You) take precedence over pure black and pure white
    val wallpaperScheme: ColorScheme? = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        val scheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        // Same roles as the app's own schemes: primary and secondary are the background
        scheme.copy(
            primary = scheme.surface,
            secondary = scheme.surface,
            background = scheme.surface,
            surfaceVariant = scheme.secondaryContainer,
            tertiary = scheme.surfaceContainerHighest,
            primaryContainer = scheme.surfaceContainerHighest
        )
    } else null

    val colorScheme = when {
        wallpaperScheme != null -> wallpaperScheme
        darkTheme && pureBlack -> StocksOledColorScheme
        darkTheme -> StocksDarkColorScheme
        pureWhite -> StocksEinkColorScheme
        else -> StocksLightColorScheme
    }

    val coinTrendColors = when {
        wallpaperScheme != null -> CoinTrendColors(
            background = wallpaperScheme.surface,
            primaryText = wallpaperScheme.onSurface,
            secondaryText = wallpaperScheme.onSurfaceVariant,
            navigationBar = wallpaperScheme.surfaceContainer,
            selectedChip = wallpaperScheme.secondaryContainer,
            selectedCard = wallpaperScheme.surfaceContainerHighest,
            cardBackground = wallpaperScheme.surfaceContainerHigh,
            isDark = darkTheme
        )
        darkTheme && pureBlack -> OledCoinTrendColors
        darkTheme -> DarkCoinTrendColors
        pureWhite -> EinkCoinTrendColors
        else -> LightCoinTrendColors
    }

    CompositionLocalProvider(
        LocalCoinTrendColors provides coinTrendColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
