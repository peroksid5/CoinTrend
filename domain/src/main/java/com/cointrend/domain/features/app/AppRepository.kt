package com.cointrend.domain.features.app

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

    /** Pure white light theme for e-ink screens. */
    fun getPureWhiteFlow(): Flow<Boolean>
    suspend fun setPureWhite(enabled: Boolean)

    fun getPortfolioSortFlow(): Flow<PortfolioSort>
    suspend fun setPortfolioSort(sort: PortfolioSort)

}
