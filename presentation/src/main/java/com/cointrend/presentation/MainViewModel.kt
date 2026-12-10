package com.cointrend.presentation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.app.GetStartScreenFlowUseCase
import com.cointrend.domain.features.app.GetThemeModeFlowUseCase
import com.cointrend.domain.features.app.IsPlayStoreReviewAlertAlreadyShownUseCase
import com.cointrend.domain.features.app.SetPlayStoreReviewAlertShownUseCase
import com.cointrend.domain.features.settings.GetSettingsConfigurationFlowUseCase
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val isPlayStoreReviewAlertAlreadyShownUseCase: IsPlayStoreReviewAlertAlreadyShownUseCase,
    private val setPlayStoreReviewAlertShownUseCase: SetPlayStoreReviewAlertShownUseCase,
    private val getSettingsConfigurationFlowUseCase: GetSettingsConfigurationFlowUseCase,
    getThemeModeFlowUseCase: GetThemeModeFlowUseCase,
    getStartScreenFlowUseCase: GetStartScreenFlowUseCase
) : ViewModel() {

    /** Tab opened when the app starts, read once at launch. */
    val startScreen: StartScreen = runBlocking {
        getStartScreenFlowUseCase().firstOrNull() ?: StartScreen.Market
    }

    /** Theme chosen by the user. Null until the stored preference has been read. */
    val themeMode: StateFlow<ThemeMode?> = getThemeModeFlowUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    var shouldShowPlayStoreReviewAlert by mutableStateOf(false)
        private set

    init {
        // The GetSettingsConfigurationFlowUseCase is called in a blocking way so that the
        // GlobalSettingsConfiguration used throughout the App is initialised with the stored settings,
        // and the initial network calls are made with the correct settings.
        // TODO: check if there are better ways to ensure the settings initialization without the runBlocking call.
        runBlocking {
            val initialSettings = getSettingsConfigurationFlowUseCase().catch {
                Timber.e("Initial SettingsConfiguration ERROR: $it")
            }.firstOrNull()

            Timber.d("Initial SettingsConfiguration SUCCESS: $initialSettings")
        }
    }


    fun init() {
        viewModelScope.launch {
            shouldShowPlayStoreReviewAlert = !isPlayStoreReviewAlertAlreadyShownUseCase()
        }
    }

    fun onPlayStoreReviewAlertShown() {
        shouldShowPlayStoreReviewAlert = false

        viewModelScope.launch {
            setPlayStoreReviewAlertShownUseCase()
        }
    }

}