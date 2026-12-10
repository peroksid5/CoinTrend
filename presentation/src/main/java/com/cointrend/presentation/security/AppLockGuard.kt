package com.cointrend.presentation.security

/**
 * Marks the moments when the app leaves the foreground on purpose to show a system screen
 * (authentication prompt, file picker), so that coming back doesn't lock the app again.
 * This matters with the "Immediately" relock timeout.
 */
object AppLockGuard {

    @Volatile
    var isSystemScreenOpen: Boolean = false
        private set

    fun onSystemScreenOpening() {
        isSystemScreenOpen = true
    }

    fun onSystemScreenClosed() {
        isSystemScreenOpen = false
    }

}
