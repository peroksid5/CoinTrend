package com.cointrend.presentation.commoncomposables

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

/**
 * Auto refresh setting and app visibility. Updated by MainViewModel (setting) and MainActivity
 * (visibility); read by [AutoRefreshEffect].
 */
object AutoRefreshState {
    var isEnabled by mutableStateOf(false)
    var intervalMinutes by mutableIntStateOf(5)

    /** False while the app is in background, so no data is downloaded then. */
    var isAppVisible by mutableStateOf(false)
}

/**
 * Calls [onRefresh] every few minutes, as chosen in the settings, while auto refresh is on,
 * the app is visible and the screen using it is shown.
 */
@Composable
fun AutoRefreshEffect(onRefresh: () -> Unit) {
    val currentOnRefresh by rememberUpdatedState(onRefresh)
    val isActive = AutoRefreshState.isEnabled && AutoRefreshState.isAppVisible
    val intervalMinutes = AutoRefreshState.intervalMinutes

    if (isActive) {
        LaunchedEffect(intervalMinutes) {
            while (true) {
                delay(intervalMinutes * 60_000L)
                currentOnRefresh()
            }
        }
    }
}
