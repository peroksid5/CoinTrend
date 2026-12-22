package com.cointrend.domain.features.app

import com.cointrend.domain.models.AutoRefreshInterval
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import com.cointrend.domain.models.NumberFormatStyle
import kotlinx.coroutines.flow.Flow

interface AppRepository {

    suspend fun isPlayStoreReviewAlertAlreadyShown(): Boolean
    suspend fun setPlayStoreReviewAlertShown()

    fun getThemeModeFlow(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)

    fun getStartScreenFlow(): Flow<StartScreen>
    suspend fun setStartScreen(startScreen: StartScreen)

    /** Pure black dark theme for OLED screens. */
    fun getPureBlackFlow(): Flow<Boolean>
    suspend fun setPureBlack(enabled: Boolean)

    fun getNumberFormatFlow(): Flow<NumberFormatStyle>
    suspend fun setNumberFormat(numberFormat: NumberFormatStyle)

    /** Colors taken from the wallpaper (Material You, Android 12+). */
    fun getWallpaperColorsFlow(): Flow<Boolean>
    suspend fun setWallpaperColors(enabled: Boolean)

    /** Pure white light theme for e-ink screens. */
    fun getPureWhiteFlow(): Flow<Boolean>
    suspend fun setPureWhite(enabled: Boolean)

    fun getPortfolioSortFlow(): Flow<PortfolioSort>
    suspend fun setPortfolioSort(sort: PortfolioSort)

    /** Personal CoinGecko Demo API key, empty when not set. */
    fun getCoinGeckoApiKeyFlow(): Flow<String>
    suspend fun setCoinGeckoApiKey(apiKey: String)

    /** Periodic refresh of the prices while the app is open. */
    fun getAutoRefreshFlow(): Flow<Boolean>
    suspend fun setAutoRefresh(enabled: Boolean)

    fun getAutoRefreshIntervalFlow(): Flow<AutoRefreshInterval>
    suspend fun setAutoRefreshInterval(interval: AutoRefreshInterval)

    /** Portfolio values hidden (privacy mode). */
    fun getHideValuesFlow(): Flow<Boolean>
    suspend fun setHideValues(hidden: Boolean)

}
