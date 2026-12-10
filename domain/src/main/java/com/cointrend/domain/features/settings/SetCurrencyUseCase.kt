package com.cointrend.domain.features.settings

import com.cointrend.domain.features.marketdata.DeleteAllMarketDataUseCase
import com.cointrend.domain.models.Currency
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

/**
 * Changes the currency used for prices. Same behavior as [SetDefaultTimeRangeUseCase]:
 * the global settings are updated immediately and all market data is deleted so that
 * it is retrieved again in the new currency.
 */
class SetCurrencyUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val getSettingsConfigurationFlowUseCase: GetSettingsConfigurationFlowUseCase,
    private val deleteAllMarketDataUseCase: DeleteAllMarketDataUseCase
) {

    suspend operator fun invoke(currency: Currency): Result<Unit> {
        val result = settingsRepository.setCurrency(currency = currency)

        return if (result.isSuccess) {
            try {
                getSettingsConfigurationFlowUseCase().firstOrNull()
                deleteAllMarketDataUseCase()
                result
            } catch (e: Exception) {
                Result.failure(e)
            }
        } else result
    }

}
