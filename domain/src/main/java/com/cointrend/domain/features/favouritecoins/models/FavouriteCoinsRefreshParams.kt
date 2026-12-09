package com.cointrend.domain.features.favouritecoins.models

import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.TimeRange

data class FavouriteCoinsRefreshParams(
    val currency: Currency,
    val timeRange: TimeRange,
    /** Only coins with market data older than this are refreshed. Null refreshes all the coins. */
    val maxDataAgeMinutes: Long? = null
)
