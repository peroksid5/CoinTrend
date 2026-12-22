package com.cointrend.domain.models

enum class Ordering {
    MarketCapAsc,
    MarketCapDesc,
    PriceAsc,
    PriceDesc,
    PriceChangeAsc,
    PriceChangeDesc,
    NameAsc,
    NameDesc
}

enum class Currency {
    USD,
    EUR,
    BTC,
    JPY,
    CNY,
    CHF,
    GBP
}

enum class TimeRange {
    Day,
    Week,
    Month,
    SixMonths,
    Year,
    Max
}

enum class ThemeMode {
    System,
    Light,
    Dark
}

/** Tab shown when the app is opened. */
enum class StartScreen {
    Market,
    Portfolio
}

/** How long the app can stay in background before asking to unlock again. */
enum class RelockTimeout(val seconds: Int) {
    Immediately(0),
    Seconds30(30),
    Minute1(60),
    Minutes5(300),
    Minutes15(900)
}

/** Order of the coins in the portfolio. */
enum class PortfolioSort {
    /** Coins owned first, by value; then watched coins by name. */
    Value,
    /** By price change over the period selected in the settings. */
    PriceChange,
    Name,
    /** Order chosen by the user by dragging the coins. */
    Custom
}

/** Decimal and thousands separators of numbers. */
enum class NumberFormatStyle {
    /** From the system language and region */
    System,
    /** 1.234,56 */
    CommaDecimal,
    /** 1,234.56 */
    DotDecimal,
    /** 1 234,56 */
    SpaceGrouping
}

/** How often prices are refreshed automatically while the app is open. */
enum class AutoRefreshInterval(val minutes: Int) {
    Minute1(1),
    Minutes2(2),
    Minutes5(5),
    Minutes10(10),
    Minutes15(15)
}
