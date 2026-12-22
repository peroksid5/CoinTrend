package com.cointrend.presentation.models

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.ui.graphics.vector.ImageVector
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.AutoRefreshInterval
import com.cointrend.domain.models.NumberFormatStyle
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.RelockTimeout
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import com.cointrend.domain.models.TimeRange
import com.cointrend.presentation.R

enum class MarketChartTimeRangeUi(
    val timeRange: TimeRange,
    val uiString: String
) {
    Day(TimeRange.Day, "24H"),
    Week(TimeRange.Week, "1W"),
    Month(TimeRange.Month, "1M"),
    SixMonths(TimeRange.SixMonths, "6M"),
    Year(TimeRange.Year, "1Y"),
    //Max(TimeRange.Max, "MAX") // Not supported by free CoinGecko API anymore
}

// Enum used in SettingsScreen to allow the user to choose the default price change period
// to be displayed in the coins lists.
// It contains less options than TimeRange because the CoinGecko API coins/markets doesn't support
// the other values when retrieving the coins lists. The other values are supported by the market_chart API instead.
enum class SettingsPriceChangePeriodUi(
    val timeRange: TimeRange,
    val uiString: String
) {
    Day(TimeRange.Day, "24 Hours"),
    Week(TimeRange.Week, "1 Week"),
    Month(TimeRange.Month, "1 Month"),
    SixMonths(TimeRange.SixMonths, "6 Months"),
    Year(TimeRange.Year, "1 Year")
}

enum class BottomNavigationItem(
    val route: Screen,
    val icon: ImageVector,
    @param:StringRes val title: Int
) {

    Market(
        route = Screen.CoinsList,
        icon = Icons.AutoMirrored.Filled.TrendingUp,
        title = R.string.market
    ),
    Portfolio(
        route = Screen.Portfolio,
        icon = Icons.Default.AccountBalanceWallet,
        title = R.string.portfolio
    ),
    Settings(
        route = Screen.Settings,
        icon = Icons.Default.Settings,
        title = R.string.settings
    )

}

/** Currencies offered in the settings. */
enum class SettingsCurrencyUi(
    val currency: Currency,
    val uiString: String
) {
    USD(Currency.USD, "US Dollar (USD)"),
    EUR(Currency.EUR, "Euro (EUR)"),
    GBP(Currency.GBP, "British Pound (GBP)"),
    CHF(Currency.CHF, "Swiss Franc (CHF)"),
    JPY(Currency.JPY, "Japanese Yen (JPY)"),
    CNY(Currency.CNY, "Chinese Yuan (CNY)"),
    BTC(Currency.BTC, "Bitcoin (BTC)")
}

enum class SettingsStartScreenUi(
    val startScreen: StartScreen,
    val uiString: String
) {
    Market(StartScreen.Market, "Market"),
    Portfolio(StartScreen.Portfolio, "Portfolio")
}

enum class SettingsThemeModeUi(
    val themeMode: ThemeMode,
    val uiString: String
) {
    System(ThemeMode.System, "System default"),
    Light(ThemeMode.Light, "Light"),
    Dark(ThemeMode.Dark, "Dark")
}

enum class SettingsNumberFormatUi(
    val numberFormat: NumberFormatStyle,
    val uiString: String
) {
    System(NumberFormatStyle.System, "System"),
    CommaDecimal(NumberFormatStyle.CommaDecimal, "1.234,56"),
    DotDecimal(NumberFormatStyle.DotDecimal, "1,234.56"),
    SpaceGrouping(NumberFormatStyle.SpaceGrouping, "1 234,56")
}

enum class SettingsAutoRefreshIntervalUi(
    val interval: AutoRefreshInterval,
    val uiString: String
) {
    Minute1(AutoRefreshInterval.Minute1, "1 minute"),
    Minutes2(AutoRefreshInterval.Minutes2, "2 minutes"),
    Minutes5(AutoRefreshInterval.Minutes5, "5 minutes"),
    Minutes10(AutoRefreshInterval.Minutes10, "10 minutes"),
    Minutes15(AutoRefreshInterval.Minutes15, "15 minutes")
}

enum class SettingsRelockTimeoutUi(
    val timeout: RelockTimeout,
    val uiString: String
) {
    Immediately(RelockTimeout.Immediately, "Immediately"),
    Seconds30(RelockTimeout.Seconds30, "After 30 seconds"),
    Minute1(RelockTimeout.Minute1, "After 1 minute"),
    Minutes5(RelockTimeout.Minutes5, "After 5 minutes"),
    Minutes15(RelockTimeout.Minutes15, "After 15 minutes")
}

enum class PortfolioSortUi(
    val sort: PortfolioSort,
    val uiString: String
) {
    Value(PortfolioSort.Value, "Value"),
    PriceChange(PortfolioSort.PriceChange, "Price change"),
    Name(PortfolioSort.Name, "Name"),
    Custom(PortfolioSort.Custom, "Custom order")
}
