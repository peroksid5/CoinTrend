package com.cointrend.domain.features.commons.automaticrefresh

import com.cointrend.domain.features.commons.automaticrefresh.models.BaseDataWithLastUpdateDate

/**
 * This UseCase refreshes manually features' data. The Result is of Unit type as
 * data can be only retrieved from the single source of truth provided by the
 * [BaseAutomaticRefreshDataFlowUseCase].
 */
abstract class BaseRefreshDataUseCase<OutputData : BaseDataWithLastUpdateDate, InputParams, RefreshParams>(
    private val repository: BaseAutomaticRefreshDataFlowRepository<OutputData, InputParams, RefreshParams>
) {

    protected abstract fun getRefreshParams(inputParams: InputParams): RefreshParams

    /**
     * Params used when the user explicitly asks for a refresh (e.g. pull to refresh).
     * By default they are the same as the automatic refresh ones.
     */
    protected open fun getForcedRefreshParams(inputParams: InputParams): RefreshParams {
        return getRefreshParams(inputParams)
    }

    /** Automatic refresh: subclasses may limit it to the data that is actually outdated. */
    suspend operator fun invoke(inputParams: InputParams): Result<Unit> {
        return repository.refreshData(params = getRefreshParams(inputParams))
    }

    /** Refresh explicitly requested by the user: all data is refreshed. */
    suspend fun forceRefresh(inputParams: InputParams): Result<Unit> {
        return repository.refreshData(params = getForcedRefreshParams(inputParams))
    }

}