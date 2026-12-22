package com.cointrend.domain.features.app

import com.cointrend.domain.models.AutoRefreshInterval
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetCoinGeckoApiKeyFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {
    operator fun invoke(): Flow<String> = repository.getCoinGeckoApiKeyFlow()
}

class SetCoinGeckoApiKeyUseCase @Inject constructor(
    private val repository: AppRepository
) {
    /** An empty key removes it. */
    suspend operator fun invoke(apiKey: String) = repository.setCoinGeckoApiKey(apiKey.trim())
}

class GetAutoRefreshFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {
    operator fun invoke(): Flow<Boolean> = repository.getAutoRefreshFlow()
}

class SetAutoRefreshUseCase @Inject constructor(
    private val repository: AppRepository
) {
    suspend operator fun invoke(enabled: Boolean) = repository.setAutoRefresh(enabled)
}

class GetAutoRefreshIntervalFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {
    operator fun invoke(): Flow<AutoRefreshInterval> = repository.getAutoRefreshIntervalFlow()
}

class SetAutoRefreshIntervalUseCase @Inject constructor(
    private val repository: AppRepository
) {
    suspend operator fun invoke(interval: AutoRefreshInterval) = repository.setAutoRefreshInterval(interval)
}

class GetHideValuesFlowUseCase @Inject constructor(
    private val repository: AppRepository
) {
    operator fun invoke(): Flow<Boolean> = repository.getHideValuesFlow()
}

class SetHideValuesUseCase @Inject constructor(
    private val repository: AppRepository
) {
    suspend operator fun invoke(hidden: Boolean) = repository.setHideValues(hidden)
}
