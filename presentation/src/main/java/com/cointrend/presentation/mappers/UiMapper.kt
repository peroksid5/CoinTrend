package com.cointrend.presentation.mappers

import com.cointrend.presentation.models.AllocationUiItem
import com.cointrend.domain.features.portfolio.AllocationSlice
import android.os.Build
import androidx.compose.ui.graphics.Color
import com.cointrend.domain.exceptions.InvalidApiKeyException
import com.cointrend.domain.exceptions.TemporarilyUnavailableNetworkServiceException
import com.cointrend.domain.features.marketchart.models.MarketChartDataPoint
import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.portfolio.models.sortedForPortfolio
import com.cointrend.domain.features.portfolio.models.summary
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.domain.features.topcoins.models.TopCoinsData
import com.cointrend.domain.features.trendingcoins.models.TrendingCoinsData
import com.cointrend.domain.models.Coin
import com.cointrend.domain.models.CoinMarketData
import com.cointrend.domain.models.CoinWithMarketData
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.TimeRange
import com.cointrend.presentation.BuildConfig
import com.cointrend.presentation.models.BaseCoinWithMarketDataUiItem
import com.cointrend.presentation.models.CoinMarketUiData
import com.cointrend.presentation.models.CoinUiItem
import com.cointrend.presentation.models.CoinWithMarketDataUiItem
import com.cointrend.presentation.models.CoinWithShimmeringMarketDataUiItem
import com.cointrend.presentation.models.DataPoint
import com.cointrend.presentation.models.HoldingUiItem
import com.cointrend.presentation.models.PortfolioSummaryUiData
import com.cointrend.presentation.models.PortfolioUiData
import com.cointrend.presentation.models.MarketChartUiData
import com.cointrend.presentation.models.TopCoinUiData
import com.cointrend.presentation.theme.NegativeTrend
import com.cointrend.presentation.theme.PositiveTrend
import com.github.davidepanidev.kotlinextensions.isToday
import com.github.davidepanidev.kotlinextensions.roundToNDecimals
import com.github.davidepanidev.kotlinextensions.toFormattedString
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.jetbrains.annotations.VisibleForTesting
import timber.log.Timber
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import com.cointrend.presentation.formatting.AppFormatting
import javax.inject.Inject

