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
    val currencyLabel: String
)

data class HoldingDetailUiData(
    val amount: String, // Empty for watched coins
    val isOwned: Boolean, // False for watched coins (amount zero)
    val averageBuyPrice: String,
    val buyPriceInOtherCurrency: Boolean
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
