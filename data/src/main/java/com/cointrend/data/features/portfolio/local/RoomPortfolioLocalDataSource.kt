package com.cointrend.data.features.portfolio.local

import com.cointrend.data.features.portfolio.PortfolioLocalDataSource
import com.cointrend.data.mappers.RoomDataMapper
import com.cointrend.data.security.HoldingPayload
import com.cointrend.data.security.KeystoreHoldingsVault
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import com.cointrend.domain.models.CoinWithMarketData
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

/**
 * Stores the holdings encrypted with the key of [KeystoreHoldingsVault].
 * While the vault is locked the holdings flow doesn't emit and holdings can't be read or saved.
 */
class RoomPortfolioLocalDataSource @Inject constructor(
    private val dao: HoldingsDao,
    private val vault: KeystoreHoldingsVault,
    private val mapper: RoomDataMapper,
    private val dispatchers: DispatcherProvider
) : PortfolioLocalDataSource {

    @OptIn(ExperimentalCoroutinesApi::class)
    override fun getAllHoldingsFlow(): Flow<List<HoldingWithMarketData>> {
        return vault.dekFlow.flatMapLatest { key ->
            if (key == null) {
                emptyFlow()
            } else {
                dao.getAllHoldingsFlow().map { holdings ->
                    holdings.mapNotNull { entity ->
                        val payload = vault.decrypt(key, entity.holding.payload)?.let { HoldingPayload.decode(it) }

                        if (payload == null) {
                            Timber.e("Holding ${entity.holding.id} cannot be decrypted, skipped")
                            null
                        } else {
                            mapper.mapHoldingWithMarketData(entity, payload)
                        }
                    }
                }
            }
        }.flowOn(dispatchers.io)
    }

    override suspend fun getHoldingCoins(): List<CoinWithMarketData> {
        return withContext(dispatchers.io) {
            dao.getAllHoldings().map { mapper.mapHoldingCoin(it) }
        }
    }

    override suspend fun getHoldingsIds(): List<String> {
        return withContext(dispatchers.io) {
            dao.getAllHoldingsIds()
        }
    }

    override suspend fun getHolding(coinId: String): Holding? {
        val key = vault.dekFlow.value ?: return null

        val entity = withContext(dispatchers.io) {
            dao.getHolding(coinId = coinId)
        } ?: return null

        val payload = vault.decrypt(key, entity.payload)?.let { HoldingPayload.decode(it) } ?: return null

        return mapper.mapHolding(entity, payload)
    }

    override suspend fun insertHolding(holding: Holding) {
        withContext(dispatchers.io) {
            val encryptedPayload = vault.encrypt(mapper.mapHoldingPayload(holding).encode())

            // An existing coin keeps its position in the custom order, a new one goes last
            val position = dao.getHolding(coinId = holding.coin.id)?.position
                ?: ((dao.getMaxPosition() ?: -1) + 1)

            dao.insertHolding(holding = mapper.mapEncryptedHoldingEntity(holding, encryptedPayload, position))
        }
    }

    override suspend fun reorderHoldings(coinIds: List<String>) {
        withContext(dispatchers.io) {
            dao.updatePositions(coinIds = coinIds)
        }
    }

    override suspend fun deleteHolding(coinId: String) {
        withContext(dispatchers.io) {
            dao.deleteHolding(coinId = coinId)
        }
    }

}
