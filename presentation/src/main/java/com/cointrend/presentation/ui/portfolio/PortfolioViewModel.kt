package com.cointrend.presentation.ui.portfolio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.portfolio.GetPortfolioFlowUseCase
import com.cointrend.domain.features.portfolio.RefreshPortfolioUseCase
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.security.GetVaultStateFlowUseCase
import com.cointrend.domain.features.security.ResetPortfolioVaultUseCase
import com.cointrend.domain.features.security.VaultState
import com.cointrend.presentation.mappers.UiMapper
import com.cointrend.presentation.models.CoinsListUiState
import com.cointrend.presentation.models.PortfolioState
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.haan.resultat.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class PortfolioViewModel @Inject constructor(
    private val getPortfolioFlowUseCase: GetPortfolioFlowUseCase,
    private val refreshPortfolioUseCase: RefreshPortfolioUseCase,
    getVaultStateFlowUseCase: GetVaultStateFlowUseCase,
    private val resetPortfolioVaultUseCase: ResetPortfolioVaultUseCase,
    private val mapper: UiMapper
) : ViewModel() {

    var state by mutableStateOf(
        PortfolioState(
            summary = null,
            holdings = persistentListOf(),
            lastUpdateDate = "",
            state = CoinsListUiState.Idle,
            isKeyLost = false
        )
    )
    private set

    private var portfolioFlowJob: Job? = null

    init {
        getVaultStateFlowUseCase()
            .onEach { state = state.copy(isKeyLost = it == VaultState.KeyLost) }
            .launchIn(viewModelScope)
    }

    fun onResetPortfolioClick() {
        viewModelScope.launch {
            resetPortfolioVaultUseCase().onFailure {
                Timber.e("resetPortfolioVaultUseCase ERROR: $it")
            }
        }
    }
    private val isPortfolioFlowInterrupted: Boolean get() {
        return portfolioFlowJob == null
    }


    fun init() {
        Timber.d("init()")
        initPortfolioFlowCollection()
    }

    fun onDispose() {
        Timber.d("onDispose()")
        cancelPortfolioFlowCollection()
    }

    private fun initPortfolioFlowCollection() {
        cancelPortfolioFlowCollection()

        // Single source of truth of the holdings list
        portfolioFlowJob = getPortfolioFlowUseCase(Unit)
            .onEach {
                handleGetPortfolioState(it)
            }.catch {
                handleGetPortfolioState(Resultat.failure(it))

                // After this catch the flow is interrupted and it must be collected
                // again to obtain new data. The refreshPortfolio() method handles this situation.
                cancelPortfolioFlowCollection()
            }.launchIn(viewModelScope)
    }

    private fun cancelPortfolioFlowCollection() {
        portfolioFlowJob?.cancel()
        portfolioFlowJob = null
    }

    private fun refreshPortfolio() {
        if (state.state is CoinsListUiState.Refreshing) {
            return
        }

        if (isPortfolioFlowInterrupted) {
            initPortfolioFlowCollection()
        } else {
            flow {
                emit(Resultat.loading())
                emit(refreshPortfolioUseCase.forceRefresh(Unit).toResultat())
            }.onEach {
                handleRefreshPortfolioState(it)
            }.launchIn(viewModelScope)
        }
    }

    private fun handleGetPortfolioState(result: Resultat<PortfolioData>) {
        result.onSuccess {
            val uiData = mapper.mapPortfolioUiData(it)

            state = state.copy(
                summary = uiData.summary,
                holdings = uiData.holdings,
                lastUpdateDate = if (uiData.holdings.isEmpty()) "" else uiData.lastUpdate,
                state = CoinsListUiState.Idle
            )
        }.onFailure {
            state = state.copy(
                state = CoinsListUiState.Error(message = mapper.mapErrorToUiMessage(it))
            )
        }.onLoading {
            state = state.copy(
                state = CoinsListUiState.Refreshing(isAutomaticRefresh = true)
            )
        }
    }

    private fun handleRefreshPortfolioState(result: Resultat<Unit>) {
        result.onSuccess {
            state = state.copy(state = CoinsListUiState.Idle)
        }.onFailure {
            state = state.copy(
                state = CoinsListUiState.Error(message = mapper.mapErrorToUiMessage(it))
            )
        }.onLoading {
            state = state.copy(
                state = CoinsListUiState.Refreshing(isAutomaticRefresh = false)
            )
        }
    }

    fun onRetryClick() {
        refreshPortfolio()
    }

    fun onSwipeRefresh() {
        refreshPortfolio()
    }

}
