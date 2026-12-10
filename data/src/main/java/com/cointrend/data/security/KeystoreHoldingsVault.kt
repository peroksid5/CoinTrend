package com.cointrend.data.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.security.keystore.UserNotAuthenticatedException
import android.util.Base64
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.cointrend.data.features.portfolio.local.HoldingsDao
import com.cointrend.domain.features.security.AppSecurityRepository
import com.cointrend.domain.features.security.VaultState
import com.cointrend.domain.models.RelockTimeout
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import javax.inject.Inject
import javax.inject.Singleton

class VaultLockedException : IllegalStateException("The portfolio is locked")

/**
 * Keeps the key that encrypts the holdings (the data encryption key, DEK).
 *
 * The DEK is a random AES key stored in the preferences only in wrapped (encrypted) form.
 * It is wrapped with a key of the Android Keystore that never leaves the secure hardware:
 * - when the app lock is enabled, the Keystore key can only be used for a few seconds after
 *   the user authenticates with biometrics or the screen lock, so the holdings can't be
 *   decrypted without authentication;
 * - when the app lock is disabled, a Keystore key without authentication is used, so the
 *   holdings are still encrypted at rest but unlocked automatically.
 *
 * While unlocked the DEK is kept in memory only, and it is removed by [lock].
 */
@Singleton
class KeystoreHoldingsVault @Inject constructor(
    private val preferencesDataStore: DataStore<Preferences>,
    private val holdingsDao: HoldingsDao,
    private val dispatchers: DispatcherProvider
) : AppSecurityRepository {

    private val wrappedDekKey = stringPreferencesKey("HOLDINGS_WRAPPED_DEK")
    private val appLockEnabledKey = booleanPreferencesKey("APP_LOCK_ENABLED")
    private val relockTimeoutKey = stringPreferencesKey("APP_RELOCK_TIMEOUT")

    private val mutex = Mutex()

    private val dek = MutableStateFlow<SecretKey?>(null)
    private val vaultState = MutableStateFlow(VaultState.Locked)

    @Volatile
    private var isAppLockEnabledCache = false

    /** The holdings key, null while locked. */
    val dekFlow: StateFlow<SecretKey?> = dek.asStateFlow()


    override fun getVaultStateFlow(): StateFlow<VaultState> = vaultState.asStateFlow()

    override fun getAppLockEnabledFlow(): Flow<Boolean> {
        return preferencesDataStore.data
            .map { it[appLockEnabledKey] ?: false }
            .catch {
                Timber.e("getAppLockEnabledFlow ERROR: $it")
                emit(false)
            }
            .distinctUntilChanged()
    }

    override suspend fun isAppLockEnabled(): Boolean {
        return getAppLockEnabledFlow().first().also { isAppLockEnabledCache = it }
    }

    override fun getRelockTimeoutFlow(): Flow<RelockTimeout> {
        return preferencesDataStore.data
            .map { preferences ->
                RelockTimeout.entries.firstOrNull { it.name == preferences[relockTimeoutKey] } ?: DEFAULT_RELOCK_TIMEOUT
            }
            .catch {
                Timber.e("getRelockTimeoutFlow ERROR: $it")
                emit(DEFAULT_RELOCK_TIMEOUT)
            }
            .distinctUntilChanged()
    }

    override suspend fun setRelockTimeout(timeout: RelockTimeout) {
        preferencesDataStore.edit { it[relockTimeoutKey] = timeout.name }
    }

    override suspend fun unlock(): Result<Unit> = withContext(dispatchers.io) {
        mutex.withLock {
            Result.runCatching {
                if (dek.value != null) return@runCatching

                val preferences = preferencesDataStore.data.first()
                val isLockEnabled = preferences[appLockEnabledKey] ?: false
                isAppLockEnabledCache = isLockEnabled
                val wrappedDek = preferences[wrappedDekKey]

                if (wrappedDek == null) {
                    // First use (or after a reset): creates a new key
                    val newDek = AesGcm.generateKey()
                    val wrapped = wrapDek(newDek, requireAuth = isLockEnabled)
                    preferencesDataStore.edit { it[wrappedDekKey] = wrapped }
                    setUnlocked(newDek)
                } else {
                    try {
                        setUnlocked(unwrapDek(wrappedDek, requireAuth = isLockEnabled))
                    } catch (e: UserNotAuthenticatedException) {
                        // The authentication expired: the user must authenticate again
                        Timber.e("unlock: user not authenticated: $e")
                        throw e
                    } catch (e: Exception) {
                        // Invalidated or missing Keystore key, or corrupted data: the key can't be recovered
                        Timber.e("unlock: holdings key lost: $e")
                        vaultState.value = VaultState.KeyLost
                        throw e
                    }
                }
            }
        }
    }

    override fun lock() {
        if (isAppLockEnabledCache) {
            dek.value = null
            if (vaultState.value == VaultState.Unlocked) {
                vaultState.value = VaultState.Locked
            }
        }
    }

    override suspend fun setAppLockEnabled(enabled: Boolean): Result<Unit> = withContext(dispatchers.io) {
        mutex.withLock {
            Result.runCatching {
                val currentDek = dek.value ?: throw VaultLockedException()

                // Wraps the same DEK with the other Keystore key: the holdings don't need to be re-encrypted
                val wrapped = wrapDek(currentDek, requireAuth = enabled)

                preferencesDataStore.edit {
                    it[wrappedDekKey] = wrapped
                    it[appLockEnabledKey] = enabled
                }
                isAppLockEnabledCache = enabled

                deleteKeystoreKey(alias = if (enabled) ALIAS_NO_AUTH else ALIAS_AUTH)
            }
        }
    }

    override suspend fun resetPortfolioVault(): Result<Unit> = withContext(dispatchers.io) {
        mutex.withLock {
            Result.runCatching {
                holdingsDao.deleteAllHoldings()

                deleteKeystoreKey(ALIAS_AUTH)
                deleteKeystoreKey(ALIAS_NO_AUTH)

                // The app lock is disabled because the new key can't be bound to an
                // authentication that may have expired. It can be enabled again in the settings.
                val newDek = AesGcm.generateKey()
                val wrapped = wrapDek(newDek, requireAuth = false)

                preferencesDataStore.edit {
                    it[wrappedDekKey] = wrapped
                    it[appLockEnabledKey] = false
                }
                isAppLockEnabledCache = false

                setUnlocked(newDek)
            }
        }
    }

    /** Encrypts a holding payload with the holdings key. Throws [VaultLockedException] if locked. */
    fun encrypt(plaintext: String): String {
        val key = dek.value ?: throw VaultLockedException()
        return Base64.encodeToString(AesGcm.encrypt(key, plaintext.toByteArray(Charsets.UTF_8)), Base64.NO_WRAP)
    }

    /** Decrypts a holding payload with the given key. Returns null if it can't be decrypted. */
    fun decrypt(key: SecretKey, encrypted: String): String? {
        return try {
            val bytes = Base64.decode(encrypted, Base64.NO_WRAP)
            String(AesGcm.decrypt(key, bytes), Charsets.UTF_8)
        } catch (e: Exception) {
            Timber.e("Holding decryption ERROR: $e")
            null
        }
    }


    private fun setUnlocked(key: SecretKey) {
        dek.value = key
        vaultState.value = VaultState.Unlocked
    }

    private fun wrapDek(dek: SecretKey, requireAuth: Boolean): String {
        val wrappingKey = getOrCreateKeystoreKey(requireAuth)
        val cipher = Cipher.getInstance(KEYSTORE_TRANSFORMATION)
        // The Keystore generates the IV
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey)
        val encrypted = cipher.iv + cipher.doFinal(dek.encoded)
        return Base64.encodeToString(encrypted, Base64.NO_WRAP)
    }

    private fun unwrapDek(wrappedDek: String, requireAuth: Boolean): SecretKey {
        val alias = if (requireAuth) ALIAS_AUTH else ALIAS_NO_AUTH
        val wrappingKey = getKeystore().getKey(alias, null) as? SecretKey
            ?: throw IllegalStateException("Keystore key $alias not found")

        val data = Base64.decode(wrappedDek, Base64.NO_WRAP)
        val cipher = Cipher.getInstance(KEYSTORE_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey, GCMParameterSpec(TAG_SIZE_BITS, data, 0, IV_SIZE))
        val dekBytes = cipher.doFinal(data, IV_SIZE, data.size - IV_SIZE)

        return SecretKeySpec(dekBytes, "AES")
    }

    private fun getOrCreateKeystoreKey(requireAuth: Boolean): SecretKey {
        val alias = if (requireAuth) ALIAS_AUTH else ALIAS_NO_AUTH
        (getKeystore().getKey(alias, null) as? SecretKey)?.let { return it }

        val builder = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)

        if (requireAuth) {
            // Requires a secure screen lock, otherwise the key generation fails
            builder.setUserAuthenticationRequired(true)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                builder.setUserAuthenticationParameters(
                    AUTH_VALIDITY_SECONDS,
                    KeyProperties.AUTH_BIOMETRIC_STRONG or KeyProperties.AUTH_DEVICE_CREDENTIAL
                )
            } else {
                setLegacyAuthenticationValidity(builder)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                // Adding a fingerprint doesn't make the holdings unrecoverable
                builder.setInvalidatedByBiometricEnrollment(false)
            }
        }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        keyGenerator.init(builder.build())
        return keyGenerator.generateKey()
    }

    @Suppress("DEPRECATION")
    private fun setLegacyAuthenticationValidity(builder: KeyGenParameterSpec.Builder) {
        builder.setUserAuthenticationValidityDurationSeconds(AUTH_VALIDITY_SECONDS)
    }

    private fun deleteKeystoreKey(alias: String) {
        try {
            val keyStore = getKeystore()
            if (keyStore.containsAlias(alias)) {
                keyStore.deleteEntry(alias)
            }
        } catch (e: Exception) {
            Timber.e("deleteKeystoreKey($alias) ERROR: $e")
        }
    }

    private fun getKeystore(): KeyStore {
        return KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEYSTORE_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val ALIAS_AUTH = "cointrend_holdings_wrapping_key_auth"
        private const val ALIAS_NO_AUTH = "cointrend_holdings_wrapping_key"
        private const val AUTH_VALIDITY_SECONDS = 30
        private const val IV_SIZE = 12
        private const val TAG_SIZE_BITS = 128
        private val DEFAULT_RELOCK_TIMEOUT = RelockTimeout.Minute1
    }

}
