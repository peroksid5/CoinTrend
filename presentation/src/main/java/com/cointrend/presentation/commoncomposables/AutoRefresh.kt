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
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.ConcurrentHashMap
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
 * Timer of the auto refresh setting, used by the Market and Portfolio view models while their
 * screen is shown. While auto refresh is on and the app is visible, it checks every few seconds
 * how old the data is, and refreshes it once it is older than the interval chosen in the settings.
 *
 * Checking the age of the data, instead of counting from when the screen was opened, means that
 * switching tabs doesn't restart the countdown, and that a manual refresh counts too.
 */
class AutoRefreshTimer @Inject constructor(
    private val getAutoRefreshFlowUseCase: GetAutoRefreshFlowUseCase,
    private val getAutoRefreshIntervalFlowUseCase: GetAutoRefreshIntervalFlowUseCase
) {

    /**
     * Suspends until cancelled (when the screen is no longer shown).
     *
     * @param key the data refreshed, e.g. "market": failed attempts are remembered per key, so that
     * without connection the refresh is tried again only after the interval.
     * @param lastUpdate time of the oldest price shown (the "Last update" of the screen), null
     * while the data is loading.
     */
    suspend fun run(key: String, lastUpdate: () -> LocalDateTime?, onRefresh: () -> Unit) {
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
                Timber.d("Auto refresh of $key: ${minutes?.let { "every $it min" } ?: "off"}")
                if (minutes == null) return@collectLatest

                val intervalMillis = minutes * 60_000L

                // Cancelled by collectLatest when the setting or the visibility changes
                while (true) {
                    delay(CHECK_PERIOD_MILLIS)

                    val now = System.currentTimeMillis()
                    val lastUpdateMillis = lastUpdate()
                        ?.atZone(ZoneId.systemDefault())
                        ?.toInstant()
                        ?.toEpochMilli()
                        ?: continue
                    val lastActivity = maxOf(lastUpdateMillis, lastAttemptMillis[key] ?: 0L)

                    if (now - lastActivity >= intervalMillis) {
                        Timber.d("Auto refresh of $key: refreshing")
                        lastAttemptMillis[key] = now
                        onRefresh()
                    }
                }
            }
    }

    companion object {
        private const val CHECK_PERIOD_MILLIS = 10_000L

        /** Last automatic refresh started, per key; kept when the screen is closed. */
        private val lastAttemptMillis = ConcurrentHashMap<String, Long>()
    }
}
