package com.cointrend.presentation.ui.settings

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.app.GetStartScreenFlowUseCase
import com.cointrend.domain.features.app.GetThemeModeFlowUseCase
import com.cointrend.domain.features.app.SetStartScreenUseCase
import com.cointrend.domain.features.app.SetThemeModeUseCase
import com.cointrend.domain.features.settings.GetSettingsConfigurationFlowUseCase
import com.cointrend.domain.features.settings.SetCurrencyUseCase
import com.cointrend.domain.features.settings.SetDefaultTimeRangeUseCase
import com.cointrend.domain.features.settings.models.SettingsConfiguration
import com.cointrend.presentation.mappers.SettingsUiMapper
import com.cointrend.presentation.models.SettingsCurrencyUi
import com.cointrend.presentation.models.SettingsPriceChangePeriodUi
import com.cointrend.presentation.models.SettingsStartScreenUi
import com.cointrend.presentation.models.SettingsState
import com.cointrend.presentation.models.SettingsThemeModeUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getSettingsConfigurationFlowUseCase: GetSettingsConfigurationFlowUseCase,
    private val setDefaultTimeRangeUseCase: SetDefaultTimeRangeUseCase,
    private val setCurrencyUseCase: SetCurrencyUseCase,
    private val getThemeModeFlowUseCase: GetThemeModeFlowUseCase,
    private val setThemeModeUseCase: SetThemeModeUseCase,
    private val getStartScreenFlowUseCase: GetStartScreenFlowUseCase,
    private val setStartScreenUseCase: SetStartScreenUseCase,
    private val mapper: SettingsUiMapper
) : ViewModel() {

    var state by mutableStateOf(
        SettingsState(
            priceChangePeriodOptions = SettingsPriceChangePeriodUi.entries.toImmutableList(),
            selectedPriceChangePeriod = null,
            startScreenOptions = SettingsStartScreenUi.entries.toImmutableList(),
            selectedStartScreen = null,
            currencyOptions = SettingsCurrencyUi.entries.toImmutableList(),
            selectedCurrency = null,
            themeModeOptions = SettingsThemeModeUi.entries.toImmutableList(),
            selectedThemeMode = null
        )
    )
    private set

    private var settingsConfigurationFlowJob: Job? = null
    private var themeModeFlowJob: Job? = null
    private var startScreenFlowJob: Job? = null


    fun init() {
        initSettingsFlowCollection()
        initThemeModeFlowCollection()
        initStartScreenFlowCollection()
    }

    fun onDispose() {
        cancelSettingsConfigurationFlowCollection()
        themeModeFlowJob?.cancel()
        themeModeFlowJob = null
        startScreenFlowJob?.cancel()
        startScreenFlowJob = null
    }

    private fun initStartScreenFlowCollection() {
        startScreenFlowJob?.cancel()

        startScreenFlowJob = getStartScreenFlowUseCase()
            .onEach { startScreen ->
                state = state.copy(
                    selectedStartScreen = SettingsStartScreenUi.entries.first { it.startScreen == startScreen }
                )
            }.catch {
                Timber.e("getStartScreenFlowUseCase ERROR: $it")
            }.launchIn(viewModelScope)
    }

    fun onStartScreenSelected(startScreenUi: SettingsStartScreenUi) {
        if (startScreenUi != state.selectedStartScreen) {
            viewModelScope.launch {
                setStartScreenUseCase(startScreen = startScreenUi.startScreen)
            }
        }
    }

    private fun initThemeModeFlowCollection() {
        themeModeFlowJob?.cancel()

        themeModeFlowJob = getThemeModeFlowUseCase()
            .onEach { themeMode ->
                state = state.copy(
                    selectedThemeMode = SettingsThemeModeUi.entries.first { it.themeMode == themeMode }
                )
            }.catch {
                Timber.e("getThemeModeFlowUseCase ERROR: $it")
            }.launchIn(viewModelScope)
    }

    fun onThemeModeSelected(themeModeUi: SettingsThemeModeUi) {
        if (themeModeUi != state.selectedThemeMode) {
            viewModelScope.launch {
                setThemeModeUseCase(themeMode = themeModeUi.themeMode)
            }
        }
    }

    private fun initSettingsFlowCollection() {
        cancelSettingsConfigurationFlowCollection()

        // Single source of truth of the settings configuration
        settingsConfigurationFlowJob = getSettingsConfigurationFlowUseCase()
            .onEach {
                handleGetSettingsConfigurationState(Result.success(it))
            }.catch {
                handleGetSettingsConfigurationState(Result.failure(it))

                // After this catch the flow is interrupted and it must be collected
                // again to obtain new data.
                cancelSettingsConfigurationFlowCollection()
            }.launchIn(viewModelScope)
    }

    private fun handleGetSettingsConfigurationState(result: Result<SettingsConfiguration>) {
        result.onSuccess {
            Timber.d("getSettingsConfigurationFlowUseCase SUCCESS: $it")

            val priceChangePeriodUi = mapper.mapPriceChangePeriodUi(timeRange = it.defaultTimeRange)

            state = state.copy(
                selectedPriceChangePeriod = priceChangePeriodUi,
                // null if the stored currency is not offered in the settings (e.g. BTC)
                selectedCurrency = SettingsCurrencyUi.entries.firstOrNull { currencyUi ->
                    currencyUi.currency == it.currency
                }
            )
        }.onFailure {
            Timber.e("getSettingsConfigurationFlowUseCase ERROR: $it")

        }
    }


    fun onPriceChangePeriodSelected(priceChangePeriodUi: SettingsPriceChangePeriodUi) {
        if (priceChangePeriodUi != state.selectedPriceChangePeriod) {
            viewModelScope.launch {
                val result = setDefaultTimeRangeUseCase(timeRange = priceChangePeriodUi.timeRange)

                result.onSuccess {
                    Timber.d("setDefaultTimeRangeUseCase() to ${priceChangePeriodUi.timeRange} SUCCESS")
                }.onFailure {
                    Timber.e("setDefaultTimeRangeUseCase() to ${priceChangePeriodUi.timeRange} ERROR: $it")
                }
            }
        }
    }

    fun onCurrencySelected(currencyUi: SettingsCurrencyUi) {
        if (currencyUi != state.selectedCurrency) {
            viewModelScope.launch {
                setCurrencyUseCase(currency = currencyUi.currency).onSuccess {
                    Timber.d("setCurrencyUseCase() to ${currencyUi.currency} SUCCESS")
                }.onFailure {
                    Timber.e("setCurrencyUseCase() to ${currencyUi.currency} ERROR: $it")
                }
            }
        }
    }

    private fun cancelSettingsConfigurationFlowCollection() {
        settingsConfigurationFlowJob?.cancel()
        settingsConfigurationFlowJob = null
    }

}