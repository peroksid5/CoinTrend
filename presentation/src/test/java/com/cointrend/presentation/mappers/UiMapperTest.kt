package com.cointrend.presentation.mappers

import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.Ordering
import com.cointrend.domain.models.TimeRange
import com.cointrend.presentation.mocks.expectedCoinWithMarketData
import com.cointrend.presentation.mocks.expectedCoinWithMissingMarketData
import com.cointrend.presentation.models.CoinWithMarketDataUiItem
import com.cointrend.presentation.models.CoinWithShimmeringMarketDataUiItem
import org.junit.Before
import org.junit.Test
import strikt.api.expectThat
import strikt.assertions.isA

class UiMapperTest {

    private lateinit var cut: UiMapper

    @Before
    fun setUp() {
        cut = UiMapper(
            settingsConfiguration = GlobalSettingsConfiguration(
                currency = Currency.USD,
                ordering = Ordering.MarketCapDesc,
                defaultTimeRange = TimeRange.Week
            )
        )
    }


    @Test
    fun `mapCoinWithMarketDataUiItemsList maps coins with CoinMarketData as CoinWithMarketDataUiItem and maps coins with missing CoinWithMarketData as CoinWithShimmeringMarketDataUiItem`() {
        val coinsWithMarketDataList = listOf(
            expectedCoinWithMarketData,
            expectedCoinWithMissingMarketData
        )

        val result = cut.mapCoinWithMarketDataUiItemsList(
            coinsList = coinsWithMarketDataList
        )

        expectThat(result[0]).isA<CoinWithMarketDataUiItem>()
        expectThat(result[1]).isA<CoinWithShimmeringMarketDataUiItem>()
    }

}