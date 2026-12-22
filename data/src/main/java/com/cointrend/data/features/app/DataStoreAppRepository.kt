package com.cointrend.data.features.app

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cointrend.domain.features.app.AppRepository
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.AutoRefreshInterval
import com.cointrend.domain.models.NumberFormatStyle
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import timber.log.Timber
import javax.inject.Inject

class DataStoreAppRepository @Inject constructor(
    private val preferencesDataStore: DataStore<Preferences>
) : AppRepository {

    private val isPlayStoreReviewAlertAlreadyShown = booleanPreferencesKey("IS_PLAY_STORE_REVIEW_ALREADY_SHOWN_KEY")
    private val themeModeKey = stringPreferencesKey("THEME_MODE_KEY")
    private val startScreenKey = stringPreferencesKey("START_SCREEN_KEY")
    private val portfolioSortKey = stringPreferencesKey("PORTFOLIO_SORT_KEY")
    private val pureBlackKey = booleanPreferencesKey("PURE_BLACK_KEY")
    private val pureWhiteKey = booleanPreferencesKey("PURE_WHITE_KEY")
    private val numberFormatKey = stringPreferencesKey("NUMBER_FORMAT_KEY")
    private val coinGeckoApiKeyKey = stringPreferencesKey("COINGECKO_API_KEY")
    private val autoRefreshKey = booleanPreferencesKey("AUTO_REFRESH_KEY")
    private val autoRefreshIntervalKey = stringPreferencesKey("AUTO_REFRESH_INTERVAL_KEY")
    private val hideValuesKey = booleanPreferencesKey("HIDE_VALUES_KEY")
    private val wallpaperColorsKey = booleanPreferencesKey("WALLPAPER_COLORS_KEY")


    override suspend fun isPlayStoreReviewAlertAlreadyShown(): Boolean {
        return try {
            preferencesDataStore.data.first()[isPlayStoreReviewAlertAlreadyShown] ?: false
        } catch (e: Exception) {
            Timber.e("isAppFirstLaunch ERROR: $e")
            true
        }
    }

    override suspend fun setPlayStoreReviewAlertShown() {
        preferencesDataStore.edit {
            it[isPlayStoreReviewAlertAlreadyShown] = true
        }
    }

    override fun getThemeModeFlow(): Flow<ThemeMode> {
        return preferencesDataStore.data
            .map { preferences ->
                ThemeMode.entries.firstOrNull { it.name == preferences[themeModeKey] } ?: DEFAULT_THEME_MODE
            }
            .catch {
                Timber.e("getThemeModeFlow ERROR: $it")
                emit(DEFAULT_THEME_MODE)
            }
            .distinctUntilChanged()
    }

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        preferencesDataStore.edit {
            it[themeModeKey] = themeMode.name
        }
    }

    override fun getStartScreenFlow(): Flow<StartScreen> {
        return preferencesDataStore.data
            .map { preferences ->
                StartScreen.entries.firstOrNull { it.name == preferences[startScreenKey] } ?: DEFAULT_START_SCREEN
            }
            .catch {
                Timber.e("getStartScreenFlow ERROR: $it")
                emit(DEFAULT_START_SCREEN)
            }
            .distinctUntilChanged()
    }

    override suspend fun setStartScreen(startScreen: StartScreen) {
        preferencesDataStore.edit {
            it[startScreenKey] = startScreen.name
        }
    }

    override fun getPureBlackFlow(): Flow<Boolean> {
        return preferencesDataStore.data
            .map { it[pureBlackKey] ?: false }
            .catch {
                Timber.e("getPureBlackFlow ERROR: $it")
                emit(false)
            }
            .distinctUntilChanged()
    }

    override suspend fun setPureBlack(enabled: Boolean) {
        preferencesDataStore.edit {
            it[pureBlackKey] = enabled
        }
    }

    override fun getNumberFormatFlow(): Flow<NumberFormatStyle> {
        return preferencesDataStore.data
            .map { preferences ->
                NumberFormatStyle.entries.firstOrNull { it.name == preferences[numberFormatKey] }
                    ?: NumberFormatStyle.System
            }
            .catch {
                Timber.e("getNumberFormatFlow ERROR: $it")
                emit(NumberFormatStyle.System)
            }
            .distinctUntilChanged()
    }

    override suspend fun setNumberFormat(numberFormat: NumberFormatStyle) {
        preferencesDataStore.edit {
            it[numberFormatKey] = numberFormat.name
        }
    }

    override fun getPureWhiteFlow(): Flow<Boolean> {
        return preferencesDataStore.data
            .map { it[pureWhiteKey] ?: false }
            .catch {
                Timber.e("getPureWhiteFlow ERROR: $it")
                emit(false)
            }
            .distinctUntilChanged()
    }

    override suspend fun setPureWhite(enabled: Boolean) {
        preferencesDataStore.edit {
            it[pureWhiteKey] = enabled
        }
    }

    override fun getCoinGeckoApiKeyFlow(): Flow<String> {
        return preferencesDataStore.data
            .map { it[coinGeckoApiKeyKey].orEmpty() }
            .catch {
                Timber.e("getCoinGeckoApiKeyFlow ERROR: $it")
                emit("")
            }
            .distinctUntilChanged()
    }

    override suspend fun setCoinGeckoApiKey(apiKey: String) {
        preferencesDataStore.edit {
            if (apiKey.isEmpty()) it.remove(coinGeckoApiKeyKey) else it[coinGeckoApiKeyKey] = apiKey
        }
    }

    override fun getAutoRefreshFlow(): Flow<Boolean> {
        return preferencesDataStore.data
            .map { it[autoRefreshKey] ?: false }
            .catch {
                Timber.e("getAutoRefreshFlow ERROR: $it")
                emit(false)
            }
            .distinctUntilChanged()
    }

    override suspend fun setAutoRefresh(enabled: Boolean) {
        preferencesDataStore.edit {
            it[autoRefreshKey] = enabled
        }
    }

    override fun getAutoRefreshIntervalFlow(): Flow<AutoRefreshInterval> {
        return preferencesDataStore.data
            .map { preferences ->
                AutoRefreshInterval.entries.firstOrNull { it.name == preferences[autoRefreshIntervalKey] }
                    ?: DEFAULT_AUTO_REFRESH_INTERVAL
            }
            .catch {
                Timber.e("getAutoRefreshIntervalFlow ERROR: $it")
                emit(DEFAULT_AUTO_REFRESH_INTERVAL)
            }
            .distinctUntilChanged()
    }

    override suspend fun setAutoRefreshInterval(interval: AutoRefreshInterval) {
        preferencesDataStore.edit {
            it[autoRefreshIntervalKey] = interval.name
        }
    }

    override fun getWallpaperColorsFlow(): Flow<Boolean> {
        return preferencesDataStore.data
            .map { it[wallpaperColorsKey] ?: false }
            .catch {
                Timber.e("getWallpaperColorsFlow ERROR: $it")
                emit(false)
            }
            .distinctUntilChanged()
    }

    override suspend fun setWallpaperColors(enabled: Boolean) {
        preferencesDataStore.edit {
            it[wallpaperColorsKey] = enabled
        }
    }

    override fun getHideValuesFlow(): Flow<Boolean> {
        return preferencesDataStore.data
            .map { it[hideValuesKey] ?: false }
            .catch {
                Timber.e("getHideValuesFlow ERROR: $it")
                emit(false)
            }
            .distinctUntilChanged()
    }

    override suspend fun setHideValues(hidden: Boolean) {
        preferencesDataStore.edit {
            it[hideValuesKey] = hidden
        }
    }

    override fun getPortfolioSortFlow(): Flow<PortfolioSort> {
        return preferencesDataStore.data
            .map { preferences ->
                PortfolioSort.entries.firstOrNull { it.name == preferences[portfolioSortKey] } ?: DEFAULT_PORTFOLIO_SORT
            }
            .catch {
                Timber.e("getPortfolioSortFlow ERROR: $it")
                emit(DEFAULT_PORTFOLIO_SORT)
            }
            .distinctUntilChanged()
    }

    override suspend fun setPortfolioSort(sort: PortfolioSort) {
        preferencesDataStore.edit {
            it[portfolioSortKey] = sort.name
        }
    }

    companion object {
        val DEFAULT_PORTFOLIO_SORT = PortfolioSort.Value
        val DEFAULT_THEME_MODE = ThemeMode.System
        val DEFAULT_START_SCREEN = StartScreen.Market
        val DEFAULT_AUTO_REFRESH_INTERVAL = AutoRefreshInterval.Minutes5
    }

}
