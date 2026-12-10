package com.cointrend.presentation.security

import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Shows the system authentication prompt: biometrics or the screen lock PIN, pattern or password.
 */
object AppLockPrompt {

    /**
     * Strong biometrics are required on Android 11+ to match the Keystore key protecting the
     * holdings. Before Android 11 the combination of strong biometrics and screen lock is not
     * supported by the prompt, and the Keystore key accepts any authentication.
     */
    private fun allowedAuthenticators(): Int {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        } else {
            BIOMETRIC_WEAK or DEVICE_CREDENTIAL
        }
    }

    /** True if a screen lock (PIN, pattern or password) is set, required by the app lock. */
    fun isDeviceSecure(context: Context): Boolean {
        val keyguardManager = context.getSystemService(KeyguardManager::class.java)
        return keyguardManager?.isDeviceSecure == true
    }

    fun show(
        activity: FragmentActivity,
        title: String,
        subtitle: String? = null,
        onSuccess: () -> Unit,
        onError: (message: String) -> Unit
    ) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    AppLockGuard.onSystemScreenClosed()
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    AppLockGuard.onSystemScreenClosed()
                    onError(errString.toString())
                }
            }
        )

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .apply { if (subtitle != null) setSubtitle(subtitle) }
            .setAllowedAuthenticators(allowedAuthenticators())
            .build()

        // The screen lock prompt may be a separate screen that puts the app in background
        AppLockGuard.onSystemScreenOpening()
        prompt.authenticate(promptInfo)
    }

}

fun Context.findFragmentActivity(): FragmentActivity? {
    var context: Context? = this
    while (context != null) {
        if (context is FragmentActivity) return context
        context = (context as? ContextWrapper)?.baseContext
    }
    return null
}
