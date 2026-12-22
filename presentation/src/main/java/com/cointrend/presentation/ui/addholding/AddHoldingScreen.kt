package com.cointrend.presentation.ui.addholding

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.R
import com.cointrend.presentation.commoncomposables.HoldingDialog
import com.cointrend.presentation.models.Screen
import com.cointrend.presentation.ui.search.SearchContent
import com.cointrend.presentation.ui.search.SearchViewModel
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.pop

/**
 * Lets the user search a coin and add it to the portfolio without leaving the Portfolio tab.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddHoldingScreen(
    navController: NavController<Screen>,
    viewModel: AddHoldingViewModel = hiltViewModel(),
    searchViewModel: SearchViewModel = hiltViewModel()
) {

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(key1 = viewModel.state.isSaved) {
        if (viewModel.state.isSaved) {
            navController.pop()
        }
    }

    viewModel.state.selectedCoin?.let { coin ->
        HoldingDialog(
            coinName = coin.name,
            coinSymbol = coin.symbol.uppercase(),
            currencyLabel = viewModel.state.currencyLabel,
            holding = viewModel.state.existingHolding,
            onSave = { amount, averageBuyPrice, note ->
                viewModel.onSaveHolding(amountText = amount, averageBuyPriceText = averageBuyPrice, noteText = note)
            },
            // Removing is done from the coin page or by saving an amount of 0
            onRemove = null,
            onDismiss = { viewModel.onDialogDismiss() }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Add to portfolio") },
                navigationIcon = {
                    IconButton(onClick = { navController.pop() }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back_ios),
                            contentDescription = "Return to previous screen",
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->

        SearchContent(
            modifier = Modifier.padding(padding),
            viewModel = searchViewModel,
            snackbarHostState = snackbarHostState,
            onCoinClick = { viewModel.onCoinSelected(it) }
        )
    }

}
