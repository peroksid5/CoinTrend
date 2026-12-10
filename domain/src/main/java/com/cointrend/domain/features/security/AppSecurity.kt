package com.cointrend.domain.features.security

import com.cointrend.domain.models.RelockTimeout
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

/**
 * State of the encryption key protecting the portfolio holdings.
 */
enum class VaultState {
    /** The key is not available: the user must authenticate (only when the app lock is enabled). */
    Locked,
    Unlocked,
    /**
     * The key can no longer be recovered (e.g. the screen lock was removed or the data was
     * restored on another device). The holdings can only be reset or imported from a backup.
     */
    KeyLost
}

interface AppSecurityRepository {

    fun getVaultStateFlow(): StateFlow<VaultState>

    fun getAppLockEnabledFlow(): Flow<Boolean>

    suspend fun isAppLockEnabled(): Boolean

    /**
     * Makes the holdings key available. When the app lock is enabled it must be called right
     * after a successful system authentication.
     */
    suspend fun unlock(): Result<Unit>

    /** Removes the holdings key from memory. It has no effect when the app lock is disabled. */
    fun lock()

    /** Must be called right after a successful system authentication. */
    suspend fun setAppLockEnabled(enabled: Boolean): Result<Unit>

    fun getRelockTimeoutFlow(): Flow<RelockTimeout>

    suspend fun setRelockTimeout(timeout: RelockTimeout)

    /** Deletes all the holdings and creates a new key. The app lock is disabled. */
    suspend fun resetPortfolioVault(): Result<Unit>

}

class GetVaultStateFlowUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    operator fun invoke(): StateFlow<VaultState> = repository.getVaultStateFlow()
}

class GetAppLockEnabledFlowUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    operator fun invoke(): Flow<Boolean> = repository.getAppLockEnabledFlow()
}

class IsAppLockEnabledUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    suspend operator fun invoke(): Boolean = repository.isAppLockEnabled()
}

class UnlockVaultUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    suspend operator fun invoke(): Result<Unit> = repository.unlock()
}

class LockVaultUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    operator fun invoke() = repository.lock()
}

class SetAppLockEnabledUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    suspend operator fun invoke(enabled: Boolean): Result<Unit> = repository.setAppLockEnabled(enabled)
}

class ResetPortfolioVaultUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    suspend operator fun invoke(): Result<Unit> = repository.resetPortfolioVault()
}

class GetRelockTimeoutFlowUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    operator fun invoke(): Flow<RelockTimeout> = repository.getRelockTimeoutFlow()
}

class SetRelockTimeoutUseCase @Inject constructor(
    private val repository: AppSecurityRepository
) {
    suspend operator fun invoke(timeout: RelockTimeout) = repository.setRelockTimeout(timeout)
}
