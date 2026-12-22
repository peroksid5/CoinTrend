package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** The holding of a coin with its current price, null if the coin is not in the portfolio. */
class GetHoldingWithMarketDataUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository
) {

    suspend operator fun invoke(coinId: String): Result<HoldingWithMarketData?> {
        return Result.runCatching {
            portfolioRepository.getDataFlow(Unit).first().holdings.firstOrNull { it.coin.id == coinId }
        }
    }

}
