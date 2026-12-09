package com.cointrend.domain.models

const val NUM_TOP_COINS_TO_SHOW = 250

const val TOP_COINS_MINUTES_REFRESH_PERIOD = 60
const val TRENDING_COINS_MINUTES_REFRESH_PERIOD = 120
const val FAVOURITE_COINS_MINUTES_REFRESH_PERIOD = 30
const val PORTFOLIO_MINUTES_REFRESH_PERIOD = 30
const val COIN_MARKET_DATA_REFRESH_PERIOD = 120

/**
 * Minutes a price chart is reused before being requested again.
 * Longer ranges change little in a few hours, so they can be cached longer.
 */
fun marketChartCacheMinutes(timeRange: TimeRange): Long {
    return when (timeRange) {
        TimeRange.Day -> 10L
        TimeRange.Week -> 30L
        TimeRange.Month -> 60L
        TimeRange.SixMonths -> 360L
        TimeRange.Year -> 720L
        TimeRange.Max -> 1440L
    }
}
