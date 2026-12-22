package com.cointrend.domain.features.backup

import com.cointrend.domain.features.marketdata.DeleteAllMarketDataUseCase
import com.cointrend.domain.features.settings.GetSettingsConfigurationFlowUseCase
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

data class BackupSummary(
    /** Coins owned (amount greater than zero). */
    val holdingsCount: Int,
    /** Coins in the portfolio with amount zero. */
    val watchedCount: Int
)

interface BackupRepository {

    /** Returns the password-encrypted backup of settings and portfolio. */
    suspend fun exportBackup(password: CharArray): Result<ByteArray>

    /** Replaces settings and portfolio with the content of the backup. */
    suspend fun importBackup(data: ByteArray, password: CharArray): Result<BackupSummary>

    /** Returns the portfolio, including watched coins, as CSV (not encrypted). */
    suspend fun exportHoldingsCsv(): Result<ByteArray>

    /**
     * Adds the coins of a CSV file to the portfolio. Coins already in the portfolio get the
     * amount and buy price of the file; the others are added at the end.
     */
    suspend fun importHoldingsCsv(data: ByteArray): Result<BackupSummary>

}

class WrongBackupPasswordException : Exception("The password is wrong or the file is damaged.")

class InvalidBackupFileException(message: String) : Exception(message)

class ExportBackupUseCase @Inject constructor(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(password: CharArray): Result<ByteArray> = repository.exportBackup(password)
}

class ImportBackupUseCase @Inject constructor(
    private val repository: BackupRepository,
    private val getSettingsConfigurationFlowUseCase: GetSettingsConfigurationFlowUseCase,
    private val deleteAllMarketDataUseCase: DeleteAllMarketDataUseCase
) {

    suspend operator fun invoke(data: ByteArray, password: CharArray): Result<BackupSummary> {
        val result = repository.importBackup(data, password)

        if (result.isSuccess) {
            // As when changing settings: the global settings are updated immediately and
            // the market data is retrieved again with the imported currency and period.
            try {
                getSettingsConfigurationFlowUseCase().firstOrNull()
                deleteAllMarketDataUseCase()
            } catch (e: Exception) {
                return Result.failure(e)
            }
        }

        return result
    }

}

class ExportHoldingsCsvUseCase @Inject constructor(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(): Result<ByteArray> = repository.exportHoldingsCsv()
}

class ImportHoldingsCsvUseCase @Inject constructor(
    private val repository: BackupRepository
) {
    suspend operator fun invoke(data: ByteArray): Result<BackupSummary> = repository.importHoldingsCsv(data)
}
