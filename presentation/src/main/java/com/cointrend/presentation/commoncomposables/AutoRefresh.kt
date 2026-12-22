package com.cointrend.presentation.commoncomposables

import com.cointrend.domain.features.app.GetAutoRefreshFlowUseCase
import com.cointrend.domain.features.app.GetAutoRefreshIntervalFlowUseCase
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import timber.log.Timber
import javax.inject.Inject

/** Whether the app is on screen. Updated by MainActivity in onStart and onStop. */
object AppVisibility {
    private val visible = MutableStateFlow(false)
    val isVisible: StateFlow<Boolean> = visible.asStateFlow()

    fun onVisibilityChanged(isVisible: Boolean) {
        visible.value = isVisible
    }
}

/**
 * Timer of the auto refresh setting: while auto refresh is on and the app is visible, calls the
 * refresh every few minutes, as chosen in the settings. Used by the Market and Portfolio view
 * models while their screen is shown.
 */
class AutoRefreshTimer @Inject constructor(
    private val getAutoRefreshFlowUseCase: GetAutoRefreshFlowUseCase,
    private val getAutoRefreshIntervalFlowUseCase: GetAutoRefreshIntervalFlowUseCase
) {

    /** Suspends until cancelled (when the screen is no longer shown). */
    suspend fun run(onRefresh: () -> Unit) {
        combine(
            getAutoRefreshFlowUseCase(),
            getAutoRefreshIntervalFlowUseCase(),
            AppVisibility.isVisible
        ) { isEnabled, interval, isVisible ->
            // Null: no automatic refresh
            if (isEnabled && isVisible) interval.minutes else null
        }
            .distinctUntilChanged()
            .catch { Timber.e("Auto refresh settings ERROR: $it") }
            .collectLatest { minutes ->
                Timber.d("Auto refresh: ${minutes?.let { "every $it min" } ?: "off"}")
                if (minutes == null) return@collectLatest

                // Cancelled by collectLatest when the setting or the visibility changes
                while (true) {
                    delay(minutes * 60_000L)
                    Timber.d("Auto refresh: refreshing")
                    onRefresh()
                }
            }
    }
}
