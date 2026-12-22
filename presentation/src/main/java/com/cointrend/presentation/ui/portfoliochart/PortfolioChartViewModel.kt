package com.cointrend.presentation.ui.portfoliochart

import timber.log.Timber
import kotlinx.collections.immutable.persistentListOf
import com.cointrend.presentation.models.AllocationUiItem
import com.cointrend.domain.features.portfolio.GetPortfolioAllocationUseCase
import kotlinx.coroutines.flow.firstOrNull
import com.cointrend.domain.features.app.GetHideValuesFlowUseCase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.portfolio.GetPortfolioChartUseCase
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.presentation.mappers.UiMapper
import com.cointrend.presentation.models.CoinMarketChartState
import com.cointrend.presentation.models.MarketChartTimeRangeUi
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class PortfolioChartState(
    val chartState: CoinMarketChartState,
    /** Share of each coin; empty while loading or without owned coins. */
    val allocation: ImmutableList<AllocationUiItem> = persistentListOf(),
    val timeRangeOptions: ImmutableList<MarketChartTimeRangeUi>,
    val selectedTimeRange: MarketChartTimeRangeUi
)

@HiltViewModel
class PortfolioChartViewModel @Inject constructor(
    private val getPortfolioChartUseCase: GetPortfolioChartUseCase,
    private val getHideValuesFlowUseCase: GetHideValuesFlowUseCase,
    private val getPortfolioAllocationUseCase: GetPortfolioAllocationUseCase,
    private val mapper: UiMapper,
    private val dispatcherProvider: DispatcherProvider,
    settingsConfiguration: GlobalSettingsConfiguration
) : ViewModel() {

    var state by mutableStateOf(
        PortfolioChartState(
            chartState = CoinMarketChartState.Loading,
            timeRangeOptions = MarketChartTimeRangeUi.entries.toImmutableList(),
            selectedTimeRange = MarketChartTimeRangeUi.entries.firstOrNull {
                it.timeRange == settingsConfiguration.getDefaultTimeRange()
            } ?: MarketChartTimeRangeUi.entries.first()
        )
    )
    private set

    private var chartJob: Job? = null

    init {
        loadChart()
        loadAllocation()
    }

    private fun loadAllocation() {
        viewModelScope.launch {
            val hideValues = getHideValuesFlowUseCase().firstOrNull() ?: false
            getPortfolioAllocationUseCase()
                .onSuccess { slices ->
                    state = state.copy(allocation = mapper.mapAllocationUiItems(slices, hideValues))
                }
                .onFailure { Timber.e("getPortfolioAllocationUseCase ERROR: $it") }
        }
    }

    fun onTimeRangeSelected(timeRangeUi: MarketChartTimeRangeUi) {
        if (timeRangeUi != state.selectedTimeRange) {
            state = state.copy(selectedTimeRange = timeRangeUi)
            loadChart()
        }
    }

    fun onRetryClick() {
        loadChart()
    }

    private fun loadChart() {
        chartJob?.cancel()

        chartJob = viewModelScope.launch {
            state = state.copy(chartState = CoinMarketChartState.Loading)

            val result = getPortfolioChartUseCase(timeRange = state.selectedTimeRange.timeRange)
            val hideValues = getHideValuesFlowUseCase().firstOrNull() ?: false

            val newChartState: CoinMarketChartState = result.fold(
                onSuccess = { dataPoints ->
                    if (dataPoints.size < 2) {
                        CoinMarketChartState.Error(message = "Add an amount to at least one coin to see the chart.")
                    } else {
                        CoinMarketChartState.Success(
                            data = withContext(dispatcherProvider.default) {
                                mapper.mapMarketChartUiData(dataPoints, isMoney = true, hideValues = hideValues)
                            }
                        )
                    }
                },
                onFailure = {
                    CoinMarketChartState.Error(message = mapper.mapErrorToUiMessage(it))
                }
            )

            state = state.copy(chartState = newChartState)
        }
    }

}
