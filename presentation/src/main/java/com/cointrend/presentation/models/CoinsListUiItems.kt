package com.cointrend.presentation.models

import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList

data class TopCoinUiData(
    val topCoins: ImmutableList<BaseCoinWithMarketDataUiItem>,
    val lastUpdate: String
)

data class FavouriteCoinUiData(
    val coins: ImmutableList<BaseCoinWithMarketDataUiItem>,
    val lastUpdate: String
)

data class CoinsListState(
    val topCoinsList: ImmutableList<BaseCoinWithMarketDataUiItem>,
    val trendingCoinsList: ImmutableList<CoinUiItem>,
    val lastUpdateDate: String,
    val state: CoinsListUiState
)

data class FavouriteCoinsState(
    val favouriteCoinsList: ImmutableList<BaseCoinWithMarketDataUiItem>,
    val lastUpdateDate: String,
    val state: CoinsListUiState
)

sealed interface CoinsListUiState {
    data object Idle : CoinsListUiState
    data class Refreshing(val isAutomaticRefresh: Boolean) : CoinsListUiState
    data class Error(val message: String) : CoinsListUiState
}

data class HoldingUiItem(
    val coin: CoinUiItem,
    val amount: String, // e.g. "0.25 BTC"
    val value: String,
    val price: String,
    val profitAndLoss: String?, // null when the buy price is not available
    val profitAndLossPercentage: String?,
    val trendColor: Color,
    val isMarketDataMissing: Boolean
)

data class PortfolioSummaryUiData(
    val totalValue: String,
    val profitAndLoss: String?,
    val profitAndLossPercentage: String?,
    val trendColor: Color,
    val note: String? // Explains when some holdings are not counted in the P&L
)

data class PortfolioUiData(
    val summary: PortfolioSummaryUiData,
    val holdings: ImmutableList<HoldingUiItem>,
    val lastUpdate: String
)

data class PortfolioState(
    val summary: PortfolioSummaryUiData?,
    val holdings: ImmutableList<HoldingUiItem>,
    val lastUpdateDate: String,
    val state: CoinsListUiState
)
