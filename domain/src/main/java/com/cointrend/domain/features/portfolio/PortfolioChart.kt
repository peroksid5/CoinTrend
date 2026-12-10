package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.marketchart.MarketChartRepository
import com.cointrend.domain.features.marketchart.models.MarketChartDataPoint
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.domain.models.TimeRange
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/**
 * Value over time of the coins currently owned, using the past prices of each coin.
 * As the app doesn't know when the coins were bought, the current amounts are assumed
 * to be held during the whole period.
 */
class GetPortfolioChartUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository,
    private val marketChartRepository: MarketChartRepository,
    private val settingsConfiguration: GlobalSettingsConfiguration
) {

    suspend operator fun invoke(timeRange: TimeRange): Result<List<MarketChartDataPoint>> {
        val holdings = portfolioRepository.getDataFlow(Unit).first().holdings
            .filter { !it.isWatched }

        val series = mutableListOf<PortfolioChartSeries>()

        // One request per coin, sequentially to respect the API rate limits.
        // Charts are cached, so opening the chart again is much faster.
        for (holding in holdings) {
            val dataPoints = marketChartRepository.getMarketChartData(
                coinId = holding.coin.id,
                currency = settingsConfiguration.currency,
                timeRange = timeRange
            ).getOrElse { return Result.failure(it) }

            series.add(PortfolioChartSeries(amount = holding.amount, dataPoints = dataPoints))
        }

        return Result.success(combinePortfolioChart(series))
    }

}

data class PortfolioChartSeries(
    val amount: Double,
    val dataPoints: List<MarketChartDataPoint>
)

/**
 * Sums the value of each coin over time. The dates of the coin with the highest current value
 * are used for the result; the prices of the other coins are taken at the closest earlier date.
 * Before the first price of a coin (e.g. a coin newer than the period) its first price is used.
 */
fun combinePortfolioChart(series: List<PortfolioChartSeries>): List<MarketChartDataPoint> {
    val validSeries = series
        .filter { it.dataPoints.isNotEmpty() && it.amount > 0.0 }
        .map { it.copy(dataPoints = it.dataPoints.sortedBy { point -> point.date }) }

    if (validSeries.isEmpty()) return emptyList()

    val referenceDates = validSeries
        .maxBy { it.amount * it.dataPoints.last().price }
        .dataPoints
        .map { it.date }

    return referenceDates.map { date ->
        MarketChartDataPoint(
            date = date,
            price = validSeries.sumOf { it.amount * it.priceAt(date) }
        )
    }
}

/** Price at the last data point not after [date], or the first price if [date] is earlier. */
private fun PortfolioChartSeries.priceAt(date: java.time.LocalDateTime): Double {
    var low = 0
    var high = dataPoints.lastIndex
    var result = -1

    while (low <= high) {
        val middle = (low + high) / 2
        if (dataPoints[middle].date <= date) {
            result = middle
            low = middle + 1
        } else {
            high = middle - 1
        }
    }

    return dataPoints[if (result >= 0) result else 0].price
}
