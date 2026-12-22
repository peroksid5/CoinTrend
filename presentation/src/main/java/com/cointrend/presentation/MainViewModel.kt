package com.cointrend.presentation

import com.cointrend.presentation.commoncomposables.AutoRefreshState
import com.cointrend.domain.features.app.GetAutoRefreshIntervalFlowUseCase
import com.cointrend.domain.features.app.GetAutoRefreshFlowUseCase
import com.cointrend.presentation.formatting.AppFormatting
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.app.GetNumberFormatFlowUseCase
import com.cointrend.domain.features.app.GetPureBlackFlowUseCase
import com.cointrend.domain.features.app.GetPureWhiteFlowUseCase
import com.cointrend.domain.features.app.GetStartScreenFlowUseCase
import com.cointrend.domain.features.app.GetThemeModeFlowUseCase
import com.cointrend.domain.features.app.SetPlayStoreReviewAlertShownUseCase
import com.cointrend.domain.features.security.GetAppLockEnabledFlowUseCase
import com.cointrend.domain.features.security.GetRelockTimeoutFlowUseCase
import com.cointrend.domain.features.security.GetVaultStateFlowUseCase
import com.cointrend.domain.features.security.IsAppLockEnabledUseCase
import com.cointrend.domain.features.security.LockVaultUseCase
import com.cointrend.domain.features.security.UnlockVaultUseCase
import com.cointrend.domain.features.security.VaultState
import com.cointrend.domain.features.settings.GetSettingsConfigurationFlowUseCase
import com.cointrend.domain.models.NumberFormatStyle
import com.cointrend.domain.models.RelockTimeout
import com.cointrend.domain.models.StartScreen
import com.cointrend.presentation.security.AppLockGuard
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
    private val setPlayStoreReviewAlertShownUseCase: SetPlayStoreReviewAlertShownUseCase,
    private val getSettingsConfigurationFlowUseCase: GetSettingsConfigurationFlowUseCase,
    getThemeModeFlowUseCase: GetThemeModeFlowUseCase,
    getPureBlackFlowUseCase: GetPureBlackFlowUseCase,
    getPureWhiteFlowUseCase: GetPureWhiteFlowUseCase,
    private val getNumberFormatFlowUseCase: GetNumberFormatFlowUseCase,
    private val getAutoRefreshFlowUseCase: GetAutoRefreshFlowUseCase,
    private val getAutoRefreshIntervalFlowUseCase: GetAutoRefreshIntervalFlowUseCase,
    private val getStartScreenFlowUseCase: GetStartScreenFlowUseCase,
    isAppLockEnabledUseCase: IsAppLockEnabledUseCase,
    getAppLockEnabledFlowUseCase: GetAppLockEnabledFlowUseCase,
    getVaultStateFlowUseCase: GetVaultStateFlowUseCase,
    getRelockTimeoutFlowUseCase: GetRelockTimeoutFlowUseCase,
    private val unlockVaultUseCase: UnlockVaultUseCase,
    private val lockVaultUseCase: LockVaultUseCase
) : ViewModel() {

    /** Read once at launch, so that the content is never shown before the lock screen. */
    private val isAppLockEnabledAtStart: Boolean = runBlocking { isAppLockEnabledUseCase() }

    val isAppLockEnabled: StateFlow<Boolean> = getAppLockEnabledFlowUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = isAppLockEnabledAtStart
        )

    val vaultState: StateFlow<VaultState> = getVaultStateFlowUseCase()

    private val relockTimeout: StateFlow<RelockTimeout> = getRelockTimeoutFlowUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = RelockTimeout.Minute1
        )

    /** Error of the last unlock attempt, shown on the lock screen. */
    var unlockError by mutableStateOf<String?>(null)
        private set

    private var backgroundedAtMillis: Long? = null

    /** Tab opened when the app starts, read once at launch. */
    val startScreen: StartScreen = runBlocking {
        getStartScreenFlowUseCase().firstOrNull() ?: StartScreen.Market
    }

    /** Current default tab, which may change in the settings while the app is open. */
    val currentStartScreen: StateFlow<StartScreen> = getStartScreenFlowUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = startScreen
        )

    /** Pure black dark theme for OLED screens. */
    val isPureBlack: StateFlow<Boolean> = getPureBlackFlowUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

    /** Pure white light theme for e-ink screens. */
    val isPureWhite: StateFlow<Boolean> = getPureWhiteFlowUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false
        )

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

            // Number format for the first prices shown
            AppFormatting.numberFormatStyle = getNumberFormatFlowUseCase().catch {
                Timber.e("Initial number format ERROR: $it")
            }.firstOrNull() ?: NumberFormatStyle.System
        }

        // Later changes from the settings
        viewModelScope.launch {
            getNumberFormatFlowUseCase().catch {
                Timber.e("getNumberFormatFlowUseCase ERROR: $it")
            }.collect { AppFormatting.numberFormatStyle = it }
        }

        viewModelScope.launch {
            getAutoRefreshFlowUseCase().catch {
                Timber.e("getAutoRefreshFlowUseCase ERROR: $it")
            }.collect { AutoRefreshState.isEnabled = it }
        }

        viewModelScope.launch {
            getAutoRefreshIntervalFlowUseCase().catch {
                Timber.e("getAutoRefreshIntervalFlowUseCase ERROR: $it")
            }.collect { AutoRefreshState.intervalMinutes = it.minutes }
        }
    }


    /** Called after a successful system authentication, or directly when the app lock is disabled. */
    fun onAuthenticated() {
        viewModelScope.launch {
            unlockVaultUseCase().onSuccess {
                unlockError = null
            }.onFailure {
                Timber.e("unlockVaultUseCase ERROR: $it")
                unlockError = "Couldn't unlock. Please try again."
            }
        }
    }

    fun onAuthenticationError(message: String) {
        unlockError = message
    }

    fun onAppBackgrounded() {
        // Going to a system screen opened by the app (prompt, file picker) doesn't count
        if (AppLockGuard.isSystemScreenOpen) return

        backgroundedAtMillis = SystemClock.elapsedRealtime()
    }

    /** Locks again if the app stayed in background for longer than the relock timeout. */
    fun onAppForegrounded() {
        AppLockGuard.onSystemScreenClosed()

        val backgroundedAt = backgroundedAtMillis ?: return
        backgroundedAtMillis = null

        val timeoutMillis = relockTimeout.value.seconds * 1000L
        if (SystemClock.elapsedRealtime() - backgroundedAt >= timeoutMillis) {
            lockVaultUseCase()
        }
    }

    /** Called when the user exits the app. */
    fun onExit() {
        lockVaultUseCase()
    }

    override fun onCleared() {
        // The activity is finishing: the holdings key is removed from memory
        lockVaultUseCase()
        super.onCleared()
    }

    fun init() {
        if (!isAppLockEnabledAtStart) {
            // Without app lock the holdings key is unlocked automatically
            onAuthenticated()
        }

        // The prompt to review the app on Google Play is disabled in this fork: it would ask to
        // review a package that is not published (com.cointrend.fork). shouldShowPlayStoreReviewAlert
        // stays false, so back on the main tabs always shows the exit confirmation.
    }

    fun onPlayStoreReviewAlertShown() {
        shouldShowPlayStoreReviewAlert = false

        viewModelScope.launch {
            setPlayStoreReviewAlertShownUseCase()
        }
    }

}
