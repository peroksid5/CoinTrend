package com.cointrend.presentation.ui.search

import dev.olshevski.navigation.reimagined.pop
import com.cointrend.presentation.R
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.commoncomposables.CoinItem
import com.cointrend.presentation.commoncomposables.LoadingItem
import com.cointrend.presentation.models.COINS_LIST_SCREEN_KEY
import com.cointrend.presentation.models.CoinUiItem
import com.cointrend.presentation.models.Screen
import com.cointrend.presentation.models.SearchUiState
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate


@Composable
fun SearchScreen(
    navController: NavController<Screen>,
    viewModel: SearchViewModel = hiltViewModel()
) {

    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        modifier = Modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { padding ->

        SearchContent(
            modifier = Modifier.padding(padding),
            viewModel = viewModel,
            snackbarHostState = snackbarHostState,
            onBackClick = { navController.pop() },
            onCoinClick = {
                navController.navigate(
                    Screen.CoinDetail(
                        coinDetailMainData = it
                    )
                )
            }
        )
    }

}


/**
 * Search field and results list. Used by the Search screen and by the
 * screen for adding a coin to the portfolio, with a different [onCoinClick].
 */
@Composable
fun SearchContent(
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel,
    snackbarHostState: SnackbarHostState,
    onBackClick: (() -> Unit)? = null,
    onCoinClick: (CoinUiItem) -> Unit
) {

    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }

    // Opens the keyboard on the search field when the screen is opened empty
    LaunchedEffect(Unit) {
        if (viewModel.searchTextFieldState.text.isEmpty()) {
            focusRequester.requestFocus()
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { focusManager.clearFocus() },
                    onPress = { focusManager.clearFocus() },
                    onLongPress = { focusManager.clearFocus() },
                    onDoubleTap = { focusManager.clearFocus() }
                )
            }
    ) {

        Row(
            modifier = Modifier.padding(end = 8.dp, top = 24.dp, bottom = 16.dp, start = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        if (onBackClick != null) {
            IconButton(onClick = onBackClick) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back_ios),
                    contentDescription = "Return to previous screen",
                    modifier = Modifier.padding(start = 12.dp),
                    tint = CoinTrendTheme.colors.primaryText
                )
            }
        }

        TextField(
            modifier = Modifier
                .weight(1f)
                .focusRequester(focusRequester),
            value = viewModel.searchTextFieldState.text,
            onValueChange = {
                viewModel.onSearchValueChanged(text = it)
            },
            keyboardOptions = KeyboardOptions.Default.copy(
                imeAction = ImeAction.Done,
                autoCorrectEnabled = false,
                capitalization = KeyboardCapitalization.None
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                }
            ),
            singleLine = true,
            maxLines = 1,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = CoinTrendTheme.colors.secondaryText
                )

            },
            trailingIcon = {
                if (viewModel.searchTextFieldState.isTrailingIconVisible) {
                    IconButton(onClick = { viewModel.onSearchValueChanged("") }) {
                        Icon(
                            imageVector = Icons.Default.Cancel,
                            contentDescription = "Cancel",
                            tint = CoinTrendTheme.colors.secondaryText
                        )
                    }
                }
            },
            textStyle = TextStyle(
                color = CoinTrendTheme.colors.primaryText
            ),
            placeholder = {
                Text(
                    color = CoinTrendTheme.colors.secondaryText,
                    text = viewModel.searchTextFieldState.placeholderText
                )
            },
            shape = MaterialTheme.shapes.large,
            colors = TextFieldDefaults.colors(
                cursorColor = CoinTrendTheme.colors.primaryText,
                //containerColor = CoinTrendTheme.colors.selectedChip,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            )
        )
        }

        when(val state = viewModel.searchUiState) {
            is SearchUiState.Success -> {
                LazyColumn(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Spacer(modifier = Modifier.size(8.dp))
                    }

                    state.coins.forEach {
                        item {
                            CoinItem(
                                modifier = Modifier.fillMaxWidth(),
                                item = { it },
                                sharedElementScreenKey = { COINS_LIST_SCREEN_KEY },
                            ) {
                                onCoinClick(it)
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.size(32.dp))
                    }
                }
            }

            is SearchUiState.Error -> {
                LaunchedEffect(key1 = snackbarHostState) {

                    val result = snackbarHostState.showSnackbar(
                        message = state.message,
                        actionLabel = "Retry",
                        withDismissAction = true,
                        duration = SnackbarDuration.Indefinite
                    )

                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.onRetryClick()
                    }

                }
            }
            is SearchUiState.Loading -> {
                LoadingItem(modifier = Modifier.fillMaxSize())
            }
        }



    }

}
