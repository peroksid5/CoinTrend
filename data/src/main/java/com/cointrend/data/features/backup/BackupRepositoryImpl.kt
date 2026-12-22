package com.cointrend.data.features.backup

import android.os.Build
import com.cointrend.data.features.portfolio.local.HoldingsDao
import com.cointrend.data.features.settings.local.SettingsDao
import com.cointrend.data.mappers.RoomDataMapper
import com.cointrend.data.security.BackupCrypto
import com.cointrend.data.security.HoldingPayload
import com.cointrend.data.security.KeystoreHoldingsVault
import com.cointrend.data.security.VaultLockedException
import com.cointrend.domain.features.app.AppRepository
import com.cointrend.domain.features.backup.BackupRepository
import com.cointrend.domain.features.backup.BackupSummary
import com.cointrend.domain.features.backup.InvalidBackupFileException
import com.cointrend.domain.features.backup.WrongBackupPasswordException
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.domain.features.settings.models.SettingsConfiguration
import com.cointrend.domain.features.settings.models.toSettingsConfiguration
import com.cointrend.domain.models.Coin
import com.cointrend.domain.models.Currency
import com.cointrend.domain.models.Ordering
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.domain.models.AutoRefreshInterval
import com.cointrend.domain.models.NumberFormatStyle
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import com.cointrend.domain.models.TimeRange
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.LocalDateTime
import javax.inject.Inject

/**
 * Exports and imports settings and portfolio (including the watched coins) as a
 * password-encrypted JSON file. The app lock settings are not included as they depend on the device.
 * Backups made before favourites were merged into the portfolio are supported: their favourite
 * coins are imported as watched coins.
 */
