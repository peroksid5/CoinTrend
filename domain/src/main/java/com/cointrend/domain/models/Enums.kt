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
