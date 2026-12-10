package com.cointrend.data.features.portfolio

import com.cointrend.data.features.marketdata.CoinMarketDataLocalDataSource
import com.cointrend.data.features.marketdata.CoinMarketDataRemoteDataSource
import com.cointrend.domain.features.portfolio.PortfolioRepository
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.portfolio.models.PortfolioRefreshParams
import com.cointrend.domain.models.CoinWithMarketData
import com.cointrend.domain.models.idsOfCoinsToRefresh
import com.cointrend.domain.models.lastUpdateOrNow
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import javax.inject.Inject

class PortfolioRepositoryImpl @Inject constructor(
    private val localSource: PortfolioLocalDataSource,
    private val marketDataRemoteDataSource: CoinMarketDataRemoteDataSource,
    private val marketDataLocalDataSource: CoinMarketDataLocalDataSource,
    private val dispatchers: DispatcherProvider
) : PortfolioRepository {

    override fun getDataFlow(inputParams: Unit): Flow<PortfolioData> {
        return localSource.getAllHoldingsFlow()
            .distinctUntilChanged()
            .map {
                PortfolioData(
                    holdings = it,
                    lastUpdate = getLastUpdateDate(it)
                )
            }.flowOn(dispatchers.default)
    }

    override suspend fun refreshData(params: PortfolioRefreshParams): Result<Unit> {
        return Result.runCatching {
            withContext(dispatchers.default) {
                // Only the coins whose market data is outdated are requested: coins recently
                // refreshed by other screens (e.g. the top coins list) are skipped.
                // The holdings are read without decrypting them, so prices can be refreshed while locked
                val coinsIdsList = localSource.getHoldingCoins()
                    .idsOfCoinsToRefresh(maxAgeMinutes = params.maxDataAgeMinutes)

                if (coinsIdsList.isNotEmpty()) {
                    val coinsMarketData = marketDataRemoteDataSource.retrieveCoinsMarketData(
                        coinIdsList = coinsIdsList,
                        currency = params.currency,
                        timeRange = params.timeRange
                    ).getOrElse { throw it }

                    marketDataLocalDataSource.insertCoinsMarketData(
                        coinIdsList = coinsIdsList,
                        coinsMarketData = coinsMarketData
                    )
                }
            }
        }
    }

    override suspend fun saveHolding(holding: Holding): Result<Unit> {
        return Result.runCatching {
            localSource.insertHolding(holding = holding)
        }
    }

    override suspend fun removeHolding(coinId: String): Result<Unit> {
        return Result.runCatching {
            localSource.deleteHolding(coinId = coinId)
        }
    }

    override suspend fun reorderHoldings(coinIds: List<String>): Result<Unit> {
        return Result.runCatching {
            localSource.reorderHoldings(coinIds = coinIds)
        }
    }

    override suspend fun getHolding(coinId: String): Result<Holding?> {
        return Result.runCatching {
            localSource.getHolding(coinId = coinId)
        }
    }

    // Gets the least recent last update date among the holdings
    private fun getLastUpdateDate(holdings: List<HoldingWithMarketData>): LocalDateTime {
        return holdings.minOfOrNull {
            it.coin.lastUpdateOrNow()
        } ?: LocalDateTime.now()
    }

}

interface PortfolioLocalDataSource {

    fun getAllHoldingsFlow(): Flow<List<HoldingWithMarketData>>
    suspend fun getHoldingCoins(): List<CoinWithMarketData>
    suspend fun getHoldingsIds(): List<String>
    suspend fun getHolding(coinId: String): Holding?
    suspend fun insertHolding(holding: Holding)
    suspend fun deleteHolding(coinId: String)
    suspend fun reorderHoldings(coinIds: List<String>)

}
