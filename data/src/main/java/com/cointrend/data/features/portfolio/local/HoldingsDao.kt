package com.cointrend.data.features.portfolio.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.cointrend.data.features.portfolio.local.models.EncryptedHoldingEntity
import com.cointrend.data.features.portfolio.local.models.EncryptedHoldingWithMarketDataEntity
import kotlinx.coroutines.flow.Flow

@Dao
abstract class HoldingsDao {

    @Transaction
    @Query("SELECT * FROM encrypted_holdings ORDER BY lastModified ASC")
    abstract fun getAllHoldingsFlow(): Flow<List<EncryptedHoldingWithMarketDataEntity>>

    @Transaction
    @Query("SELECT * FROM encrypted_holdings ORDER BY lastModified ASC")
    abstract suspend fun getAllHoldings(): List<EncryptedHoldingWithMarketDataEntity>

    @Query("SELECT id FROM encrypted_holdings")
    abstract suspend fun getAllHoldingsIds(): List<String>

    @Query("SELECT * FROM encrypted_holdings WHERE id = :coinId")
    abstract suspend fun getHolding(coinId: String): EncryptedHoldingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertHolding(holding: EncryptedHoldingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun insertHoldings(holdings: List<EncryptedHoldingEntity>)

    @Query("DELETE FROM encrypted_holdings WHERE id = :coinId")
    abstract suspend fun deleteHolding(coinId: String)

    @Query("DELETE FROM encrypted_holdings")
    abstract suspend fun deleteAllHoldings()

    /** Replaces all the holdings. Used to import a backup. */
    @Transaction
    open suspend fun replaceAllHoldings(holdings: List<EncryptedHoldingEntity>) {
        deleteAllHoldings()
        insertHoldings(holdings)
    }

}
