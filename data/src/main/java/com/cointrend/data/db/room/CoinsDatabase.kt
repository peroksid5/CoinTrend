package com.cointrend.data.db.room

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteTable
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec
import com.cointrend.data.db.room.models.CoinMarketDataEntity
import com.cointrend.data.features.marketchart.local.MarketChartCacheDao
import com.cointrend.data.features.marketchart.local.MarketChartCacheEntity
import com.cointrend.data.features.marketdata.local.CoinsMarketDataDao
import com.cointrend.data.features.portfolio.local.HoldingsDao
import com.cointrend.data.features.portfolio.local.models.EncryptedHoldingEntity
import com.cointrend.data.features.settings.local.SettingsDao
import com.cointrend.data.features.settings.local.models.SettingsEntity
import com.cointrend.data.features.topcoins.local.TopCoinsDao
import com.cointrend.data.features.topcoins.local.models.TopCoinEntity
import com.cointrend.data.features.trendingcoins.local.TrendingCoinsDao
import com.cointrend.data.features.trendingcoins.local.models.TrendingCoinEntity

@Database(
    entities = [
        TopCoinEntity::class,
        CoinMarketDataEntity::class,
        TrendingCoinEntity::class,
        SettingsEntity::class,
        EncryptedHoldingEntity::class,
        MarketChartCacheEntity::class
    ],
    version = 6,
    exportSchema = true,
    autoMigrations = [
        AutoMigration (from = 1, to = 2),
        AutoMigration (from = 2, to = 3),
        AutoMigration (from = 3, to = 4), // Adds the holdings and market_chart_cache tables
        // Replaces the plain holdings table with encrypted_holdings. Existing holdings are dropped.
        AutoMigration (from = 4, to = 5, spec = CoinsDatabase.DropPlainHoldingsMigration::class),
        // Favourites are replaced by portfolio coins with amount zero: the favourites are dropped.
        // Adds the position column for the custom order of the portfolio.
        AutoMigration (from = 5, to = 6, spec = CoinsDatabase.DropFavouritesMigration::class)
    ]
)
abstract class CoinsDatabase : RoomDatabase() {

    abstract fun topCoinsDao(): TopCoinsDao
    abstract fun coinsMarketDataDao(): CoinsMarketDataDao
    abstract fun trendingCoinsDao(): TrendingCoinsDao
    abstract fun settingsDao(): SettingsDao
    abstract fun holdingsDao(): HoldingsDao
    abstract fun marketChartCacheDao(): MarketChartCacheDao

    @DeleteTable(tableName = "holdings")
    class DropPlainHoldingsMigration : AutoMigrationSpec

    @DeleteTable(tableName = "favourite_coins")
    class DropFavouritesMigration : AutoMigrationSpec

}