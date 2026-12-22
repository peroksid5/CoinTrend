package com.cointrend.presentation.ui.settings

import com.cointrend.domain.features.app.SetWallpaperColorsUseCase
import com.cointrend.domain.features.app.GetWallpaperColorsFlowUseCase
import com.cointrend.presentation.models.SettingsAutoRefreshIntervalUi
import com.cointrend.domain.features.app.SetHideValuesUseCase
import com.cointrend.domain.features.app.GetHideValuesFlowUseCase
import com.cointrend.domain.features.app.SetAutoRefreshIntervalUseCase
import com.cointrend.domain.features.app.GetAutoRefreshIntervalFlowUseCase
import com.cointrend.domain.features.app.SetAutoRefreshUseCase
import com.cointrend.domain.features.app.GetAutoRefreshFlowUseCase
import com.cointrend.domain.features.app.SetCoinGeckoApiKeyUseCase
import com.cointrend.domain.features.app.GetCoinGeckoApiKeyFlowUseCase
import com.cointrend.domain.features.backup.ImportHoldingsCsvUseCase
import com.cointrend.domain.features.backup.ExportHoldingsCsvUseCase
import android.content.ContentResolver
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.app.GetNumberFormatFlowUseCase
import com.cointrend.domain.features.app.GetPureBlackFlowUseCase
import com.cointrend.domain.features.app.GetPureWhiteFlowUseCase
import com.cointrend.domain.features.app.GetStartScreenFlowUseCase
import com.cointrend.domain.features.app.SetNumberFormatUseCase
import com.cointrend.domain.features.app.SetPureBlackUseCase
import com.cointrend.domain.features.app.SetPureWhiteUseCase
import com.cointrend.domain.features.app.GetThemeModeFlowUseCase
import com.cointrend.domain.features.app.SetStartScreenUseCase
import com.cointrend.domain.features.app.SetThemeModeUseCase
import com.cointrend.domain.features.backup.ExportBackupUseCase
import com.cointrend.domain.features.backup.ImportBackupUseCase
import com.cointrend.domain.features.backup.InvalidBackupFileException
import com.cointrend.domain.features.backup.WrongBackupPasswordException
import com.cointrend.domain.features.security.GetAppLockEnabledFlowUseCase
import com.cointrend.domain.features.security.GetRelockTimeoutFlowUseCase
import com.cointrend.domain.features.security.SetRelockTimeoutUseCase
import com.cointrend.domain.features.security.SetAppLockEnabledUseCase
import com.cointrend.domain.features.settings.GetSettingsConfigurationFlowUseCase
import com.cointrend.domain.features.settings.SetCurrencyUseCase
import com.cointrend.domain.features.settings.SetDefaultTimeRangeUseCase
import com.cointrend.domain.features.settings.models.SettingsConfiguration
import com.cointrend.presentation.mappers.SettingsUiMapper
import com.cointrend.presentation.models.SettingsCurrencyUi
import com.cointrend.presentation.models.SettingsPriceChangePeriodUi
import com.cointrend.presentation.models.SettingsRelockTimeoutUi
import com.cointrend.presentation.models.SettingsNumberFormatUi
import com.cointrend.presentation.models.SettingsStartScreenUi
import com.cointrend.presentation.formatting.AppFormatting
import com.cointrend.presentation.models.SettingsState
import com.cointrend.presentation.models.SettingsThemeModeUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val getSettingsConfigurationFlowUseCase: GetSettingsConfigurationFlowUseCase,
    private val setDefaultTimeRangeUseCase: SetDefaultTimeRangeUseCase,
    private val setCurrencyUseCase: SetCurrencyUseCase,
    private val getThemeModeFlowUseCase: GetThemeModeFlowUseCase,
    private val setThemeModeUseCase: SetThemeModeUseCase,
    private val getPureBlackFlowUseCase: GetPureBlackFlowUseCase,
    private val setPureBlackUseCase: SetPureBlackUseCase,
    private val getPureWhiteFlowUseCase: GetPureWhiteFlowUseCase,
    private val setPureWhiteUseCase: SetPureWhiteUseCase,
    private val getStartScreenFlowUseCase: GetStartScreenFlowUseCase,
    private val setStartScreenUseCase: SetStartScreenUseCase,
    private val getNumberFormatFlowUseCase: GetNumberFormatFlowUseCase,
    private val setNumberFormatUseCase: SetNumberFormatUseCase,
    private val getAppLockEnabledFlowUseCase: GetAppLockEnabledFlowUseCase,
    private val setAppLockEnabledUseCase: SetAppLockEnabledUseCase,
    private val getRelockTimeoutFlowUseCase: GetRelockTimeoutFlowUseCase,
    private val setRelockTimeoutUseCase: SetRelockTimeoutUseCase,
    private val exportBackupUseCase: ExportBackupUseCase,
    private val importBackupUseCase: ImportBackupUseCase,
    private val exportHoldingsCsvUseCase: ExportHoldingsCsvUseCase,
    private val importHoldingsCsvUseCase: ImportHoldingsCsvUseCase,
    private val getCoinGeckoApiKeyFlowUseCase: GetCoinGeckoApiKeyFlowUseCase,
    private val setCoinGeckoApiKeyUseCase: SetCoinGeckoApiKeyUseCase,
    private val getAutoRefreshFlowUseCase: GetAutoRefreshFlowUseCase,
    private val setAutoRefreshUseCase: SetAutoRefreshUseCase,
    private val getAutoRefreshIntervalFlowUseCase: GetAutoRefreshIntervalFlowUseCase,
    private val setAutoRefreshIntervalUseCase: SetAutoRefreshIntervalUseCase,
    private val getHideValuesFlowUseCase: GetHideValuesFlowUseCase,
    private val getWallpaperColorsFlowUseCase: GetWallpaperColorsFlowUseCase,
    private val setWallpaperColorsUseCase: SetWallpaperColorsUseCase,
    private val setHideValuesUseCase: SetHideValuesUseCase,
    private val mapper: SettingsUiMapper
) : ViewModel() {

    var state by mutableStateOf(
        SettingsState(
            priceChangePeriodOptions = SettingsPriceChangePeriodUi.entries.toImmutableList(),
            selectedPriceChangePeriod = null,
            startScreenOptions = SettingsStartScreenUi.entries.toImmutableList(),
            selectedStartScreen = null,
            numberFormatOptions = SettingsNumberFormatUi.entries.toImmutableList(),
            selectedNumberFormat = null,
            currencyOptions = SettingsCurrencyUi.entries.toImmutableList(),
            selectedCurrency = null,
            themeModeOptions = SettingsThemeModeUi.entries.toImmutableList(),
            selectedThemeMode = null,
            isPureBlackEnabled = false,
            isPureWhiteEnabled = false,
            coinGeckoApiKey = "",
            isAutoRefreshEnabled = false,
            autoRefreshIntervalOptions = SettingsAutoRefreshIntervalUi.entries.toImmutableList(),
            selectedAutoRefreshInterval = null,
            isHideValuesEnabled = false,
            isAppLockEnabled = false,
            relockTimeoutOptions = SettingsRelockTimeoutUi.entries.toImmutableList(),
            selectedRelockTimeout = null,
            isWorking = false,
            message = null
        )
    )
    private set

    private var settingsConfigurationFlowJob: Job? = null
    private var themeModeFlowJob: Job? = null
    private var pureBlackFlowJob: Job? = null
    private var pureWhiteFlowJob: Job? = null
    private var startScreenFlowJob: Job? = null
    private var numberFormatFlowJob: Job? = null
    private var appLockFlowJob: Job? = null
    private var relockTimeoutFlowJob: Job? = null
    private var dataPreferencesFlowJob: Job? = null

    /** Password chosen for the export, kept until the file is created. */
    private var pendingExportPassword: CharArray? = null


    fun init() {
        initSettingsFlowCollection()
        initThemeModeFlowCollection()
        initPureBlackFlowCollection()
        initPureWhiteFlowCollection()
        initStartScreenFlowCollection()
        initNumberFormatFlowCollection()
        initAppLockFlowCollection()
        initRelockTimeoutFlowCollection()
        initDataPreferencesFlowCollection()
    }

    fun onDispose() {
        cancelSettingsConfigurationFlowCollection()
        themeModeFlowJob?.cancel()
        themeModeFlowJob = null
        pureBlackFlowJob?.cancel()
        pureBlackFlowJob = null
        pureWhiteFlowJob?.cancel()
        pureWhiteFlowJob = null
        startScreenFlowJob?.cancel()
        startScreenFlowJob = null
        numberFormatFlowJob?.cancel()
        numberFormatFlowJob = null
        appLockFlowJob?.cancel()
        appLockFlowJob = null
        relockTimeoutFlowJob?.cancel()
        relockTimeoutFlowJob = null
        dataPreferencesFlowJob?.cancel()
        dataPreferencesFlowJob = null
    }

    /** API key, auto refresh and hidden values. */
    private fun initDataPreferencesFlowCollection() {
        dataPreferencesFlowJob?.cancel()

        dataPreferencesFlowJob = viewModelScope.launch {
            launch {
                getCoinGeckoApiKeyFlowUseCase()
                    .catch { Timber.e("getCoinGeckoApiKeyFlowUseCase ERROR: $it") }
                    .collect { state = state.copy(coinGeckoApiKey = it) }
            }
            launch {
                getAutoRefreshFlowUseCase()
                    .catch { Timber.e("getAutoRefreshFlowUseCase ERROR: $it") }
                    .collect { state = state.copy(isAutoRefreshEnabled = it) }
            }
            launch {
                getAutoRefreshIntervalFlowUseCase()
                    .catch { Timber.e("getAutoRefreshIntervalFlowUseCase ERROR: $it") }
                    .collect { interval ->
                        state = state.copy(
                            selectedAutoRefreshInterval = SettingsAutoRefreshIntervalUi.entries.first { it.interval == interval }
                        )
                    }
            }
            launch {
                getWallpaperColorsFlowUseCase()
                    .catch { Timber.e("getWallpaperColorsFlowUseCase ERROR: $it") }
                    .collect { state = state.copy(isWallpaperColorsEnabled = it) }
            }
            launch {
                getHideValuesFlowUseCase()
                    .catch { Timber.e("getHideValuesFlowUseCase ERROR: $it") }
                    .collect { state = state.copy(isHideValuesEnabled = it) }
            }
        }
    }

    fun onCoinGeckoApiKeySaved(apiKey: String) {
        viewModelScope.launch {
            setCoinGeckoApiKeyUseCase(apiKey)
        }
    }

    fun onAutoRefreshChanged(enabled: Boolean) {
        viewModelScope.launch {
            setAutoRefreshUseCase(enabled)
        }
    }

    fun onAutoRefreshIntervalSelected(intervalUi: SettingsAutoRefreshIntervalUi) {
        viewModelScope.launch {
            setAutoRefreshIntervalUseCase(intervalUi.interval)
        }
    }

    fun onWallpaperColorsChanged(enabled: Boolean) {
        viewModelScope.launch {
            setWallpaperColorsUseCase(enabled)
        }
    }

    fun onHideValuesChanged(hidden: Boolean) {
        viewModelScope.launch {
            setHideValuesUseCase(hidden)
        }
    }

    fun onCsvExportFileCreated(uri: Uri?, contentResolver: ContentResolver) {
        if (uri == null) return

        viewModelScope.launch {
            state = state.copy(isWorking = true)

            val result = exportHoldingsCsvUseCase().mapCatching { bytes ->
                withContext(Dispatchers.IO) {
                    val outputStream = contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("The file can't be written")
                    outputStream.use { it.write(bytes) }
                }
            }

            state = state.copy(
                isWorking = false,
                message = result.fold(
                    onSuccess = { "Portfolio exported as CSV. The file is not encrypted: keep it in a safe place." },
                    onFailure = {
                        Timber.e("CSV export ERROR: $it")
                        "The CSV file couldn't be saved. Please try again."
                    }
                )
            )
        }
    }

    fun onCsvImportFileChosen(uri: Uri?, contentResolver: ContentResolver) {
        if (uri == null) return

        viewModelScope.launch {
            state = state.copy(isWorking = true)

            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val inputStream = contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("The file can't be read")
                    inputStream.use { it.readBytes() }
                }
            }.mapCatching { bytes ->
                if (bytes.size > MAX_BACKUP_SIZE_BYTES) {
                    throw InvalidBackupFileException("The file is too big.")
                }
                importHoldingsCsvUseCase(bytes).getOrThrow()
            }

            state = state.copy(
                isWorking = false,
                message = result.fold(
                    onSuccess = {
                        "CSV imported: ${it.holdingsCount} coins owned and ${it.watchedCount} watched."
                    },
                    onFailure = {
                        Timber.e("CSV import ERROR: $it")
                        when (it) {
                            is InvalidBackupFileException -> it.message ?: "This is not a valid CSV file."
                            else -> "The CSV file couldn't be imported. Please try again."
                        }
                    }
                )
            )
        }
    }

    private fun initRelockTimeoutFlowCollection() {
        relockTimeoutFlowJob?.cancel()

        relockTimeoutFlowJob = getRelockTimeoutFlowUseCase()
            .onEach { timeout ->
                state = state.copy(
                    selectedRelockTimeout = SettingsRelockTimeoutUi.entries.first { it.timeout == timeout }
                )
            }
            .catch { Timber.e("getRelockTimeoutFlowUseCase ERROR: $it") }
            .launchIn(viewModelScope)
    }

    fun onRelockTimeoutSelected(timeoutUi: SettingsRelockTimeoutUi) {
        if (timeoutUi != state.selectedRelockTimeout) {
            viewModelScope.launch {
                setRelockTimeoutUseCase(timeoutUi.timeout)
            }
        }
    }

    private fun initAppLockFlowCollection() {
        appLockFlowJob?.cancel()

        appLockFlowJob = getAppLockEnabledFlowUseCase()
            .onEach { state = state.copy(isAppLockEnabled = it) }
            .catch { Timber.e("getAppLockEnabledFlowUseCase ERROR: $it") }
            .launchIn(viewModelScope)
    }

    /** Called after a successful system authentication. */
    fun onAppLockAuthenticated(enable: Boolean) {
        viewModelScope.launch {
            setAppLockEnabledUseCase(enabled = enable).onSuccess {
                showMessage(
                    if (enable) {
                        "App lock is on. CoinTrend will ask to unlock when opened, and when you come back after the time chosen below."
                    } else {
                        "App lock is off."
                    }
                )
            }.onFailure {
                Timber.e("setAppLockEnabledUseCase ERROR: $it")
                showMessage("The app lock couldn't be changed. Check that a screen lock is set, then try again.")
            }
        }
    }

    fun showMessage(message: String) {
        state = state.copy(message = message)
    }

    fun onMessageDismissed() {
        state = state.copy(message = null)
    }

    fun onExportPasswordChosen(password: CharArray) {
        pendingExportPassword?.fill(' ')
        pendingExportPassword = password
    }

    /** Called with the file chosen by the user, or null if the file selection was cancelled. */
    fun onExportFileCreated(uri: Uri?, contentResolver: ContentResolver) {
        val password = pendingExportPassword ?: return
        pendingExportPassword = null

        if (uri == null) {
            password.fill(' ')
            return
        }

        viewModelScope.launch {
            state = state.copy(isWorking = true)

            val result = exportBackupUseCase(password).mapCatching { bytes ->
                withContext(Dispatchers.IO) {
                    val outputStream = contentResolver.openOutputStream(uri)
                        ?: throw IllegalStateException("The file can't be written")
                    outputStream.use { it.write(bytes) }
                }
            }

            password.fill(' ')

            state = state.copy(
                isWorking = false,
                message = result.fold(
                    onSuccess = { "Backup saved. Keep the password: it is needed to import the backup." },
                    onFailure = {
                        Timber.e("Export ERROR: $it")
                        "The backup couldn't be saved. Please try again."
                    }
                )
            )
        }
    }

    fun onImportConfirmed(uri: Uri, password: CharArray, contentResolver: ContentResolver) {
        viewModelScope.launch {
            state = state.copy(isWorking = true)

            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val inputStream = contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("The file can't be read")
                    inputStream.use { it.readBytes() }
                }
            }.mapCatching { bytes ->
                if (bytes.size > MAX_BACKUP_SIZE_BYTES) {
                    throw InvalidBackupFileException("The file is too big to be a CoinTrend backup.")
                }
                importBackupUseCase(bytes, password).getOrThrow()
            }

            password.fill(' ')

            state = state.copy(
                isWorking = false,
                message = result.fold(
                    onSuccess = {
                        "Backup imported: ${it.holdingsCount} coins owned and ${it.watchedCount} watched."
                    },
                    onFailure = {
                        Timber.e("Import ERROR: $it")
                        when (it) {
                            is WrongBackupPasswordException -> "Wrong password, or the file is damaged."
                            is InvalidBackupFileException -> it.message ?: "This is not a valid backup file."
                            else -> "The backup couldn't be imported. Please try again."
                        }
                    }
                )
            )
        }
    }

    override fun onCleared() {
        pendingExportPassword?.fill(' ')
        super.onCleared()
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

    private fun initNumberFormatFlowCollection() {
        numberFormatFlowJob?.cancel()

        numberFormatFlowJob = getNumberFormatFlowUseCase()
            .onEach { numberFormat ->
                state = state.copy(
                    selectedNumberFormat = SettingsNumberFormatUi.entries.first { it.numberFormat == numberFormat }
                )
            }
            .catch { Timber.e("getNumberFormatFlowUseCase ERROR: $it") }
            .launchIn(viewModelScope)
    }

    fun onNumberFormatSelected(numberFormatUi: SettingsNumberFormatUi) {
        // Used right away, also before the stored setting is read back
        AppFormatting.numberFormatStyle = numberFormatUi.numberFormat
        viewModelScope.launch {
            setNumberFormatUseCase(numberFormatUi.numberFormat)
        }
    }

    /** Example of the numbers with the system language and region, e.g. "1.234,56". */
    fun systemNumberFormatExample(): String {
        return java.text.NumberFormat.getNumberInstance(AppFormatting.regionalLocale()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(1234.56)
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

    private fun initPureBlackFlowCollection() {
        pureBlackFlowJob?.cancel()

        pureBlackFlowJob = getPureBlackFlowUseCase()
            .onEach { state = state.copy(isPureBlackEnabled = it) }
            .catch { Timber.e("getPureBlackFlowUseCase ERROR: $it") }
            .launchIn(viewModelScope)
    }

    private fun initPureWhiteFlowCollection() {
        pureWhiteFlowJob?.cancel()

        pureWhiteFlowJob = getPureWhiteFlowUseCase()
            .onEach { state = state.copy(isPureWhiteEnabled = it) }
            .catch { Timber.e("getPureWhiteFlowUseCase ERROR: $it") }
            .launchIn(viewModelScope)
    }

    fun onPureWhiteChanged(enabled: Boolean) {
        viewModelScope.launch {
            setPureWhiteUseCase(enabled)
        }
    }

    fun onPureBlackChanged(enabled: Boolean) {
        viewModelScope.launch {
            setPureBlackUseCase(enabled)
        }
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

    companion object {
        private const val MAX_BACKUP_SIZE_BYTES = 10 * 1024 * 1024
    }

}
