package com.cointrend.data.features.marketchart.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
abstract class MarketChartCacheDao {

    @Query("SELECT * FROM market_chart_cache WHERE coinId = :coinId AND currency = :currency AND timeRange = :timeRange")
    abstract suspend fun getChart(coinId: String, currency: String, timeRange: String): MarketChartCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertChart(chart: MarketChartCacheEntity)

    @Query("DELETE FROM market_chart_cache WHERE fetchedAt < :olderThanMillis")
    abstract suspend fun deleteChartsOlderThan(olderThanMillis: Long)

}
