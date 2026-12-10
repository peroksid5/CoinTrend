package com.cointrend.domain.features.app

import com.cointrend.domain.models.PortfolioSort
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetPortfolioSortFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {
    operator fun invoke(): Flow<PortfolioSort> = repository.getPortfolioSortFlow()
}

class SetPortfolioSortUseCase @Inject constructor(
    private val repository: AppRepository
) {
    suspend operator fun invoke(sort: PortfolioSort) = repository.setPortfolioSort(sort)
}
