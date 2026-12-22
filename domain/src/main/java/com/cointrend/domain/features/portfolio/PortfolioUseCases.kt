package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.commons.automaticmissingmarketdatarefresh.BaseAutomaticRefreshCoinIfMissingMarketDataFlowUseCase
import com.cointrend.domain.features.commons.automaticrefresh.BaseRefreshDataUseCase
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.portfolio.models.PortfolioRefreshParams
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.domain.models.Coin
import com.cointrend.domain.models.PORTFOLIO_MINUTES_REFRESH_PERIOD
import com.cointrend.domain.models.automaticRefreshMaxAgeMinutes
import javax.inject.Inject

/**
 * Single source of truth of the user's holdings, with automatic refresh of their market data.
 */
class GetPortfolioFlowUseCase @Inject constructor(
    portfolioRepository: PortfolioRepository,
    refreshPortfolioUseCase: RefreshPortfolioUseCase
) : BaseAutomaticRefreshCoinIfMissingMarketDataFlowUseCase<PortfolioData, Unit, PortfolioRefreshParams>(
    refreshDataUseCase = refreshPortfolioUseCase,
    repository = portfolioRepository,
    minutesRequiredToRefreshData = PORTFOLIO_MINUTES_REFRESH_PERIOD.toLong()
)

class RefreshPortfolioUseCase @Inject constructor(
    portfolioRepository: PortfolioRepository,
    private val settingsConfiguration: GlobalSettingsConfiguration
) : BaseRefreshDataUseCase<PortfolioData, Unit, PortfolioRefreshParams>(
    repository = portfolioRepository
) {

    override fun getRefreshParams(inputParams: Unit): PortfolioRefreshParams {
        return PortfolioRefreshParams(
            currency = settingsConfiguration.currency,
            timeRange = settingsConfiguration.defaultTimeRange,
            maxDataAgeMinutes = automaticRefreshMaxAgeMinutes(PORTFOLIO_MINUTES_REFRESH_PERIOD)
        )
    }

    override fun getForcedRefreshParams(inputParams: Unit): PortfolioRefreshParams {
        return getRefreshParams(inputParams).copy(maxDataAgeMinutes = null)
    }

}

/**
 * Saves (adds or replaces) the holding of a coin. The average buy price, if provided,
 * is stored in the currency currently selected in the settings.
 * An amount of zero keeps the coin in the portfolio as watched, without a buy price.
 */
class SaveHoldingUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository,
    private val settingsConfiguration: GlobalSettingsConfiguration
) {

    /**
     * @param note the note of the holding: null keeps the current one, an empty text removes it.
     */
    suspend operator fun invoke(
        coin: Coin,
        amount: Double,
        averageBuyPrice: Double?,
        note: String? = null
    ): Result<Unit> {
        if (amount < 0.0 || amount.isNaN()) {
            return Result.failure(IllegalArgumentException("The amount can't be negative"))
        }

        val validBuyPrice = averageBuyPrice?.takeIf { it >= 0.0 && amount > 0.0 }

        val newNote = if (note == null) {
            portfolioRepository.getHolding(coin.id).getOrNull()?.note
        } else {
            note.trim().take(MAX_NOTE_LENGTH).ifEmpty { null }
        }

        return portfolioRepository.saveHolding(
            holding = Holding(
                coin = coin,
                amount = amount,
                averageBuyPrice = validBuyPrice,
                buyPriceCurrency = validBuyPrice?.let { settingsConfiguration.currency },
                note = newNote
            )
        )
    }

    companion object {
        const val MAX_NOTE_LENGTH = 200
    }

}

class RemoveHoldingUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository
) {

    suspend operator fun invoke(coinId: String): Result<Unit> {
        return portfolioRepository.removeHolding(coinId = coinId)
    }

}

class GetHoldingUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository
) {

    suspend operator fun invoke(coinId: String): Result<Holding?> {
        return portfolioRepository.getHolding(coinId = coinId)
    }

}

/** Adds a coin to the portfolio as watched (amount zero), if it isn't already there. */
class WatchCoinUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository,
    private val saveHoldingUseCase: SaveHoldingUseCase
) {

    suspend operator fun invoke(coin: Coin): Result<Unit> {
        val existing = portfolioRepository.getHolding(coinId = coin.id).getOrElse { return Result.failure(it) }
        if (existing != null) return Result.success(Unit)

        return saveHoldingUseCase(coin = coin, amount = 0.0, averageBuyPrice = null)
    }

}

class ReorderHoldingsUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository
) {

    suspend operator fun invoke(coinIds: List<String>): Result<Unit> {
        return portfolioRepository.reorderHoldings(coinIds = coinIds)
    }

}
