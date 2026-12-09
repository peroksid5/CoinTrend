package com.cointrend.data.features.portfolio.local.models

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.cointrend.data.db.room.models.CoinMarketDataEntity

@Entity(
    tableName = "holdings"
)
data class HoldingEntity(
    @PrimaryKey val id: String,

    val name: String,
    val symbol: String,
    val image: String,
    val rank: Int?,

    val amount: Double,
    val averageBuyPrice: Double?,
    val buyPriceCurrency: String?, // Name of the domain Currency enum value
    val lastModified: Long
)

data class HoldingWithMarketDataEntity(
    @Embedded val holding: HoldingEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "coinId"
    )
    val marketData: CoinMarketDataEntity?
)
