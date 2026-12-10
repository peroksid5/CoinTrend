package com.cointrend.domain.features.portfolio

import com.cointrend.domain.features.commons.automaticrefresh.BaseAutomaticRefreshDataFlowRepository
import com.cointrend.domain.features.portfolio.models.Holding
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.portfolio.models.PortfolioRefreshParams
import kotlinx.coroutines.flow.Flow

interface PortfolioRepository :
    BaseAutomaticRefreshDataFlowRepository<PortfolioData, Unit, PortfolioRefreshParams> {

    override fun getDataFlow(inputParams: Unit): Flow<PortfolioData>
    override suspend fun refreshData(params: PortfolioRefreshParams): Result<Unit>
    suspend fun saveHolding(holding: Holding): Result<Unit>
    suspend fun removeHolding(coinId: String): Result<Unit>
    suspend fun getHolding(coinId: String): Result<Holding?>
    /** Saves the custom order of the portfolio: [coinIds] from first to last. */
    suspend fun reorderHoldings(coinIds: List<String>): Result<Unit>

}
