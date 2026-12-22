package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import com.cointrend.domain.models.CoinMarketData
import com.cointrend.domain.models.CoinWithMarketData
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.hasSize
import strikt.assertions.isEmpty
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import java.time.LocalDateTime

class PortfolioAllocationTest {

    private fun holding(id: String, amount: Double, price: Double?): HoldingWithMarketData {
        val marketData = price?.let { value ->
            CoinMarketData(
                price = value,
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
        return HoldingWithMarketData(
            coin = CoinWithMarketData(
                id = id,
                name = id.replaceFirstChar { it.uppercase() },
                symbol = id.take(3),
                image = "",
                marketData = marketData,
                rank = null
            ),
            amount = amount,
            averageBuyPrice = null,
            buyPriceCurrency = null
        )
    }

    @Test
    fun `slices are sorted by value and add up to 100`() {
        val slices = computeAllocation(
            listOf(
                holding("ethereum", amount = 1.0, price = 1000.0),
                holding("bitcoin", amount = 1.0, price = 3000.0),
                holding("cardano", amount = 0.0, price = 1.0), // watched
                holding("solana", amount = 1.0, price = null) // no price
            )
        )

        expectThat(slices).hasSize(2)
        expectThat(slices[0].coinId).isEqualTo("bitcoin")
        expectThat(slices[0].percentage).isEqualTo(75.0)
        expectThat(slices[1].percentage).isEqualTo(25.0)
    }

    @Test
    fun `smallest holdings are grouped`() {
        val holdings = (1..10).map { holding("coin$it", amount = 1.0, price = it.toDouble()) }

        val slices = computeAllocation(holdings, maxSlices = 4)

        expectThat(slices).hasSize(4)
        expectThat(slices.last().coinId).isNull()
        expectThat(slices.last().value).isEqualTo(1.0 + 2 + 3 + 4 + 5 + 6 + 7)
    }

    @Test
    fun `an empty portfolio has no slices`() {
        expectThat(computeAllocation(emptyList())).isEmpty()
    }
}
