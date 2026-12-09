package com.cointrend.domain.models

import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.containsExactly
import strikt.assertions.isEqualTo
import java.time.LocalDateTime

class StalenessTest {

    private val now = LocalDateTime.of(2026, 12, 9, 12, 0)

    @Test
    fun `idsOfCoinsToRefresh returns coins without market data and coins older than max age`() {
        val coins = listOf(
            coin("fresh", lastUpdate = now.minusMinutes(5)),
            coin("stale", lastUpdate = now.minusMinutes(40)),
            coin("exactly-max-age", lastUpdate = now.minusMinutes(15)),
            coin("missing", lastUpdate = null)
        )

        expectThat(coins.idsOfCoinsToRefresh(maxAgeMinutes = 15, now = now))
            .containsExactly("stale", "exactly-max-age", "missing")
    }

    @Test
    fun `idsOfCoinsToRefresh with null max age returns all the coins`() {
        val coins = listOf(
            coin("fresh", lastUpdate = now),
            coin("missing", lastUpdate = null)
        )

        expectThat(coins.idsOfCoinsToRefresh(maxAgeMinutes = null, now = now))
            .containsExactly("fresh", "missing")
    }

    @Test
    fun `automaticRefreshMaxAgeMinutes is half of the refresh period`() {
        expectThat(automaticRefreshMaxAgeMinutes(30)).isEqualTo(15L)
    }

    private fun coin(id: String, lastUpdate: LocalDateTime?) = CoinWithMarketData(
        id = id,
        name = id,
        symbol = id,
        image = "",
        rank = null,
        marketData = lastUpdate?.let {
            CoinMarketData(
                price = 1.0,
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
                lastUpdate = it
            )
        }
    )

}
