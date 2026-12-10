package com.cointrend.data.features.marketdata.remote

import com.cointrend.data.api.coingecko.CoinGeckoApiService
import com.cointrend.data.features.marketdata.CoinMarketDataRemoteDataSource
import com.cointrend.data.mappers.CoinGeckoDataMapper
import com.cointrend.domain.models.CoinMarketData
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.TimeRange
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.withContext
import javax.inject.Inject

class CoinGeckoCoinMarketDataRemoteDataSource @Inject constructor(
    private val coinGeckoApiService: CoinGeckoApiService,
    private val mapper: CoinGeckoDataMapper,
    private val dispatchers: DispatcherProvider
) : CoinMarketDataRemoteDataSource {

    override suspend fun retrieveCoinMarketData(
        coinId: String,
        currency: Currency
    ): Result<CoinMarketData> {
        return Result.runCatching {
            val coinMarketData = withContext(dispatchers.io) {
                coinGeckoApiService.getCoinsMarkets(
                    currency = mapper.mapCurrencyToCoinGeckoApiValue(currency),
                    includeSparkline7dData = true,
                    // All the intervals are requested because the mapper picks the one of the
                    // price change period selected in the settings. Requesting only 7d left the
                    // price change empty for the 30d, 200d and 1y periods.
                    priceChangePercentageIntervals = ALL_PRICE_CHANGE_INTERVALS,
                    coinIds = coinId
                ).first()
            }

            mapper.mapCoinMarketData(coinMarketData)
        }
    }

    override suspend fun retrieveCoinsMarketData(
        coinIdsList: List<String>,
        currency: Currency,
        timeRange: TimeRange
    ): Result<List<CoinMarketData>> {
        return Result.runCatching {
            val coinsMarketData = withContext(dispatchers.io) {
                coinGeckoApiService.getCoinsMarkets(
                    currency = mapper.mapCurrencyToCoinGeckoApiValue(currency),
                    includeSparkline7dData = mapper.mapTimeRangeToIncludeSparkline7dData(timeRange = timeRange),
                    priceChangePercentageIntervals = mapper.mapTimeRangeToPriceChangeCoinGeckoApiValue(timeRange = timeRange),
                    coinIds = coinIdsList.joinToString(",")
                )
            }

            val mappedCoins = mapper.mapCoinsWithMarketDataList(coinsMarketData)
            val marketDataList = mutableListOf<CoinMarketData>()

            coinIdsList.forEach { id ->
                mappedCoins.find {
                    it.id == id
                }?.marketData?.let { data ->
                    marketDataList.add(data)
                } ?: throw IllegalStateException("The retrieved coins market data list does not contain data of coin with id '$id'.")
            }

            marketDataList
        }
    }

}

private const val ALL_PRICE_CHANGE_INTERVALS = "24h,7d,30d,200d,1y"
