package com.cointrend.data.features.marketchart

import com.cointrend.data.features.marketchart.local.MarketChartCacheMapper
import com.cointrend.domain.features.marketchart.models.MarketChartDataPoint
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isEqualTo
import strikt.assertions.isNull
import java.time.LocalDateTime

class MarketChartCacheMapperTest {

    private val cut = MarketChartCacheMapper()

    @Test
    fun `encode and decode return the same data points`() {
        val points = listOf(
            MarketChartDataPoint(date = LocalDateTime.of(2026, 12, 9, 10, 0, 0, 123_000_000), price = 94_123.456789),
            MarketChartDataPoint(date = LocalDateTime.of(2026, 12, 9, 10, 5), price = 0.000012345),
            MarketChartDataPoint(date = LocalDateTime.of(2026, 12, 9, 10, 10), price = 1.0E-9)
        )

        expectThat(cut.decode(cut.encode(points))).isEqualTo(points)
    }

    @Test
    fun `decode of an empty string returns an empty list`() {
        expectThat(cut.decode("")).isEqualTo(emptyList())
    }

    @Test
    fun `decode of an invalid string returns null`() {
        expectThat(cut.decode("123:abc")).isNull()
        expectThat(cut.decode("not-a-chart")).isNull()
    }

}
