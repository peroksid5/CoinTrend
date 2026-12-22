package com.cointrend.presentation.models

import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList

data class TopCoinUiData(
    val topCoins: ImmutableList<BaseCoinWithMarketDataUiItem>,
    val lastUpdate: String
)

data class CoinsListState(
    val topCoinsList: ImmutableList<BaseCoinWithMarketDataUiItem>,
    val trendingCoinsList: ImmutableList<CoinUiItem>,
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
    val trendColor: Color, // Color of the P&L
    val periodChangePercentage: String, // Price change over the period selected in the settings
    val periodTrendColor: Color,
    val isMarketDataMissing: Boolean,
    /** Coin in the portfolio without an amount (formerly a favourite coin). */
    val isWatched: Boolean,
    /** Optional note of the holding, null if none. */
    val note: String? = null
)

data class PortfolioSummaryUiData(
    val totalValue: String,
    val profitAndLoss: String?,
    val profitAndLossPercentage: String?,
    val trendColor: Color, // Color of the P&L
    val periodChange: String?,
    val periodChangePercentage: String?,
    val periodTrendColor: Color,
    val periodLabel: String, // e.g. "24h"
    val note: String? // Explains when some holdings are not counted in the P&L
)

data class PortfolioUiData(
    val summary: PortfolioSummaryUiData,
    val holdings: ImmutableList<HoldingUiItem>,
    val hasOwnedHoldings: Boolean,
    val lastUpdate: String
)

data class PortfolioState(
    val summary: PortfolioSummaryUiData?,
    val holdings: ImmutableList<HoldingUiItem>,
    val lastUpdateDate: String,
    val state: CoinsListUiState,
    /** The encryption key of the holdings can't be recovered: only a reset or an import is possible. */
    val isKeyLost: Boolean,
    val sort: PortfolioSortUi,
    val hasOwnedHoldings: Boolean,
    /** Privacy mode: amounts and values hidden. */
    val isValuesHidden: Boolean = false
)