class BackupRepositoryImpl @Inject constructor(
    private val settingsDao: SettingsDao,
    private val holdingsDao: HoldingsDao,
    private val vault: KeystoreHoldingsVault,
    private val appRepository: AppRepository,
    private val globalSettingsConfiguration: GlobalSettingsConfiguration,
    private val mapper: RoomDataMapper,
    private val dispatchers: DispatcherProvider
) : BackupRepository {

    override suspend fun exportBackup(password: CharArray): Result<ByteArray> = withContext(dispatchers.default) {
        Result.runCatching {
            val key = vault.dekFlow.value ?: throw VaultLockedException()

            val settings = globalSettingsConfiguration.toSettingsConfiguration()

            val settingsJson = JSONObject()
                .put("currency", settings.currency.name)
                .put("defaultTimeRange", settings.defaultTimeRange.name)
                .put("ordering", settings.ordering.name)
                .put("themeMode", appRepository.getThemeModeFlow().first().name)
                .put("startScreen", appRepository.getStartScreenFlow().first().name)
                .put("portfolioSort", appRepository.getPortfolioSortFlow().first().name)
                .put("pureBlack", appRepository.getPureBlackFlow().first())
                .put("pureWhite", appRepository.getPureWhiteFlow().first())
                .put("wallpaperColors", appRepository.getWallpaperColorsFlow().first())
                .put("numberFormat", appRepository.getNumberFormatFlow().first().name)
                .put("autoRefresh", appRepository.getAutoRefreshFlow().first())
                .put("autoRefreshInterval", appRepository.getAutoRefreshIntervalFlow().first().name)
                .put("hideValues", appRepository.getHideValuesFlow().first())
                // The backup file is encrypted with the backup password
                .put("coinGeckoApiKey", appRepository.getCoinGeckoApiKeyFlow().first())

            val holdingsJson = JSONArray()
            withContext(dispatchers.io) { holdingsDao.getAllHoldings() }.forEach { entity ->
                val payload = vault.decrypt(key, entity.holding.payload)?.let { HoldingPayload.decode(it) }
                    ?: throw IllegalStateException("The holding of ${entity.holding.name} cannot be decrypted")

                holdingsJson.put(
                    JSONObject()
                        .put("id", entity.holding.id)
                        .put("name", entity.holding.name)
                        .put("symbol", entity.holding.symbol)
                        .put("image", entity.holding.image)
                        .putOpt("rank", entity.holding.rank)
                        .put("amount", payload.amount)
                        .putOpt("averageBuyPrice", payload.averageBuyPrice)
                        .putOpt("buyPriceCurrency", payload.buyPriceCurrency)
                        .putOpt("note", payload.note)
                        .put("position", entity.holding.position)
                )
            }

            val backupJson = JSONObject()
                .put("format", FORMAT_NAME)
                .put("version", FORMAT_VERSION)
                .put("exportedAt", LocalDateTime.now().toString())
                .put("settings", settingsJson)
                .put("holdings", holdingsJson)

            BackupCrypto.encrypt(
                plaintext = backupJson.toString().toByteArray(Charsets.UTF_8),
                password = password,
                kdf = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    BackupCrypto.Kdf.PBKDF2_SHA256
                } else {
                    BackupCrypto.Kdf.PBKDF2_SHA1
                }
            )
        }
    }

    override suspend fun importBackup(data: ByteArray, password: CharArray): Result<BackupSummary> = withContext(dispatchers.default) {
        Result.runCatching {
            if (vault.dekFlow.value == null) throw VaultLockedException()

            val plaintext = try {
                BackupCrypto.decrypt(data, password)
            } catch (e: BackupCrypto.WrongPasswordException) {
                throw WrongBackupPasswordException()
            } catch (e: BackupCrypto.InvalidFormatException) {
                throw InvalidBackupFileException(e.message ?: "Invalid backup file.")
            } catch (e: java.security.NoSuchAlgorithmException) {
                throw InvalidBackupFileException("This backup can't be opened on this Android version.")
            }

            val backupJson = try {
                JSONObject(String(plaintext, Charsets.UTF_8))
            } catch (e: JSONException) {
                throw InvalidBackupFileException("The backup content is not valid.")
            }

            if (backupJson.optString("format") != FORMAT_NAME) {
                throw InvalidBackupFileException("This is not a CoinTrend backup file.")
            }

            // Everything is parsed before changing anything, so that an invalid file has no effect
            val holdings = parseHoldings(backupJson.optJSONArray("holdings"))

            // Older backups: favourite coins become watched coins, after the holdings
            val legacyFavourites = parseCoins(backupJson.optJSONArray("favourites"))
                .filter { coin -> holdings.none { it.coin.id == coin.id } }
                .map { coin -> Holding(coin = coin, amount = 0.0, averageBuyPrice = null, buyPriceCurrency = null) }

            val allHoldings = holdings + legacyFavourites
            val settingsJson = backupJson.optJSONObject("settings")

            val encryptedHoldings = allHoldings.mapIndexed { index, holding ->
                mapper.mapEncryptedHoldingEntity(
                    holding = holding,
                    encryptedPayload = vault.encrypt(mapper.mapHoldingPayload(holding).encode()),
                    position = index
                )
            }

            withContext(dispatchers.io) {
                holdingsDao.replaceAllHoldings(encryptedHoldings)

                if (settingsJson != null) {
                    importSettings(settingsJson)
                }
            }

            BackupSummary(
                holdingsCount = allHoldings.count { it.amount > 0.0 },
                watchedCount = allHoldings.count { it.amount <= 0.0 }
            )
        }
    }

    override suspend fun exportHoldingsCsv(): Result<ByteArray> = withContext(dispatchers.default) {
        Result.runCatching {
            HoldingsCsv.write(readAllHoldings()).toByteArray(Charsets.UTF_8)
        }
    }

    override suspend fun importHoldingsCsv(data: ByteArray): Result<BackupSummary> = withContext(dispatchers.default) {
        Result.runCatching {
            // Everything is parsed before changing anything, so that an invalid file has no effect
            val imported = HoldingsCsv.read(String(data, Charsets.UTF_8))
            val importedById = imported.associateBy { it.coin.id }

            val existing = readAllHoldings()
            val existingIds = existing.map { it.coin.id }.toSet()

            // Coins already in the portfolio keep their place and coin data (an image is added
            // if missing); new coins go at the end, in the order of the file
            val merged = existing.map { holding ->
                val update = importedById[holding.coin.id] ?: return@map holding
                holding.copy(
                    coin = if (holding.coin.image.isEmpty()) {
                        holding.coin.copy(image = update.coin.image)
                    } else {
                        holding.coin
                    },
                    amount = update.amount,
                    averageBuyPrice = update.averageBuyPrice,
                    buyPriceCurrency = update.buyPriceCurrency,
                    // A file without notes keeps the current ones
                    note = update.note ?: holding.note
                )
            } + imported.filter { it.coin.id !in existingIds }

            val encryptedHoldings = merged.mapIndexed { index, holding ->
                mapper.mapEncryptedHoldingEntity(
                    holding = holding,
                    encryptedPayload = vault.encrypt(mapper.mapHoldingPayload(holding).encode()),
                    position = index
                )
            }

            withContext(dispatchers.io) {
                holdingsDao.replaceAllHoldings(encryptedHoldings)
            }

            BackupSummary(
                holdingsCount = imported.count { it.amount > 0.0 },
                watchedCount = imported.count { it.amount <= 0.0 }
            )
        }
    }

    /** All holdings, decrypted, in the order of the portfolio. */
    private suspend fun readAllHoldings(): List<Holding> {
        val key = vault.dekFlow.value ?: throw VaultLockedException()

        return withContext(dispatchers.io) { holdingsDao.getAllHoldings() }.map { entity ->
            val payload = vault.decrypt(key, entity.holding.payload)?.let { HoldingPayload.decode(it) }
                ?: throw IllegalStateException("The holding of ${entity.holding.name} cannot be decrypted")
            mapper.mapHolding(entity.holding, payload)
        }
    }

    private suspend fun importSettings(settingsJson: JSONObject) {
        val current = globalSettingsConfiguration.toSettingsConfiguration()

        val settings = SettingsConfiguration(
            currency = settingsJson.optEnum(Currency.entries, "currency") ?: current.currency,
            ordering = settingsJson.optEnum(Ordering.entries, "ordering") ?: current.ordering,
            defaultTimeRange = settingsJson.optEnum(TimeRange.entries, "defaultTimeRange") ?: current.defaultTimeRange
        )
        settingsDao.insertSettingsConfiguration(settings = mapper.mapSettingsEntity(settings))

        settingsJson.optEnum(ThemeMode.entries, "themeMode")?.let { appRepository.setThemeMode(it) }
        settingsJson.optEnum(StartScreen.entries, "startScreen")?.let { appRepository.setStartScreen(it) }
        settingsJson.optEnum(NumberFormatStyle.entries, "numberFormat")?.let { appRepository.setNumberFormat(it) }
        settingsJson.optEnum(AutoRefreshInterval.entries, "autoRefreshInterval")?.let { appRepository.setAutoRefreshInterval(it) }
        if (settingsJson.has("autoRefresh")) {
            appRepository.setAutoRefresh(settingsJson.optBoolean("autoRefresh"))
        }
        if (settingsJson.has("hideValues")) {
            appRepository.setHideValues(settingsJson.optBoolean("hideValues"))
        }
        if (settingsJson.has("coinGeckoApiKey")) {
            appRepository.setCoinGeckoApiKey(settingsJson.optString("coinGeckoApiKey").trim())
        }
        settingsJson.optEnum(PortfolioSort.entries, "portfolioSort")?.let { appRepository.setPortfolioSort(it) }
        if (settingsJson.has("pureBlack")) {
            appRepository.setPureBlack(settingsJson.optBoolean("pureBlack"))
        }
        if (settingsJson.has("wallpaperColors")) {
            appRepository.setWallpaperColors(settingsJson.optBoolean("wallpaperColors"))
        }
        if (settingsJson.has("pureWhite")) {
            appRepository.setPureWhite(settingsJson.optBoolean("pureWhite"))
        }
    }

    private fun parseCoins(array: JSONArray?): List<Coin> {
        if (array == null) return emptyList()

        return (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            Coin(
                id = item.getRequiredString("id"),
                name = item.getRequiredString("name"),
                symbol = item.getRequiredString("symbol"),
                image = item.optString("image"),
                rank = item.optIntOrNull("rank")
            )
        }
    }

    private fun parseHoldings(array: JSONArray?): List<Holding> {
        if (array == null) return emptyList()

        val holdingsWithPosition = (0 until array.length()).map { index ->
            val item = array.getJSONObject(index)
            val amount = item.optDouble("amount")
            if (amount.isNaN() || amount < 0.0) {
                throw InvalidBackupFileException("Invalid amount in the backup.")
            }

            val position = item.optIntOrNull("position") ?: index

            Holding(
                coin = Coin(
                    id = item.getRequiredString("id"),
                    name = item.getRequiredString("name"),
                    symbol = item.getRequiredString("symbol"),
                    image = item.optString("image"),
                    rank = item.optIntOrNull("rank")
                ),
                amount = amount,
                averageBuyPrice = item.optDouble("averageBuyPrice").takeIf { !it.isNaN() && it >= 0.0 },
                buyPriceCurrency = item.optEnum(Currency.entries, "buyPriceCurrency"),
                note = item.optString("note").takeIf { item.has("note") && it.isNotBlank() }
            ) to position
        }

        // Keeps the custom order of the backup
        return holdingsWithPosition.sortedBy { it.second }.map { it.first }
    }

    private fun JSONObject.getRequiredString(name: String): String {
        val value = optString(name)
        if (value.isEmpty()) throw InvalidBackupFileException("Missing '$name' in the backup.")
        return value
    }

    private fun JSONObject.optIntOrNull(name: String): Int? {
        return if (has(name) && !isNull(name)) optInt(name) else null
    }

    private fun <T : Enum<T>> JSONObject.optEnum(entries: List<T>, name: String): T? {
        val value = optString(name)
        return entries.firstOrNull { it.name == value }
    }

    companion object {
        private const val FORMAT_NAME = "cointrend-backup"
        private const val FORMAT_VERSION = 1
    }

}
