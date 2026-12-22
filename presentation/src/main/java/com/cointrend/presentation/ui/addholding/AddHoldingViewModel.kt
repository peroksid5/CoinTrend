package com.cointrend.presentation.ui.addholding

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cointrend.domain.features.portfolio.GetHoldingUseCase
import com.cointrend.domain.features.portfolio.SaveHoldingUseCase
import com.cointrend.domain.features.settings.models.GlobalSettingsConfiguration
import com.cointrend.presentation.commoncomposables.parseDecimalInput
import com.cointrend.presentation.mappers.UiMapper
import com.cointrend.presentation.models.CoinUiItem
import com.cointrend.presentation.models.HoldingDetailUiData
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

data class AddHoldingState(
    /** Coin picked from the search results; the holding dialog is shown while it is not null. */
    val selectedCoin: CoinUiItem?,
    /** Existing holding of the selected coin, if any, used to prefill the dialog. */
    val existingHolding: HoldingDetailUiData?,
    val currencyLabel: String,
    /** True once the holding is saved, so that the screen can close. */
    val isSaved: Boolean
)

@HiltViewModel
class AddHoldingViewModel @Inject constructor(
    private val getHoldingUseCase: GetHoldingUseCase,
    private val saveHoldingUseCase: SaveHoldingUseCase,
    private val settingsConfiguration: GlobalSettingsConfiguration,
    private val mapper: UiMapper
) : ViewModel() {

    var state by mutableStateOf(
        AddHoldingState(
            selectedCoin = null,
            existingHolding = null,
            currencyLabel = settingsConfiguration.getCurrency().name,
            isSaved = false
        )
    )
    private set


    fun onCoinSelected(coin: CoinUiItem) {
        viewModelScope.launch {
            val currentCurrency = settingsConfiguration.getCurrency()

            val existingHolding = getHoldingUseCase(coinId = coin.id).getOrElse {
                Timber.e("Cannot retrieve holding: $it")
                null
            }?.let {
                HoldingDetailUiData(
                    amount = if (it.amount > 0.0) mapper.formatAmount(it.amount) else "",
                    isOwned = it.amount > 0.0,
                    averageBuyPrice = if (it.buyPriceCurrency == currentCurrency) {
                        it.averageBuyPrice?.let { price -> mapper.formatAmount(price) }.orEmpty()
                    } else "",
                    buyPriceInOtherCurrency = it.averageBuyPrice != null && it.buyPriceCurrency != currentCurrency,
                    note = it.note.orEmpty()
                )
            }

            state = state.copy(
                selectedCoin = coin,
                existingHolding = existingHolding,
                currencyLabel = currentCurrency.name
            )
        }
    }

    fun onDialogDismiss() {
        state = state.copy(selectedCoin = null, existingHolding = null)
    }

    /** Returns false if the inputs are not valid numbers, so that the dialog stays open. */
    fun onSaveHolding(amountText: String, averageBuyPriceText: String, noteText: String): Boolean {
        val coin = state.selectedCoin ?: return false

        val amount = parseDecimalInput(amountText) ?: return false
        if (amount < 0.0) return false

        val averageBuyPrice = if (averageBuyPriceText.isBlank()) {
            null
        } else {
            parseDecimalInput(averageBuyPriceText)?.takeIf { it >= 0.0 } ?: return false
        }

        viewModelScope.launch {
            saveHoldingUseCase(
                coin = mapper.mapCoin(coinUiItem = coin),
                amount = amount,
                averageBuyPrice = averageBuyPrice,
                note = noteText
            ).onSuccess {
                state = state.copy(selectedCoin = null, isSaved = true)
            }.onFailure {
                Timber.e("Cannot save holding: $it")
                state = state.copy(selectedCoin = null)
            }
        }

        return true
    }

}
