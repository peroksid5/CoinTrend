package com.cointrend.data.features.portfolio.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cointrend.data.features.portfolio.local.models.HoldingEntity
import com.cointrend.data.features.portfolio.local.models.HoldingWithMarketDataEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HoldingsDao {

    @Transaction
    @Query("SELECT * FROM holdings ORDER BY lastModified ASC")
    abstract fun getAllHoldings(): Flow<List<HoldingWithMarketDataEntity>>

    @Query("SELECT id FROM holdings")
    abstract suspend fun getAllHoldingsIds(): List<String>

    @Query("SELECT * FROM holdings WHERE id = :coinId")
    abstract suspend fun getHolding(coinId: String): HoldingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertHolding(holding: HoldingEntity)

    @Query("DELETE FROM holdings WHERE id = :coinId")
    abstract suspend fun deleteHolding(coinId: String)

}
