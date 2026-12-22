package com.cointrend.data.features.topcoins.local

import androidx.room.*
import com.cointrend.data.db.room.models.CoinMarketDataEntity
import com.cointrend.data.features.topcoins.local.models.TopCoinEntity
import com.cointrend.data.features.topcoins.local.models.TopCoinWithMarketDataEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TopCoinsDao {

    @Transaction
    @Query("SELECT * FROM top_coins")
    abstract fun getAllCoins(): Flow<List<TopCoinWithMarketDataEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertCoins(coinsMarketData: List<CoinMarketDataEntity>, coins: List<TopCoinEntity>)

    @Query("DELETE FROM top_coins")
    abstract suspend fun deleteAllCoins()

    /**
     * Replaces the list with the new top coins, so that coins no longer in the top list don't
     * stay in it with old prices (which also kept the "Last update" time of Market old).
     * The market data of the removed coins is kept, as other screens may use it.
     */
    @Transaction
    open suspend fun replaceCoins(coinsMarketData: List<CoinMarketDataEntity>, coins: List<TopCoinEntity>) {
        deleteAllCoins()
        insertCoins(coinsMarketData = coinsMarketData, coins = coins)
    }

}