// Numbers and dates are formatted by AppFormatting, which follows the system locale (including the
// separate region setting of Android 16+) or the number format chosen in the settings
class UiMapper @Inject constructor(
    private val settingsConfiguration: GlobalSettingsConfiguration
) {

    fun mapCoin(coinUiItem: CoinUiItem): Coin {
        return with(coinUiItem) {
            Coin(
                id = id,
                name = name,
                symbol = symbol,
                image = imageUrl,
                rank = marketCapRank.toIntOrNull()
            )
        }
    }

    fun mapCoinUiItemsList(coins: List<Coin>): ImmutableList<CoinUiItem> {
        return coins.map {
            with(it) {
                CoinUiItem(
                    id = id,
                    name = name,
                    symbol = symbol,
                    imageUrl = image,
                    marketCapRank = rank?.toString().orNA(),
                )
            }
        }.toImmutableList()
    }

    fun mapCoinUiItemsList(trendingCoinsData: TrendingCoinsData): ImmutableList<CoinUiItem> {
        return mapCoinUiItemsList(
            coins = trendingCoinsData.trendingCoins
        )
    }

    fun mapTopCoinUiData(topCoinData: TopCoinsData): TopCoinUiData {
        return TopCoinUiData(
            topCoins = mapCoinWithMarketDataUiItemsList(topCoinData.topCoins),
            lastUpdate = with(topCoinData.lastUpdate) {
                if (isToday()) {
                    toFormattedString(AppFormatting.timeFormatter())
                } else {
                    toFormattedString(AppFormatting.dateTimeFormatter())
                }
            }
        )
    }

    /**
     * @param hideValues privacy mode: amounts, values and profit/loss are replaced by
     * [HIDDEN_VALUE]; percentages and prices stay visible.
     */
    fun mapPortfolioUiData(
        portfolioData: PortfolioData,
        sort: PortfolioSort,
        hideValues: Boolean = false
    ): PortfolioUiData {
        val currency = settingsConfiguration.getCurrency()
        val summary = portfolioData.summary(currency)

        val hasOwnedHoldings = portfolioData.holdings.any { !it.isWatched }

        val note = when {
            !hasOwnedHoldings -> null
            summary.totalCost == null -> "Add a buy price to your holdings to see profit and loss."
            summary.hasHoldingsWithoutCostBasis -> "P&L excludes holdings without a buy price in ${currency.name}."
            else -> null
        }

        return PortfolioUiData(
            summary = PortfolioSummaryUiData(
                totalValue = summary.totalValue.toFormattedCurrency(isMoney = true).hiddenIf(hideValues),
                profitAndLoss = summary.profitAndLoss?.toSignedFormattedCurrency()?.hiddenIf(hideValues),
                profitAndLossPercentage = summary.profitAndLossPercentage?.toFormattedPercentage(),
                trendColor = summary.profitAndLoss?.correspondingTrendColor().orNeutral(),
                periodChange = summary.periodChange?.toSignedFormattedCurrency()?.hiddenIf(hideValues),
                periodChangePercentage = summary.periodChangePercentage?.toFormattedPercentage(),
                periodTrendColor = summary.periodChangePercentage?.correspondingTrendColor().orNeutral(),
                periodLabel = mapPeriodLabel(settingsConfiguration.getDefaultTimeRange()),
                note = note
            ),
            holdings = portfolioData.holdings
                .sortedForPortfolio(sort)
                .map { mapHoldingUiItem(it, hideValues) }
                .toImmutableList(),
            hasOwnedHoldings = hasOwnedHoldings,
            lastUpdate = with(portfolioData.lastUpdate) {
                if (isToday()) {
                    toFormattedString(AppFormatting.timeFormatter())
                } else {
                    toFormattedString(AppFormatting.dateTimeFormatter())
                }
            }
        )
    }

    private fun mapHoldingUiItem(holding: HoldingWithMarketData, hideValues: Boolean): HoldingUiItem {
        val currency = settingsConfiguration.getCurrency()
        val pnl = holding.profitAndLoss(currency)

        return HoldingUiItem(
            coin = with(holding.coin) {
                CoinUiItem(
                    id = id,
                    name = name,
                    symbol = symbol,
                    imageUrl = image,
                    marketCapRank = rank?.toString().orNA()
                )
            },
            amount = "${AppFormatting.formatAmount(holding.amount).hiddenIf(hideValues)} ${holding.coin.symbol.uppercase()}",
            value = holding.currentValue?.toFormattedCurrency(isMoney = true)?.hiddenIf(hideValues).orNA(),
            price = holding.coin.marketData?.price?.toFormattedCurrency().orNA(),
            profitAndLoss = pnl?.toSignedFormattedCurrency()?.hiddenIf(hideValues),
            profitAndLossPercentage = holding.profitAndLossPercentage(currency)?.toFormattedPercentage(),
            trendColor = pnl?.correspondingTrendColor().orNeutral(),
            periodChangePercentage = holding.coin.marketData?.priceChangePercentage
                ?.toFormattedPercentage().orNA(),
            periodTrendColor = holding.coin.marketData?.priceChangePercentage
                ?.correspondingTrendColor().orNeutral(),
            isMarketDataMissing = holding.coin.marketData == null,
            isWatched = holding.isWatched,
            note = holding.note
        )
    }

    private fun mapPeriodLabel(timeRange: TimeRange): String {
        return when (timeRange) {
            TimeRange.Day -> "24h"
            TimeRange.Week -> "7d"
            TimeRange.Month -> "30d"
            TimeRange.SixMonths -> "6m"
            TimeRange.Year -> "1y"
            TimeRange.Max -> "all time"
        }
    }

    /** Formats a coin amount or a price for a text field, e.g. "0.25" or "0,25" */
    fun formatAmount(amount: Double): String = AppFormatting.formatForInput(amount)

    private fun Number.toFormattedPercentage(): String = AppFormatting.formatPercentage(this)

    private fun String.hiddenIf(hidden: Boolean): String = if (hidden) HIDDEN_VALUE else this

    /** Signed money amount, e.g. +$12.34, for profit and loss and value changes. */
    private fun Double.toSignedFormattedCurrency(): String {
        val formatted = toFormattedCurrency(isMoney = true)
        return if (this > 0) "+$formatted" else formatted
    }

    /**
     * Returns the actual implementation of [BaseCoinWithMarketDataUiItem] depending if
     * the the marketData field of the input [coin] is null or not.
     * @return [CoinWithMarketDataUiItem] if marketData of the input [coin] is not null. [CoinWithShimmeringMarketDataUiItem] otherwise.
     */
    private fun mapCoinWithMarketDataUiItem(coin: CoinWithMarketData): BaseCoinWithMarketDataUiItem {
        return coin.marketData?.let { marketData ->
            CoinWithMarketDataUiItem(
                id = coin.id,
                name = coin.name,
                symbol = coin.symbol.uppercase(),
                imageUrl = coin.image,
                price = marketData.price?.toFormattedCurrency().orNA(),
                marketCapRank = coin.rank?.toString().orNA(),
                priceChangePercentage = marketData.priceChangePercentage?.toFormattedPercentage().orNA(),
                trendColor = marketData.priceChangePercentage?.correspondingTrendColor().orNeutral(),
                sparklineData = coin.marketData?.sparklineData?.mapIndexed { _, d ->
                    DataPoint(y = d, xLabel = null, yLabel = null)
                }?.toImmutableList() ?: persistentListOf(),
                lastUpdate = marketData.lastUpdate.toFormattedString(formatter = AppFormatting.dateTimeFormatter())
            )
        } ?: CoinWithShimmeringMarketDataUiItem(
            id = coin.id,
            name = coin.name,
            symbol = coin.symbol.uppercase(),
            imageUrl = coin.image,
            price = "1,000.00$",
            marketCapRank = NA,
            priceChangePercentage = "+0.00%",
            trendColor = Color.Gray,
            sparklineData = persistentListOf(),
            lastUpdate = NOT_AVAILABLE
        )
    }

    fun mapCoinMarketUiData(coinMarketData: CoinMarketData): CoinMarketUiData {
        return with(coinMarketData) {
            CoinMarketUiData(
                price = price?.toFormattedCurrency().orNA(),
                marketDataList = persistentListOf(
                    Pair("Market Cap", marketCap?.toFormattedCurrency().orNotAvailable()),
                    Pair("Trading Volume 24h", totalVolume?.toFormattedCurrency().orNotAvailable()),
                    Pair("Highest Price 24h", high24h?.toFormattedCurrency().orNotAvailable()),
                    Pair("Lowest Price 24h", low24h?.toFormattedCurrency().orNotAvailable()),
                    Pair("Available Supply", circulatingSupply?.toFormattedCurrency(withoutSymbol = true).orNotAvailable()),
                    Pair("Total Supply", totalSupply?.toFormattedCurrency(withoutSymbol = true).orNotAvailable()),
                    Pair("Max Supply", totalSupply?.toFormattedCurrency(withoutSymbol = true).orNotAvailable()),
                    Pair("All-Time High Price", ath?.toFormattedCurrency().orNotAvailable()),
                    Pair("All-Time High Date", athDate?.toFormattedString(AppFormatting.dateFormatter()).orNotAvailable()),
                    Pair("All-Time Low Price", atl?.toFormattedCurrency().orNotAvailable()),
                    Pair("All-Time Low Date", atlDate?.toFormattedString(AppFormatting.dateFormatter()).orNotAvailable()),
                    Pair("Last updated", remoteLastUpdate?.toFormattedString(AppFormatting.dateTimeFormatter()).orNotAvailable())
                )
            )
        }
    }

    @VisibleForTesting
    internal fun mapCoinWithMarketDataUiItemsList(coinsList: List<CoinWithMarketData>): ImmutableList<BaseCoinWithMarketDataUiItem> {
        return coinsList.map { mapCoinWithMarketDataUiItem(it) }.toImmutableList()
    }

    /** @param isMoney true for the portfolio value chart, whose values are money amounts, not prices */
    /** Allocation chart; with [hideValues] only the percentages are shown. */
    fun mapAllocationUiItems(slices: List<AllocationSlice>, hideValues: Boolean): ImmutableList<AllocationUiItem> {
        return slices.map { slice ->
            AllocationUiItem(
                name = slice.name,
                symbol = slice.symbol,
                percentage = AppFormatting.formatPercentageUnsigned(slice.percentage),
                value = slice.value.toFormattedCurrency(isMoney = true).hiddenIf(hideValues),
                fraction = (slice.percentage / 100).toFloat()
            )
        }.toImmutableList()
    }

    /** @param hideValues privacy mode for the portfolio chart: values hidden, the shape stays. */
    fun mapMarketChartUiData(
        marketChartDataPoints: List<MarketChartDataPoint>,
        isMoney: Boolean = false,
        hideValues: Boolean = false
    ): MarketChartUiData {
        val startPrice = marketChartDataPoints.first().price
        val lastPrice = marketChartDataPoints.last().price

        val priceChangePercentage: Double = ((lastPrice - startPrice) / startPrice) * 100

        val startPriceDate = marketChartDataPoints.first().date

        val (lowestPrice, lowestPriceDate) = marketChartDataPoints.minBy { it.price }.let {
            Pair(it.price, it.date)
        }

        val (highestPrice, highestPriceDate) = marketChartDataPoints.maxBy { it.price }.let {
            Pair(it.price, it.date)
        }

        return MarketChartUiData(
            chartData = marketChartDataPoints.mapIndexed { _, marketChartDataPoint ->
                DataPoint(
                    y = marketChartDataPoint.price,
                    xLabel = null,
                    yLabel = marketChartDataPoint.price.toFormattedCurrency(isMoney = isMoney).hiddenIf(hideValues)
                )
            }.toImmutableList(),
            startPrice = startPrice.toFormattedCurrency(isMoney = isMoney).hiddenIf(hideValues),
            startPriceDate = startPriceDate.toFormattedString(AppFormatting.dateFormatter()),
            lowestPrice = lowestPrice.toFormattedCurrency(isMoney = isMoney).hiddenIf(hideValues),
            lowestPriceDate = lowestPriceDate.toFormattedString(AppFormatting.dateFormatter()),
            highestPrice = highestPrice.toFormattedCurrency(isMoney = isMoney).hiddenIf(hideValues),
            highestPriceDate = highestPriceDate.toFormattedString(AppFormatting.dateFormatter()),
            priceChangePercentage = priceChangePercentage.toFormattedPercentage(),
            trendColor = priceChangePercentage.correspondingTrendColor()
        )
    }

    fun mapErrorToUiMessage(error: Throwable): String {
        Timber.e("ERROR: $error \n ${error.printStackTrace()}")

        return when(error) {
            is SocketTimeoutException -> "The service is temporarily unavailable. Please try again later."

            is TemporarilyUnavailableNetworkServiceException -> "The ${error.serviceName} service is now at capacity. Please try again in a minute."

            is InvalidApiKeyException -> "${error.serviceName} rejected your API key [HTTP ${error.httpCode}]. " +
                    "Check it in Settings → Market data, or remove it to use ${error.serviceName} without a key."

            is UnknownHostException,
            is SocketException,
            is IOException -> {
                "You appear to be offline. Please, check your internet connection and retry."
            }

            is retrofit2.HttpException -> {
                when(error.code()) {
                    429, 503 -> "The CoinGecko service is temporarily unavailable [HTTP ${error.code()}]. Please try again later."
                    in 500..599 -> "The CoinGecko server is not responding [HTTP ${error.code()}]. Please try again later."
                    else -> if (BuildConfig.DEBUG) {
                        error.toString()
                    } else {
                        "There has been an error while retrieving data [HTTP ${error.code()}]. Please try again later."
                    }
                }
            }

            else -> if (BuildConfig.DEBUG) {
                error.toString()
            } else {
                "There has been an error while retrieving data. Please try again later."
            }
        }
    }

    private fun Double.correspondingTrendColor(): Color {
        return if (this >= 0) PositiveTrend else NegativeTrend
    }

    /**
     * @param isMoney true for money amounts (values, totals, profit and loss), shown with the
     * currency's usual decimals. Prices keep more decimals so that cheap coins stay readable.
     */
    private fun Number.toFormattedCurrency(
        withoutSymbol: Boolean = false,
        isMoney: Boolean = false
    ): String {
        val currency = settingsConfiguration.getCurrency()
        val isBtc = currency == Currency.BTC

        // Decimals: up to 8 in BTC (1 satoshi); for money the currency's usual ones (none for
        // JPY); for prices up to 6, so that cheap coins stay readable
        val (minimumDecimals, maximumDecimals) = when {
            isBtc -> 2 to 8
            isMoney && currency == Currency.JPY -> 0 to 0
            isMoney -> 2 to 2
            else -> 2 to 6
        }

        val number = if (this is Double && !isBtc && !isMoney) {
            this.roundTo2DecimalsIfTooLong()
        } else this

        val symbol = when(currency) {
            Currency.USD -> "$"
            Currency.EUR -> "€"
            Currency.BTC -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) "₿" else "B"
            Currency.JPY -> "¥"
            Currency.CNY -> "CN¥"
            Currency.CHF -> "CHF"
            Currency.GBP -> "£"
        }

        return AppFormatting.formatCurrency(
            amount = number,
            symbol = if (withoutSymbol) null else symbol,
            minimumFractionDigits = minimumDecimals,
            maximumFractionDigits = maximumDecimals
        )
    }

    private fun Double.roundTo2DecimalsIfTooLong(): Double {
        return if (this >= 1.1) {
            this.roundToNDecimals(decimals = 2)
        } else {
            this
        }
    }

    private fun String?.orNotAvailable(): String {
        return this ?: NOT_AVAILABLE
    }

    private fun String?.orNA(): String {
        return this ?: NA
    }

    private fun Color?.orNeutral(): Color {
        return this ?: Color.Gray
    }


    companion object {
        const val NOT_AVAILABLE = "Not available"
        const val NA = "N.A."

        /** Shown instead of amounts and values when they are hidden. */
        const val HIDDEN_VALUE = "••••"
    }

}