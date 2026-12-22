package com.cointrend.presentation.ui.coinslist

import java.time.LocalDateTime
import com.cointrend.presentation.commoncomposables.AutoRefreshTimer
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.topcoins.GetTopCoinsFlowUseCase
import com.cointrend.domain.features.topcoins.RefreshTopCoinsUseCase
import com.cointrend.domain.features.topcoins.models.TopCoinsData
import com.cointrend.domain.features.trendingcoins.GetTrendingCoinsFlowUseCase
import com.cointrend.domain.features.trendingcoins.RefreshTrendingCoinsUseCase
import com.cointrend.domain.features.trendingcoins.models.TrendingCoinsData
import com.cointrend.presentation.mappers.UiMapper
import com.cointrend.presentation.models.CoinsListState
import com.cointrend.presentation.models.CoinsListUiState
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.haan.resultat.*
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class CoinsListViewModel @Inject constructor(
    private val getTopCoinsFlowUseCase: GetTopCoinsFlowUseCase,
    private val autoRefreshTimer: AutoRefreshTimer,
    private val refreshTopCoinsUseCase: RefreshTopCoinsUseCase,
    private val getTrendingCoinsFlowUseCase: GetTrendingCoinsFlowUseCase,
    private val refreshTrendingCoinsUseCase: RefreshTrendingCoinsUseCase,
    private val mapper: UiMapper,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    var state by mutableStateOf(
        CoinsListState(
            topCoinsList = persistentListOf(),
            trendingCoinsList = persistentListOf(),
            lastUpdateDate = "",
            state = CoinsListUiState.Idle
        )
    )
    private set

    private var topCoinsFlowJob: Job? = null
    private var autoRefreshJob: Job? = null

    /** Time of the oldest price shown, for the auto refresh. */
    private var lastPricesUpdate: LocalDateTime? = null

    private val isTopCoinsFlowInterrupted get() = topCoinsFlowJob == null
    private var isTrendingCoinsFlowInterrupted = false


    init {
        initTrendingCoinsFlowCollection()
        initTopCoinsFlowCollection()
    }

    fun init() {
        initTopCoinsFlowCollection()
        startAutoRefresh()
    }

    fun onDispose() {
        cancelTopCoinsFlowCollection()
        autoRefreshJob?.cancel()
        autoRefreshJob = null
    }

    /** Auto refresh while the Market screen is shown. */
    private fun startAutoRefresh() {
        autoRefreshJob?.cancel()
        autoRefreshJob = viewModelScope.launch {
            autoRefreshTimer.run(
                key = "market",
                lastUpdate = { lastPricesUpdate },
                onRefresh = { onAutoRefresh() }
            )
        }
    }

    /**
     * Top Coins
     */
    private fun initTopCoinsFlowCollection() {
        cancelTopCoinsFlowCollection()

        // Single source of truth of the top coins list
        topCoinsFlowJob = getTopCoinsFlowUseCase(Unit)
            .onEach {
                handleGetTopCoinsState(it)
            }.catch {
                handleGetTopCoinsState(Resultat.failure(it))

                // After this catch the flow is interrupted and it must be collected
                // again to obtain new data. The handleRefresh() method handles this situation.
                cancelTopCoinsFlowCollection()
            }.launchIn(viewModelScope)
    }

    private fun refreshTopCoins() {
        if (state.state is CoinsListUiState.Refreshing) {
            return
        }

        // If the flow is interrupted it is reinitialized,
        // otherwise data is refreshed through the corresponding UseCase
        if (isTopCoinsFlowInterrupted) {
            initTopCoinsFlowCollection()
        } else {
            flow {
                emit(Resultat.loading())

                // The onSuccess Result is of Unit type as the top coins list must
                // always come from the single source of truth provided by the getTopCoinsFlowUseCase
                emit(refreshTopCoinsUseCase(Unit).toResultat())
            }.onEach {
                handleRefreshTopCoinsState(it)
            }.launchIn(viewModelScope)
        }
    }

    private suspend fun handleGetTopCoinsState(result: Resultat<TopCoinsData>) {
        result.onSuccess {
            lastPricesUpdate = it.lastUpdate

            val uiData = withContext(dispatcherProvider.default) {
                mapper.mapTopCoinUiData(it)
            }

            state = state.copy(
                topCoinsList = uiData.topCoins,
                lastUpdateDate = uiData.lastUpdate,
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

    private fun handleRefreshTopCoinsState(result: Resultat<Unit>) {
        // The onSuccess result just sets the state to Idle to replace the Refresh state as the
        // refresh operation is terminated. The refreshed coins will come from the single source of truth
        // provided by the getTopCoinsFlowUseCase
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


    /**
     * Trending Coins
     */
    private fun initTrendingCoinsFlowCollection() {
        // Single source of truth of the trending coins list
        getTrendingCoinsFlowUseCase(Unit)
            .onEach {
                isTrendingCoinsFlowInterrupted = false
                handleGetTrendingCoinsState(it)
            }.catch {
                // After this catch the flow is interrupted and it must be collected
                // again to obtain new data. The handleRefresh() method handles this situation.
                isTrendingCoinsFlowInterrupted = true
                handleGetTrendingCoinsState(Resultat.failure(it))
            }.launchIn(viewModelScope)
    }

    private fun refreshTrendingCoins() {
        if (isTrendingCoinsFlowInterrupted) {
            initTrendingCoinsFlowCollection()
        } else {
            flow {
                emit(Resultat.loading())

                // The onSuccess Result is of Unit type as the trending coins list must
                // always come from the single source of truth provided by the getTrendingCoinsFlowUseCase
                emit(refreshTrendingCoinsUseCase(Unit).toResultat())
            }.onEach {
                handleRefreshTrendingCoinsState(it)
            }.launchIn(viewModelScope)
        }
    }

    private fun handleGetTrendingCoinsState(result: Resultat<TrendingCoinsData>) {
        result.onSuccess {
            Timber.d("$it")
            val trendingCoins = mapper.mapCoinUiItemsList(
                trendingCoinsData = it
            )

            state = state.copy(
                trendingCoinsList = trendingCoins
            )
        }.onFailure {
            state = state.copy(
                state = CoinsListUiState.Error(message = mapper.mapErrorToUiMessage(it))
            )
        }.onLoading {

        }
    }

    private fun handleRefreshTrendingCoinsState(result: Resultat<Unit>) {
        // The onSuccess result just sets the state to Idle to replace the Refresh state as the
        // refresh operation is terminated. The refreshed coins will come from the single source of truth
        // provided by the getTrendingCoinsFlowUseCase
        result.onSuccess {

        }.onFailure {
            state = state.copy(
                state = CoinsListUiState.Error(message = mapper.mapErrorToUiMessage(it))
            )
        }.onLoading {

        }
    }


    fun onRetryClick() {
        refreshTopCoins()
        refreshTrendingCoins()
    }

    fun onSwipeRefresh() {
        refreshTopCoins()
        refreshTrendingCoins()
    }

    /**
     * Periodic refresh of the prices (auto refresh setting). Only the top coins are refreshed,
     * as the trending coins change slowly. Errors are not shown: the next refresh tries again.
     */
    private fun onAutoRefresh() {
        // Not while the user is refreshing
        if (state.state == CoinsListUiState.Refreshing(isAutomaticRefresh = false)) return

        // After an error the data flow must be collected again, as with the retry button
        if (isTopCoinsFlowInterrupted) {
            initTopCoinsFlowCollection()
            return
        }

        viewModelScope.launch {
            state = state.copy(state = CoinsListUiState.Refreshing(isAutomaticRefresh = true))
            refreshTopCoinsUseCase.forceRefresh(Unit).onFailure {
                Timber.w("Auto refresh of the top coins failed: $it")
            }
            if (state.state is CoinsListUiState.Refreshing) {
                state = state.copy(state = CoinsListUiState.Idle)
            }
        }
    }

    private fun cancelTopCoinsFlowCollection() {
        topCoinsFlowJob?.cancel()
        topCoinsFlowJob = null
    }

}