package com.cointrend.presentation.ui.coindetail

import kotlinx.coroutines.flow.firstOrNull
import com.cointrend.domain.features.app.GetHideValuesFlowUseCase
import com.cointrend.domain.features.portfolio.GetHoldingWithMarketDataUseCase
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.marketchart.GetMarketChartDataUseCase
import com.cointrend.domain.features.marketdata.GetCoinMarketDataFlowUseCase
import com.cointrend.domain.features.marketdata.models.CoinMarketDataInputParams
import com.cointrend.domain.features.portfolio.GetHoldingUseCase
import com.cointrend.domain.features.portfolio.RemoveHoldingUseCase
import com.cointrend.domain.features.portfolio.SaveHoldingUseCase
import com.cointrend.domain.features.portfolio.WatchCoinUseCase
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.domain.models.CoinMarketData
import com.cointrend.presentation.mappers.UiMapper
import com.cointrend.presentation.models.COIN_DETAIL_PARAMETER
import com.cointrend.presentation.models.CoinDetailState
import com.cointrend.presentation.models.CoinMarketChartState
import com.cointrend.presentation.models.CoinMarketDataState
import com.cointrend.presentation.models.CoinMarketUiData
import com.cointrend.presentation.models.CoinUiItem
import com.cointrend.presentation.models.HoldingDetailUiData
import com.cointrend.presentation.commoncomposables.parseDecimalInput
import com.cointrend.presentation.models.MarketChartTimeRangeUi
import com.github.davidepanidev.kotlinextensions.utils.dispatchers.DispatcherProvider
import dagger.hilt.android.lifecycle.HiltViewModel
import fr.haan.resultat.Resultat
import fr.haan.resultat.onFailure
import fr.haan.resultat.onLoading
import fr.haan.resultat.onSuccess
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import javax.inject.Inject

