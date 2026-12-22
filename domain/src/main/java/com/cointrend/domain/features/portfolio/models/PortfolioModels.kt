package com.cointrend.domain.features.portfolio.models

import com.cointrend.domain.features.commons.automaticmissingmarketdatarefresh.models.BaseCoinsWithMarketDataWithLastUpdate
import com.cointrend.domain.models.Coin
import com.cointrend.domain.models.CoinWithMarketData
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.TimeRange
import java.time.LocalDateTime

/**
 * A coin in the portfolio. An [amount] of zero means the coin is only watched
 * (it replaces the former favourite coins).
 * [averageBuyPrice] is optional and is expressed in [buyPriceCurrency], i.e. the currency
 * that was selected in the settings when the holding was saved.
 */
data class Holding(
    val coin: Coin,
    val amount: Double,
    val averageBuyPrice: Double?,
    val buyPriceCurrency: Currency?,
    /** Optional note, e.g. where the coin is kept. Stored encrypted with the amount. */
    val note: String? = null
)

data class HoldingWithMarketData(
    val coin: CoinWithMarketData,
    val amount: Double,
    val averageBuyPrice: Double?,
    val buyPriceCurrency: Currency?,
    /** Position in the custom order chosen by the user. */
    val position: Int = 0,
    /** Optional note, e.g. where the coin is kept. */
    val note: String? = null
) {

    /** True if the coin is only watched, without an amount. */
    val isWatched: Boolean
        get() = amount <= 0.0

    /** Current value of the holding, null if the price is not available yet. */
    val currentValue: Double?
        get() = coin.marketData?.price?.let { it * amount }

    /**
     * Total cost of the holding in [currency]. It is null if the buy price is missing
     * or if it was saved in a different currency, as it couldn't be compared with the current value.
     */
    /**
     * Change of the holding value over the price change period selected in the settings,
     * computed from the coin price change percentage. Null if not available.
     */
    val periodChange: Double?
        get() {
            val value = currentValue ?: return null
            val startValue = periodStartValue ?: return null
            return value - startValue
        }

    /** Value of the holding at the beginning of the price change period. */
    val periodStartValue: Double?
        get() {
            val value = currentValue ?: return null
            val percentage = coin.marketData?.priceChangePercentage ?: return null
            val factor = 1 + percentage / 100
            if (factor <= 0.0) return null
            return value / factor
        }

    fun costBasis(currency: Currency): Double? {
        return if (averageBuyPrice != null && buyPriceCurrency == currency) {
            averageBuyPrice * amount
        } else null
    }

    fun profitAndLoss(currency: Currency): Double? {
        val value = currentValue ?: return null
        val cost = costBasis(currency) ?: return null
        return value - cost
    }

    fun profitAndLossPercentage(currency: Currency): Double? {
        val cost = costBasis(currency) ?: return null
        if (cost == 0.0) return null
        val pnl = profitAndLoss(currency) ?: return null
        return pnl / cost * 100
    }

}

data class PortfolioData(
    val holdings: List<HoldingWithMarketData>,
    override val lastUpdate: LocalDateTime
) : BaseCoinsWithMarketDataWithLastUpdate(
    coinsWithMarketDataList = holdings.map { it.coin },
    lastUpdate = lastUpdate
)

data class PortfolioSummary(
    val totalValue: Double,
    /** Cost of the holdings that have a buy price in the current currency. */
    val totalCost: Double?,
    /** P&L computed only on the holdings that have a comparable cost basis. */
    val profitAndLoss: Double?,
    val profitAndLossPercentage: Double?,
    val hasHoldingsWithoutCostBasis: Boolean,
    /** Change of the total value over the price change period selected in the settings. */
    val periodChange: Double?,
    val periodChangePercentage: Double?
)

fun PortfolioData.summary(currency: Currency): PortfolioSummary {
    // Watched coins (amount zero) don't contribute to the summary
    val ownedHoldings = holdings.filter { !it.isWatched }

    val totalValue = ownedHoldings.sumOf { it.currentValue ?: 0.0 }

    val comparableHoldings = ownedHoldings.filter {
        it.currentValue != null && it.costBasis(currency) != null
    }

    val totalCost = if (comparableHoldings.isNotEmpty()) {
        comparableHoldings.sumOf { it.costBasis(currency) ?: 0.0 }
    } else null

    val comparableValue = comparableHoldings.sumOf { it.currentValue ?: 0.0 }

    val profitAndLoss = totalCost?.let { comparableValue - it }

    val profitAndLossPercentage = if (totalCost != null && totalCost != 0.0 && profitAndLoss != null) {
        profitAndLoss / totalCost * 100
    } else null

    val holdingsWithPeriodChange = ownedHoldings.filter { it.periodStartValue != null }
    val periodStartValue = holdingsWithPeriodChange.sumOf { it.periodStartValue ?: 0.0 }
    val periodChange = if (holdingsWithPeriodChange.isNotEmpty()) {
        holdingsWithPeriodChange.sumOf { it.periodChange ?: 0.0 }
    } else null
    val periodChangePercentage = if (periodChange != null && periodStartValue != 0.0) {
        periodChange / periodStartValue * 100
    } else null

    return PortfolioSummary(
        totalValue = totalValue,
        periodChange = periodChange,
        periodChangePercentage = periodChangePercentage,
        totalCost = totalCost,
        profitAndLoss = profitAndLoss,
        profitAndLossPercentage = profitAndLossPercentage,
        hasHoldingsWithoutCostBasis = ownedHoldings.size != comparableHoldings.size
    )
}

data class PortfolioRefreshParams(
    val currency: Currency,
    val timeRange: TimeRange,
    /** Only coins with market data older than this are refreshed. Null refreshes all the coins. */
    val maxDataAgeMinutes: Long? = null
)


/**
 * Sorts the holdings. With [PortfolioSort.Value] the owned coins come first by value,
 * followed by the watched coins by name.
 */
fun List<HoldingWithMarketData>.sortedForPortfolio(sort: PortfolioSort): List<HoldingWithMarketData> {
    return when (sort) {
        PortfolioSort.Value -> sortedWith(
            compareBy<HoldingWithMarketData> { it.isWatched }
                .thenByDescending { it.currentValue ?: -1.0 }
                .thenBy { it.coin.name.lowercase() }
        )
        PortfolioSort.PriceChange -> sortedWith(
            compareBy<HoldingWithMarketData> { it.coin.marketData?.priceChangePercentage == null }
                .thenByDescending { it.coin.marketData?.priceChangePercentage ?: 0.0 }
        )
        PortfolioSort.Name -> sortedBy { it.coin.name.lowercase() }
        PortfolioSort.Custom -> sortedBy { it.position }
    }
}
