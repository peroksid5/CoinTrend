package com.cointrend.presentation.ui.portfolio

import com.cointrend.presentation.commoncomposables.AutoRefreshTimer
import com.cointrend.domain.features.app.SetHideValuesUseCase
import com.cointrend.domain.features.app.GetHideValuesFlowUseCase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.app.GetPortfolioSortFlowUseCase
import com.cointrend.domain.features.app.SetPortfolioSortUseCase
import com.cointrend.domain.features.portfolio.GetPortfolioFlowUseCase
import com.cointrend.domain.features.portfolio.ReorderHoldingsUseCase
import com.cointrend.domain.features.portfolio.RefreshPortfolioUseCase
import com.cointrend.domain.features.portfolio.models.PortfolioData
import com.cointrend.domain.features.security.GetVaultStateFlowUseCase
import com.cointrend.domain.features.security.ResetPortfolioVaultUseCase
import com.cointrend.domain.features.security.VaultState
import com.cointrend.domain.models.PortfolioSort
import com.cointrend.presentation.mappers.UiMapper
import com.cointrend.presentation.models.CoinsListUiState
import com.cointrend.presentation.models.PortfolioSortUi
import com.cointrend.presentation.models.PortfolioState
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.haan.resultat.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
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
    getPortfolioSortFlowUseCase: GetPortfolioSortFlowUseCase,
    private val setPortfolioSortUseCase: SetPortfolioSortUseCase,
    private val reorderHoldingsUseCase: ReorderHoldingsUseCase,
    private val autoRefreshTimer: AutoRefreshTimer,
    getHideValuesFlowUseCase: GetHideValuesFlowUseCase,
    private val setHideValuesUseCase: SetHideValuesUseCase,
    private val mapper: UiMapper
) : ViewModel() {

    var state by mutableStateOf(
        PortfolioState(
            summary = null,
            holdings = persistentListOf(),
            lastUpdateDate = "",
            state = CoinsListUiState.Idle,
            isKeyLost = false,
            sort = PortfolioSortUi.Value,
            hasOwnedHoldings = false
        )
    )
    private set

    private var portfolioFlowJob: Job? = null
    private var autoRefreshJob: Job? = null

    /** Last data received, kept to sort it again when the sort changes. */
    private var lastPortfolioData: PortfolioData? = null
    private var currentSort: PortfolioSort = PortfolioSort.Value
    private var saveOrderJob: Job? = null

    init {
        getVaultStateFlowUseCase()
            .onEach { state = state.copy(isKeyLost = it == VaultState.KeyLost) }
            .launchIn(viewModelScope)

        getHideValuesFlowUseCase()
            .onEach { hidden ->
                state = state.copy(isValuesHidden = hidden)
                lastPortfolioData?.let { showPortfolioData(it) }
            }
            .launchIn(viewModelScope)

        getPortfolioSortFlowUseCase()
            .onEach { sort ->
                currentSort = sort
                state = state.copy(sort = PortfolioSortUi.entries.first { it.sort == sort })
                lastPortfolioData?.let { showPortfolioData(it) }
            }
            .launchIn(viewModelScope)
    }

    /** Eye button: hides or shows amounts and values (also in the settings). */
    fun onHideValuesToggled() {
        viewModelScope.launch {
            setHideValuesUseCase(!state.isValuesHidden)
        }
    }

    fun onSortSelected(sortUi: PortfolioSortUi) {
        viewModelScope.launch {
            setPortfolioSortUseCase(sortUi.sort)
        }
    }

    /**
     * Moves a coin while it is dragged in the custom order. The list is updated immediately for a
     * smooth animation, and the order is saved shortly after the user stops moving it.
     */
    fun onHoldingMoved(fromCoinId: String, toCoinId: String) {
        if (currentSort != PortfolioSort.Custom) return

        val holdings = state.holdings.toMutableList()
        val fromIndex = holdings.indexOfFirst { it.coin.id == fromCoinId }
        val toIndex = holdings.indexOfFirst { it.coin.id == toCoinId }
        if (fromIndex < 0 || toIndex < 0) return

        holdings.add(toIndex, holdings.removeAt(fromIndex))
        state = state.copy(holdings = holdings.toImmutableList())

        saveOrderJob?.cancel()
        saveOrderJob = viewModelScope.launch {
            delay(500L)
            reorderHoldingsUseCase(coinIds = state.holdings.map { it.coin.id }).onFailure {
                Timber.e("reorderHoldingsUseCase ERROR: $it")
            }
        }
    }

    private fun showPortfolioData(portfolioData: PortfolioData) {
        val uiData = mapper.mapPortfolioUiData(portfolioData, currentSort, hideValues = state.isValuesHidden)

        state = state.copy(
            summary = uiData.summary,
            holdings = uiData.holdings,
            hasOwnedHoldings = uiData.hasOwnedHoldings,
            lastUpdateDate = if (uiData.holdings.isEmpty()) "" else uiData.lastUpdate
        )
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
        startAutoRefresh()
    }

    fun onDispose() {
        Timber.d("onDispose()")
        cancelPortfolioFlowCollection()
        autoRefreshJob?.cancel()
        autoRefreshJob = null
    }

    /** Auto refresh while the Portfolio screen is shown. */
    private fun startAutoRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            autoRefreshTimer.run(
                key = "portfolio",
                lastUpdate = { lastPortfolioData?.lastUpdate },
                onRefresh = { onAutoRefresh() }
            )
        }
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
            lastPortfolioData = it
            showPortfolioData(it)
            state = state.copy(state = CoinsListUiState.Idle)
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

    /** Periodic refresh of the prices (auto refresh setting). Errors are not shown. */
    private fun onAutoRefresh() {
        // Not while the user is refreshing
        if (state.state == CoinsListUiState.Refreshing(isAutomaticRefresh = false)) return

        // After an error the data flow must be collected again, as with the retry button
        if (isPortfolioFlowInterrupted) {
            initPortfolioFlowCollection()
            return
        }

        viewModelScope.launch {
            state = state.copy(state = CoinsListUiState.Refreshing(isAutomaticRefresh = true))
            refreshPortfolioUseCase.forceRefresh(Unit).onFailure {
                Timber.w("Auto refresh of the portfolio failed: $it")
            }
            if (state.state is CoinsListUiState.Refreshing) {
                state = state.copy(state = CoinsListUiState.Idle)
            }
        }
    }

}
