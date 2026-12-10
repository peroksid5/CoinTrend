package com.cointrend.domain.features.app

import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow

interface AppRepository {

    suspend fun isPlayStoreReviewAlertAlreadyShown(): Boolean
    suspend fun setPlayStoreReviewAlertShown()

    fun getThemeModeFlow(): Flow<ThemeMode>
    suspend fun setThemeMode(themeMode: ThemeMode)

    fun getStartScreenFlow(): Flow<StartScreen>
    suspend fun setStartScreen(startScreen: StartScreen)

    fun getPortfolioSortFlow(): Flow<PortfolioSort>
    suspend fun setPortfolioSort(sort: PortfolioSort)

}
