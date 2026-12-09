package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.portfolio.models.summary
import com.cointrend.domain.models.CoinMarketData
import com.cointrend.domain.models.CoinWithMarketData
import com.cointrend.domain.models.Currency
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import strikt.assertions.isFalse
import strikt.assertions.isNull
import strikt.assertions.isTrue
import java.time.LocalDateTime

class PortfolioSummaryTest {

    @Test
    fun `summary computes total value and P&L of holdings with a buy price`() {
        val data = portfolio(
            holding(price = 100.0, amount = 2.0, buyPrice = 50.0, currency = Currency.USD),
            holding(price = 10.0, amount = 10.0, buyPrice = 20.0, currency = Currency.USD)
        )

        val summary = data.summary(Currency.USD)

        expectThat(summary.totalValue).isEqualTo(300.0)
        expectThat(summary.totalCost).isEqualTo(300.0)
        expectThat(summary.profitAndLoss).isEqualTo(0.0)
        expectThat(summary.profitAndLossPercentage).isEqualTo(0.0)
        expectThat(summary.hasHoldingsWithoutCostBasis).isFalse()
    }

    @Test
    fun `summary excludes from P&L holdings without buy price or with buy price in another currency`() {
        val data = portfolio(
            holding(price = 100.0, amount = 1.0, buyPrice = 80.0, currency = Currency.USD),
            holding(price = 50.0, amount = 1.0, buyPrice = null, currency = null),
            holding(price = 10.0, amount = 1.0, buyPrice = 5.0, currency = Currency.EUR)
        )

        val summary = data.summary(Currency.USD)

        expectThat(summary.totalValue).isEqualTo(160.0)
        expectThat(summary.totalCost).isEqualTo(80.0)
        expectThat(summary.profitAndLoss).isEqualTo(20.0)
        expectThat(summary.profitAndLossPercentage).isEqualTo(25.0)
        expectThat(summary.hasHoldingsWithoutCostBasis).isTrue()
    }

    @Test
    fun `summary has no P&L when no holding has a comparable buy price`() {
        val data = portfolio(
            holding(price = 100.0, amount = 1.5, buyPrice = null, currency = null)
        )

        val summary = data.summary(Currency.EUR)

        expectThat(summary.totalValue).isEqualTo(150.0)
        expectThat(summary.totalCost).isNull()
        expectThat(summary.profitAndLoss).isNull()
        expectThat(summary.profitAndLossPercentage).isNull()
    }

    @Test
    fun `holdings without market data count as zero value and are excluded from P&L`() {
        val data = portfolio(
            holding(price = null, amount = 3.0, buyPrice = 10.0, currency = Currency.USD),
            holding(price = 20.0, amount = 1.0, buyPrice = 10.0, currency = Currency.USD)
        )

        val summary = data.summary(Currency.USD)

        expectThat(summary.totalValue).isEqualTo(20.0)
        expectThat(summary.totalCost).isEqualTo(10.0)
        expectThat(summary.profitAndLoss).isEqualTo(10.0)
        expectThat(summary.profitAndLossPercentage).isEqualTo(100.0)
    }

    @Test
    fun `empty portfolio has zero value and no P&L`() {
        val summary = portfolio().summary(Currency.USD)

        expectThat(summary.totalValue).isEqualTo(0.0)
        expectThat(summary.totalCost).isNull()
        expectThat(summary.profitAndLoss).isNull()
        expectThat(summary.hasHoldingsWithoutCostBasis).isFalse()
    }


    private var idCounter = 0

    private fun portfolio(vararg holdings: HoldingWithMarketData) = PortfolioData(
        holdings = holdings.toList(),
        lastUpdate = LocalDateTime.now()
    )

    private fun holding(
        price: Double?,
        amount: Double,
        buyPrice: Double?,
        currency: Currency?
    ): HoldingWithMarketData {
        val id = "coin${idCounter++}"
        return HoldingWithMarketData(
            coin = CoinWithMarketData(
                id = id,
                name = id,
                symbol = id,
                image = "",
                marketData = price?.let { marketData(it) },
                rank = null
            ),
            amount = amount,
            averageBuyPrice = buyPrice,
            buyPriceCurrency = currency
        )
    }

    private fun marketData(price: Double) = CoinMarketData(
        price = price,
        marketCapRank = null,
        marketCap = null,
        marketCapChangePercentage24h = null,
        totalVolume = null,
        high24h = null,
        low24h = null,
        circulatingSupply = null,
        totalSupply = null,
        maxSupply = null,
        ath = null,
        athChangePercentage = null,
        athDate = null,
        atl = null,
        atlChangePercentage = null,
        atlDate = null,
        priceChangePercentage = null,
        sparklineData = null,
        remoteLastUpdate = null,
        lastUpdate = LocalDateTime.now()
    )

}
