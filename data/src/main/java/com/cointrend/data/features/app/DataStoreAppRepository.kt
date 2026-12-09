package com.cointrend.data.features.app

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cointrend.domain.features.app.AppRepository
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

    companion object {
        val DEFAULT_THEME_MODE = ThemeMode.System
    }

}
