package com.cointrend.presentation.commoncomposables

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.models.HoldingDetailUiData
import com.cointrend.presentation.theme.CoinTrendTheme

/**
 * Dialog to add, edit or remove the holding of a coin.
 * [onSave] receives the raw inputs and returns false if they are not valid, keeping the dialog open.
 */
@Composable
fun HoldingDialog(
    coinName: String,
    coinSymbol: String,
    currencyLabel: String,
    holding: HoldingDetailUiData?,
    onSave: (amount: String, averageBuyPrice: String, note: String) -> Boolean,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var amount by rememberSaveable { mutableStateOf(holding?.amount.orEmpty()) }
    var averageBuyPrice by rememberSaveable { mutableStateOf(holding?.averageBuyPrice.orEmpty()) }
    var note by rememberSaveable { mutableStateOf(holding?.note.orEmpty()) }
    var showError by rememberSaveable { mutableStateOf(false) }

    val supportingMessage: String? = when {
        showError -> "Please enter valid numbers, 0 or more."
        holding?.buyPriceInOtherCurrency == true -> "Your previous buy price was in another currency."
        else -> null
    }

    // The Material primary color matches the background in this app's themes,
    // so the focused state uses the text color to stay visible.
    val textFieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = CoinTrendTheme.colors.primaryText,
        focusedLabelColor = CoinTrendTheme.colors.primaryText,
        cursorColor = CoinTrendTheme.colors.primaryText
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = if (holding?.isOwned == true) "Edit $coinName holding" else "How much $coinName do you own?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = {
                        amount = it
                        showError = false
                    },
                    label = { Text("Amount ($coinSymbol)") },
                    supportingText = { Text("Enter 0 to only watch the coin.") },
                    singleLine = true,
                    isError = showError,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = averageBuyPrice,
                    onValueChange = {
                        averageBuyPrice = it
                        showError = false
                    },
                    label = { Text("Average buy price ($currencyLabel, optional)") },
                    singleLine = true,
                    isError = showError,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next
                    ),
                    supportingText = if (supportingMessage != null) {
                        { Text(supportingMessage) }
                    } else null
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(MAX_NOTE_LENGTH) },
                    label = { Text("Note (optional)") },
                    placeholder = { Text("e.g. hardware wallet, exchange") },
                    singleLine = true,
                    colors = textFieldColors,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    )
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!onSave(amount, averageBuyPrice, note)) {
                        showError = true
                    }
                }
            ) {
                Text(text = "Save", color = CoinTrendTheme.colors.primaryText)
            }
        },
        dismissButton = {
            Row {
                if (holding != null && onRemove != null) {
                    TextButton(onClick = onRemove) {
                        Text(text = "Remove", color = CoinTrendTheme.colors.secondaryText)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = "Cancel", color = CoinTrendTheme.colors.secondaryText)
                }
            }
        }
    )
}

/** Same limit as SaveHoldingUseCase.MAX_NOTE_LENGTH. */
private const val MAX_NOTE_LENGTH = 200
