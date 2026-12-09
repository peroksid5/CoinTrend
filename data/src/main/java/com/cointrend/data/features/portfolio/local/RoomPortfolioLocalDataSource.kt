package com.cointrend.data.features.portfolio.local

import com.cointrend.data.features.portfolio.PortfolioLocalDataSource
import com.cointrend.data.mappers.RoomDataMapper
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class RoomPortfolioLocalDataSource @Inject constructor(
    private val dao: HoldingsDao,
    private val mapper: RoomDataMapper,
    private val dispatchers: DispatcherProvider
) : PortfolioLocalDataSource {

    override fun getAllHoldingsFlow(): Flow<List<HoldingWithMarketData>> {
        return dao.getAllHoldings()
            .flowOn(dispatchers.io)
            .map {
                mapper.mapHoldingWithMarketDataList(it)
            }
    }

    override suspend fun getHoldingsIds(): List<String> {
        return withContext(dispatchers.io) {
            dao.getAllHoldingsIds()
        }
    }

    override suspend fun getHolding(coinId: String): Holding? {
        return withContext(dispatchers.io) {
            dao.getHolding(coinId = coinId)
        }?.let {
            mapper.mapHolding(it)
        }
    }

    override suspend fun insertHolding(holding: Holding) {
        val mappedHolding = mapper.mapHoldingEntity(holding)

        withContext(dispatchers.io) {
            dao.insertHolding(holding = mappedHolding)
        }
    }

    override suspend fun deleteHolding(coinId: String) {
        withContext(dispatchers.io) {
            dao.deleteHolding(coinId = coinId)
        }
    }

}
