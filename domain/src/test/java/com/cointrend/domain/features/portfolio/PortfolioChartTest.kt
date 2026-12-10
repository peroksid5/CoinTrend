package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.marketchart.models.MarketChartDataPoint
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.isEmpty
import java.time.LocalDateTime

class PortfolioChartTest {

    private val start = LocalDateTime.of(2026, 12, 1, 0, 0)

    private fun point(hours: Long, price: Double) = MarketChartDataPoint(start.plusHours(hours), price)

    @Test
    fun `combinePortfolioChart sums the coins on the dates of the most valuable coin`() {
        val bitcoin = PortfolioChartSeries(
            amount = 2.0,
            dataPoints = listOf(point(0, 100.0), point(2, 110.0), point(4, 120.0))
        )
        val ether = PortfolioChartSeries(
            amount = 10.0,
            // Different dates: the closest earlier price is used
            dataPoints = listOf(point(1, 5.0), point(3, 6.0))
        )

        val result = combinePortfolioChart(listOf(bitcoin, ether))

        expectThat(result).containsExactly(
            // Before the first ether price, its first price is used
            point(0, 2 * 100.0 + 10 * 5.0),
            point(2, 2 * 110.0 + 10 * 5.0),
            point(4, 2 * 120.0 + 10 * 6.0)
        )
    }

    @Test
    fun `combinePortfolioChart ignores coins without data or amount`() {
        val result = combinePortfolioChart(
            listOf(
                PortfolioChartSeries(amount = 1.0, dataPoints = listOf(point(0, 10.0), point(1, 20.0))),
                PortfolioChartSeries(amount = 5.0, dataPoints = emptyList()),
                PortfolioChartSeries(amount = 0.0, dataPoints = listOf(point(0, 1000.0)))
            )
        )

        expectThat(result).containsExactly(point(0, 10.0), point(1, 20.0))
    }

    @Test
    fun `combinePortfolioChart of no coins is empty`() {
        expectThat(combinePortfolioChart(emptyList())).isEmpty()
    }

}
