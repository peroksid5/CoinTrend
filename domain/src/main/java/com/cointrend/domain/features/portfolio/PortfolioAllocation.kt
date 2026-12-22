package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.portfolio.models.HoldingWithMarketData
import kotlinx.coroutines.flow.first
import javax.inject.Inject

/** Share of a coin in the value of the portfolio. */
data class AllocationSlice(
    /** Null for the slice grouping the smallest holdings ("Other"). */
    val coinId: String?,
    val name: String,
    val symbol: String,
    val value: Double,
    /** From 0 to 100. */
    val percentage: Double
)

/**
 * Splits the value of the portfolio by coin, from the largest to the smallest. Watched coins and
 * coins without price are left out. Beyond [maxSlices] - 1 coins, the smallest are grouped in a
 * single "Other" slice.
 */
fun computeAllocation(holdings: List<HoldingWithMarketData>, maxSlices: Int = 8): List<AllocationSlice> {
    val valued = holdings
        .mapNotNull { holding -> holding.currentValue?.takeIf { it > 0.0 }?.let { holding to it } }
        .sortedByDescending { it.second }

    val total = valued.sumOf { it.second }
    if (total <= 0.0) return emptyList()

    val slices = valued.map { (holding, value) ->
        AllocationSlice(
            coinId = holding.coin.id,
            name = holding.coin.name,
            symbol = holding.coin.symbol.uppercase(),
            value = value,
            percentage = value / total * 100
        )
    }

    if (slices.size <= maxSlices) return slices

    val kept = slices.take(maxSlices - 1)
    val others = slices.drop(maxSlices - 1)
    val othersValue = others.sumOf { it.value }

    return kept + AllocationSlice(
        coinId = null,
        name = "Other (${others.size} coins)",
        symbol = "",
        value = othersValue,
        percentage = othersValue / total * 100
    )
}

class GetPortfolioAllocationUseCase @Inject constructor(
    private val portfolioRepository: PortfolioRepository
) {

    suspend operator fun invoke(): Result<List<AllocationSlice>> {
        return Result.runCatching {
            computeAllocation(portfolioRepository.getDataFlow(Unit).first().holdings)
        }
    }

}
