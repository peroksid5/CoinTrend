package com.cointrend.data.features.portfolio.local.models

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.cointrend.data.db.room.models.CoinMarketDataEntity

/**
 * A holding with its amount and buy price encrypted in [payload] (see KeystoreHoldingsVault).
 * The coin identity is stored in clear to join with the market data and refresh prices.
 */
@Entity(
    tableName = "encrypted_holdings"
)
data class EncryptedHoldingEntity(
    @PrimaryKey val id: String,

    val name: String,
    val symbol: String,
    val image: String,
    val rank: Int?,

    val payload: String, // Base64 of the AES-GCM encrypted HoldingPayload
    @ColumnInfo(defaultValue = "0")
    val position: Int, // Position in the custom order of the portfolio
    val lastModified: Long
)

data class EncryptedHoldingWithMarketDataEntity(
    @Embedded val holding: EncryptedHoldingEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "coinId"
    )
    val marketData: CoinMarketDataEntity?
)
