package com.cointrend.data.features.marketchart

import com.cointrend.data.api.coingecko.CoinGeckoApiService
import com.cointrend.data.features.marketchart.local.MarketChartCacheDao
import com.cointrend.data.features.marketchart.local.MarketChartCacheEntity
import com.cointrend.data.features.marketchart.local.MarketChartCacheMapper
import com.cointrend.data.mappers.CoinGeckoDataMapper
import com.cointrend.domain.features.marketchart.MarketChartRepository
import com.cointrend.domain.features.marketchart.models.MarketChartDataPoint
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.TimeRange
import com.cointrend.domain.models.marketChartCacheMinutes
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.TimeUnit
import javax.inject.Inject

class MarketChartRepositoryImpl @Inject constructor(
    private val coinGeckoApiService: CoinGeckoApiService,
    private val mapper: CoinGeckoDataMapper,
    private val cacheDao: MarketChartCacheDao,
    private val cacheMapper: MarketChartCacheMapper,
    private val dispatchers: DispatcherProvider
) : MarketChartRepository {

    override suspend fun getMarketChartData(
        coinId: String,
        currency: Currency,
        timeRange: TimeRange
    ): Result<List<MarketChartDataPoint>> {
        val now = System.currentTimeMillis()

        val cachedChart = getCachedChart(coinId, currency, timeRange)
        val maxAgeMillis = TimeUnit.MINUTES.toMillis(marketChartCacheMinutes(timeRange))

        // A recent enough chart is returned without calling the API
        if (cachedChart != null && now - cachedChart.first < maxAgeMillis) {
            Timber.d("Market chart cache HIT: $coinId $currency $timeRange")
            return Result.success(cachedChart.second)
        }

        val remoteResult = Result.runCatching {
            withContext(dispatchers.default) {
                val result = withContext(dispatchers.io) {
                    coinGeckoApiService.getCoinMarketChart(
                        coinId = coinId,
                        currency = mapper.mapCurrencyToCoinGeckoApiValue(currency),
                        days = mapper.mapTimeRangeToCoinGeckoApiValue(timeRange)
                    )
                }

                mapper.mapMarketChartDataPointList(result)
            }
        }

        remoteResult.onSuccess {
            saveChart(coinId, currency, timeRange, dataPoints = it, fetchedAt = now)
        }

        // When the API is not reachable (offline, rate limited...) an outdated chart is better than an error
        if (remoteResult.isFailure && cachedChart != null) {
            Timber.d("Market chart request failed, returning outdated cached chart: $coinId $currency $timeRange")
            return Result.success(cachedChart.second)
        }

        return remoteResult
    }

    /** Returns the fetch time in epoch millis and the data points of the cached chart, if any. */
    private suspend fun getCachedChart(
        coinId: String,
        currency: Currency,
        timeRange: TimeRange
    ): Pair<Long, List<MarketChartDataPoint>>? {
        return try {
            withContext(dispatchers.io) {
                cacheDao.getChart(coinId = coinId, currency = currency.name, timeRange = timeRange.name)
            }?.let { entity ->
                cacheMapper.decode(entity.dataPoints)
                    ?.takeIf { it.isNotEmpty() }
                    ?.let { Pair(entity.fetchedAt, it) }
            }
        } catch (e: Exception) {
            Timber.e("Market chart cache read ERROR: $e")
            null
        }
    }

    private suspend fun saveChart(
        coinId: String,
        currency: Currency,
        timeRange: TimeRange,
        dataPoints: List<MarketChartDataPoint>,
        fetchedAt: Long
    ) {
        if (dataPoints.isEmpty()) return

        try {
            withContext(dispatchers.io) {
                cacheDao.insertChart(
                    MarketChartCacheEntity(
                        coinId = coinId,
                        currency = currency.name,
                        timeRange = timeRange.name,
                        dataPoints = cacheMapper.encode(dataPoints),
                        fetchedAt = fetchedAt
                    )
                )

                // Keeps the cache small by removing charts that haven't been opened for a while
                cacheDao.deleteChartsOlderThan(
                    olderThanMillis = fetchedAt - TimeUnit.DAYS.toMillis(CACHE_RETENTION_DAYS)
                )
            }
        } catch (e: Exception) {
            Timber.e("Market chart cache write ERROR: $e")
        }
    }

    companion object {
        private const val CACHE_RETENTION_DAYS = 7L
    }

}
