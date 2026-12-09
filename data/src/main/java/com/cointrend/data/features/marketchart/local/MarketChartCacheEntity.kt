package com.cointrend.data.features.marketchart.local

import androidx.room.Entity

@Entity(
    tableName = "market_chart_cache",
    primaryKeys = ["coinId", "currency", "timeRange"]
)
data class MarketChartCacheEntity(
    val coinId: String,
    val currency: String, // Name of the domain Currency enum value
    val timeRange: String, // Name of the domain TimeRange enum value
    val dataPoints: String, // Encoded by MarketChartCacheMapper
    val fetchedAt: Long // Epoch millis
)
