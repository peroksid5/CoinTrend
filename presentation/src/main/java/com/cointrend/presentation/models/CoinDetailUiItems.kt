package com.cointrend.presentation.models

import android.os.Parcelable
import androidx.compose.ui.graphics.Color
import kotlinx.collections.immutable.ImmutableList
import kotlinx.parcelize.Parcelize

@Parcelize
data class CoinUiItem(
    val id: String,
    val name: String,
    val symbol: String,
    val imageUrl: String,
    val marketCapRank: String
) : Parcelable

data class MarketChartUiData(
    val chartData: ImmutableList<DataPoint>,
    val startPrice: String,
    val startPriceDate: String,
    val lowestPrice: String,
    val lowestPriceDate: String,
    val highestPrice: String,
    val highestPriceDate: String,
    val priceChangePercentage: String,
    val trendColor: Color
)

data class CoinMarketUiData(
    val price: String,
    val marketDataList: ImmutableList<Pair<String, String>>
)

data class CoinDetailState(
    val coinMarketDataState: CoinMarketDataState,
    val coinMarketChartState: CoinMarketChartState,
    val isMarketChartVisible: Boolean,
    val marketChartTimeRangeOptions: ImmutableList<MarketChartTimeRangeUi>,
    val marketChartTimeRangeSelected: MarketChartTimeRangeUi,
    /** True if the coin is in the portfolio, owned or only watched. */
    val isInPortfolio: Boolean,
    val holding: HoldingDetailUiData?, // null if the coin is not in the portfolio
    val currencyLabel: String,
    /** Amount, value and P&L of the coin, shown on the page when it is owned. */
    val holdingSummary: HoldingUiItem? = null
)

data class HoldingDetailUiData(
    val amount: String, // Empty for watched coins
    val isOwned: Boolean, // False for watched coins (amount zero)
    val averageBuyPrice: String,
    val buyPriceInOtherCurrency: Boolean,
    /** Optional note, empty if none. */
    val note: String = ""
)

sealed interface CoinMarketChartState {
    data object Loading : CoinMarketChartState
    data class Error(val message: String) : CoinMarketChartState
    data class Success(val data: MarketChartUiData) : CoinMarketChartState
}

sealed interface CoinMarketDataState {
    data object Loading : CoinMarketDataState
    data class Error(val message: String) : CoinMarketDataState
    data class Success(val data: CoinMarketUiData) : CoinMarketDataState
}

/** A coin's share of the portfolio value, for the allocation chart. */
data class AllocationUiItem(
    val name: String,
    val symbol: String,
    /** e.g. "42.5%" */
    val percentage: String,
    /** e.g. "$1,234.56", or hidden */
    val value: String,
    /** From 0 to 1, for the chart. */
    val fraction: Float
)