@HiltViewModel
class CoinDetailViewModel @Inject constructor(
    private val settingsConfiguration: GlobalSettingsConfiguration,
    private val getCoinMarketDataFlowUseCase: GetCoinMarketDataFlowUseCase,
    private val getMarketChartDataUseCase: GetMarketChartDataUseCase,
    private val watchCoinUseCase: WatchCoinUseCase,
    private val getHoldingUseCase: GetHoldingUseCase,
    private val getHoldingWithMarketDataUseCase: GetHoldingWithMarketDataUseCase,
    private val getHideValuesFlowUseCase: GetHideValuesFlowUseCase,
    private val saveHoldingUseCase: SaveHoldingUseCase,
    private val removeHoldingUseCase: RemoveHoldingUseCase,
    private val mapper: UiMapper,
    private val savedStateHandle: SavedStateHandle,
    private val dispatcherProvider: DispatcherProvider
) : ViewModel() {

    private val coinDetailMainUiData: CoinUiItem
        get() = savedStateHandle[COIN_DETAIL_PARAMETER]
            ?: throw RuntimeException("CoinDetailViewModel must be provided with $COIN_DETAIL_PARAMETER parameter.")

    var state by mutableStateOf(
        CoinDetailState(
            coinMarketDataState = CoinMarketDataState.Success(
                data = CoinMarketUiData(
                    price = "",
                    marketDataList = persistentListOf()
                )
            ),
            coinMarketChartState = CoinMarketChartState.Loading,
            isMarketChartVisible = false,
            marketChartTimeRangeOptions = MarketChartTimeRangeUi.entries.toImmutableList(),
            marketChartTimeRangeSelected = MarketChartTimeRangeUi.entries.first(),
            isInPortfolio = false,
            holding = null,
            currencyLabel = settingsConfiguration.getCurrency().name
        )
    )
    private set

    private var getMatketChartJob: Job? = null


    init {
        loadHolding()
        getCoinMarketData()

        val defaultTimeRange = settingsConfiguration.getDefaultTimeRange()
        state = state.copy(
            marketChartTimeRangeSelected = MarketChartTimeRangeUi.entries.first { it.timeRange == defaultTimeRange }
        )

        getMarketChartData()
    }

    private fun getCoinMarketData() {
        getCoinMarketDataFlowUseCase(
            inputParams = CoinMarketDataInputParams(
                coinId = coinDetailMainUiData.id
            )
        ).onEach {
            handleGetCoinMarketDataState(it)
        }.catch {
            handleGetCoinMarketDataState(Resultat.failure(it))
        }.launchIn(viewModelScope)
    }

    private fun handleGetCoinMarketDataState(result: Resultat<CoinMarketData>) {
        var newState: CoinMarketDataState = state.coinMarketDataState

        result.onSuccess {
            val uiData = mapper.mapCoinMarketUiData(it)

            newState = CoinMarketDataState.Success(uiData)
        }.onFailure {
            newState = CoinMarketDataState.Error(message = mapper.mapErrorToUiMessage(it))
        }.onLoading {
            newState = CoinMarketDataState.Loading
        }

        state = state.copy(
            coinMarketDataState = newState
        )
    }

    fun onTimeRangeSelected(marketChartTimeRangeUi: MarketChartTimeRangeUi) {
        if (marketChartTimeRangeUi != state.marketChartTimeRangeSelected) {
            state = state.copy(
                marketChartTimeRangeSelected = marketChartTimeRangeUi
            )
            getMarketChartData()
        }
    }

    private fun getMarketChartData() {
        val timeRange = state.marketChartTimeRangeSelected.timeRange

        // Old job to cancel to avoid illegal concurrent states
        val oldJob = getMatketChartJob

        getMatketChartJob = viewModelScope.launch {
            oldJob?.cancelAndJoin()

            val loadingJob = async {
                delay(250)
                state = state.copy(
                    coinMarketChartState = CoinMarketChartState.Loading
                )
            }

            val getDataJob = async {
                getMarketChartDataUseCase(
                    coinId = coinDetailMainUiData.id,
                    timeRange = timeRange
                )
            }

            val result = getDataJob.await()
            loadingJob.cancelAndJoin()

            var newState = state.coinMarketChartState

            result.onSuccess {
                newState = CoinMarketChartState.Success(
                    data = withContext(dispatcherProvider.default) {
                        mapper.mapMarketChartUiData(it)
                    }
                )
            }.onFailure {
                newState = CoinMarketChartState.Error(message = mapper.mapErrorToUiMessage(it))
            }

            delay(200L)
            state = state.copy(
                coinMarketChartState = newState
            )

            getMatketChartJob = null
        }
    }

    fun showMarketChart() {
        if (!state.isMarketChartVisible) {
            state = state.copy(
                isMarketChartVisible = true
            )
        }
    }

    fun onMarketChartErrorRetry() {
        onErrorRetry()
    }

    fun onMarketDataErrorRetry() {
        onErrorRetry()
    }

    private fun onErrorRetry() {
        if (state.coinMarketChartState is CoinMarketChartState.Error) {
            getMarketChartData()
        }

        if (state.coinMarketDataState is CoinMarketDataState.Error) {
            getCoinMarketData()
        }
    }

    /**
     * The star adds the coin to the portfolio as watched (amount zero) or removes it.
     * Removing a coin with an amount is confirmed by the UI first.
     */
    fun onStarClick() {
        viewModelScope.launch {
            if (state.isInPortfolio) {
                removeHoldingUseCase(coinId = coinDetailMainUiData.id).onFailure {
                    Timber.e("Cannot remove coin from portfolio: $it")
                }
            } else {
                watchCoinUseCase(coin = mapper.mapCoin(coinUiItem = coinDetailMainUiData)).onFailure {
                    Timber.e("Cannot add coin to portfolio: $it")
                }
            }

            loadHolding()
        }
    }


    /**
     * Saves the holding of this coin. Returns false if the inputs are not valid numbers,
     * so that the UI can keep the dialog open.
     */
    fun onSaveHolding(amountText: String, averageBuyPriceText: String, noteText: String): Boolean {
        val amount = parseDecimalInput(amountText) ?: return false
        if (amount < 0.0) return false

        val averageBuyPrice = if (averageBuyPriceText.isBlank()) {
            null
        } else {
            parseDecimalInput(averageBuyPriceText)?.takeIf { it >= 0.0 } ?: return false
        }

        viewModelScope.launch {
            saveHoldingUseCase(
                coin = mapper.mapCoin(coinUiItem = coinDetailMainUiData),
                amount = amount,
                averageBuyPrice = averageBuyPrice,
                note = noteText
            ).onFailure {
                Timber.e("Cannot save holding: $it")
            }

            loadHolding()
        }

        return true
    }

    fun onRemoveHolding() {
        viewModelScope.launch {
            removeHoldingUseCase(coinId = coinDetailMainUiData.id).onFailure {
                Timber.e("Cannot remove holding: $it")
            }

            loadHolding()
        }
    }

    private fun loadHolding() {
        viewModelScope.launch {
            getHoldingUseCase(coinId = coinDetailMainUiData.id).onSuccess { holding ->
                val currentCurrency = settingsConfiguration.getCurrency()

                state = state.copy(
                    currencyLabel = currentCurrency.name,
                    isInPortfolio = holding != null,
                    holding = holding?.let {
                        HoldingDetailUiData(
                            amount = if (it.amount > 0.0) mapper.formatAmount(it.amount) else "",
                            isOwned = it.amount > 0.0,
                            // The buy price is prefilled only if it was saved in the current currency
                            averageBuyPrice = if (it.buyPriceCurrency == currentCurrency) {
                                it.averageBuyPrice?.let { price -> mapper.formatAmount(price) }.orEmpty()
                            } else "",
                            buyPriceInOtherCurrency = it.averageBuyPrice != null && it.buyPriceCurrency != currentCurrency,
                            note = it.note.orEmpty()
                        )
                    }
                )

                // Amount, value and P&L for the card on the page (owned coins only)
                val hideValues = getHideValuesFlowUseCase().firstOrNull() ?: false
                val holdingWithMarketData = getHoldingWithMarketDataUseCase(coinDetailMainUiData.id).getOrNull()
                state = state.copy(
                    holdingSummary = holdingWithMarketData
                        ?.takeIf { !it.isWatched }
                        ?.let { mapper.mapHoldingUiItem(it, hideValues) }
                )
            }.onFailure {
                Timber.e("Cannot retrieve holding: $it")
            }
        }
    }

}
