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
    Favourites,
    Portfolio
}
