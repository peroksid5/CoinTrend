package com.cointrend.presentation

import com.cointrend.presentation.commoncomposables.AppVisibility
import android.animation.ObjectAnimator
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.animation.AccelerateInterpolator
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import com.cointrend.domain.models.StartScreen
import com.cointrend.domain.models.ThemeMode
import androidx.activity.viewModels
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.TipsAndUpdates
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.withResumed
import com.cointrend.domain.features.security.VaultState
import com.cointrend.presentation.security.AppLockPrompt
import com.cointrend.presentation.ui.lock.ExitConfirmationDialog
import com.cointrend.presentation.ui.lock.LockScreen
import com.cointrend.presentation.commoncomposables.swipeBetweenTabs
import com.cointrend.presentation.formatting.AppFormatting
import com.cointrend.presentation.customcomposables.sharedelements.SharedElementsRoot
import com.cointrend.presentation.models.BottomNavigationItem
import com.cointrend.presentation.models.CoinsListUiState
import com.cointrend.presentation.models.Screen
import com.cointrend.presentation.theme.CoinTrendTheme
import com.cointrend.presentation.ui.about.AboutScreen
import com.cointrend.presentation.ui.coindetail.CoinDetailScreen
import com.cointrend.presentation.ui.coinslist.CoinsListScreen
import com.cointrend.presentation.ui.coinslist.CoinsListViewModel
import com.cointrend.presentation.ui.portfoliochart.PortfolioChartScreen
import com.cointrend.presentation.ui.portfolio.PortfolioScreen
import com.cointrend.presentation.ui.addholding.AddHoldingScreen
import com.cointrend.presentation.ui.search.SearchScreen
import com.cointrend.presentation.ui.settings.SettingsScreen
import com.github.davidepanidev.androidextensions.views.openAppInPlayStore
import com.github.davidepanidev.androidextensions.views.openUrlInExternalBrowser
import dagger.hilt.android.AndroidEntryPoint
import dev.olshevski.navigation.reimagined.NavBackHandler
import dev.olshevski.navigation.reimagined.NavHost
import dev.olshevski.navigation.reimagined.hilt.hiltViewModel
import dev.olshevski.navigation.reimagined.navigate
import dev.olshevski.navigation.reimagined.popAll
import dev.olshevski.navigation.reimagined.rememberNavController

@AndroidEntryPoint
// FragmentActivity is required by the system authentication prompt
class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private val startDestinationViewModel: CoinsListViewModel by viewModels()

    /** Theme currently shown, used to restore the system bar colors after the splash screen. */
    private var isDarkTheme: Boolean = true

    override fun onCreate(savedInstanceState: Bundle?) {

        installSplashScreen().apply {
            setKeepOnScreenCondition {
                startDestinationViewModel.state.topCoinsList.isEmpty() &&
                        startDestinationViewModel.state.state !is CoinsListUiState.Error
            }

            setOnExitAnimationListener { screen ->
                val fade = ObjectAnimator.ofFloat(
                    screen.view,
                    View.ALPHA,
                    1f,
                    0f
                ).apply {
                    interpolator = AccelerateInterpolator()
                    duration = 150L
                    doOnEnd {
                        screen.remove()
                        // Removing the splash screen resets the status bar icons to the
                        // splash theme (white): the colors of the app theme are applied again
                        applySystemBarStyle(isDarkTheme)
                    }
                }

                fade.start()
            }
        }

        enableEdgeToEdge()

        super.onCreate(savedInstanceState)
        AppFormatting.is24HourClock = android.text.format.DateFormat.is24HourFormat(this)

        setContent {
            val themeMode by viewModel.themeMode.collectAsState()
            val isSystemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.Light -> false
                ThemeMode.Dark -> true
                ThemeMode.System, null -> isSystemDark
            }

            // Updates the status and navigation bar icons to match the selected theme
            DisposableEffect(darkTheme) {
                isDarkTheme = darkTheme
                applySystemBarStyle(darkTheme)
                onDispose {}
            }

            val isPureBlack by viewModel.isPureBlack.collectAsState()
            val isPureWhite by viewModel.isPureWhite.collectAsState()
            val isWallpaperColors by viewModel.isWallpaperColors.collectAsState()

            CoinTrendTheme(
                darkTheme = darkTheme,
                pureBlack = isPureBlack,
                pureWhite = isPureWhite,
                dynamicColor = isWallpaperColors
            ) {

                val startDestination: Screen = when (viewModel.startScreen) {
                    StartScreen.Market -> Screen.CoinsList
                    StartScreen.Portfolio -> Screen.Portfolio
                }

                val navController = rememberNavController(
                    startDestination = startDestination
                )

                NavBackHandler(navController)

                val isBackStackEmpty by remember {
                    derivedStateOf {
                        navController.backstack.entries.size == 1
                    }
                }

                var showPlayStoreReviewAlert by remember {
                    mutableStateOf(false)
                }

                var showExitDialog by remember {
                    mutableStateOf(false)
                }

                BackHandler(enabled = isBackStackEmpty) {
                    val rootDestination = navController.backstack.entries.first().destination

                    if (rootDestination == Screen.Settings) {
                        // Back from Settings goes to the default tab (as currently set);
                        // only Market and Portfolio ask to exit the app
                        navController.popAll()
                        navController.navigate(
                            when (viewModel.currentStartScreen.value) {
                                StartScreen.Market -> Screen.CoinsList
                                StartScreen.Portfolio -> Screen.Portfolio
                            }
                        )
                    } else if (viewModel.shouldShowPlayStoreReviewAlert) {
                        showPlayStoreReviewAlert = true
                    } else {
                        showExitDialog = true
                    }
                }

                // App lock: while locked the app content is removed, so that open dialogs
                // and menus (separate windows above the lock screen) are closed too
                val isAppLockEnabled by viewModel.isAppLockEnabled.collectAsState()
                val vaultState by viewModel.vaultState.collectAsState()
                val showLockScreen = isAppLockEnabled && vaultState == VaultState.Locked

                if (showExitDialog && !showLockScreen) {
                    ExitConfirmationDialog(
                        onConfirm = {
                            showExitDialog = false
                            exitApp()
                        },
                        onDismiss = { showExitDialog = false }
                    )
                }


                val currentDestination by remember {
                    derivedStateOf {
                        navController.backstack.entries.first().destination
                    }
                }


                val tabRoutes = remember { BottomNavigationItem.entries.map { it.route } }
                val currentTabIndex = tabRoutes.indexOf(currentDestination)

                fun switchToTab(index: Int) {
                    navController.popAll()
                    navController.navigate(tabRoutes[index])
                }

                // A surface container using the 'background' color from the theme
                if (!showLockScreen) Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = MaterialTheme.colorScheme.background,
                    bottomBar = {
                        NavigationBar(
                            containerColor = CoinTrendTheme.colors.navigationBar
                        ) {
                            BottomNavigationItem.entries.forEach { item ->
                                NavigationBarItem(
                                    icon = {
                                        Icon(
                                            item.icon,
                                            contentDescription = stringResource(id = item.title)
                                        )
                                    },
                                    label = { Text(stringResource(id = item.title)) },
                                    selected = item.route == currentDestination,
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = CoinTrendTheme.colors.primaryText,
                                        indicatorColor = CoinTrendTheme.colors.selectedCard
                                    ),
                                    onClick = {
                                        // Also when a screen was opened from this tab (e.g. Search,
                                        // a coin page): tapping the tab goes back to it
                                        if (item.route != currentDestination || navController.backstack.entries.size > 1) {
                                            navController.popAll()
                                            navController.navigate(item.route)
                                        }
                                    }
                                )
                            }
                        }
                    }
                ) {
                    Box(
                        modifier = Modifier
                            .padding(
                                bottom = it.calculateBottomPadding(),
                            )
                            // Swipe between Market, Portfolio and Settings, only on the tabs
                            // themselves (not on a coin page, Search, About...)
                            .swipeBetweenTabs(
                                enabled = isBackStackEmpty && currentTabIndex >= 0,
                                hasPreviousTab = currentTabIndex > 0,
                                hasNextTab = currentTabIndex in 0 until tabRoutes.lastIndex,
                                onSwipeToPreviousTab = { switchToTab(currentTabIndex - 1) },
                                onSwipeToNextTab = { switchToTab(currentTabIndex + 1) }
                            )
                    ) {
                        SharedElementsRoot {
                            NavHost(
                                controller = navController,
                                //transitionSpec = mainNavHostTransitionSpec
                            ) { route ->
                                when (route) {
                                    is Screen.CoinsList -> {
                                        CoinsListScreen(
                                            navController = navController,
                                            viewModel = startDestinationViewModel
                                        )
                                    }

                                    is Screen.Portfolio -> {
                                        PortfolioScreen(
                                            navController = navController,
                                            viewModel = hiltViewModel(viewModelStoreOwner = this@MainActivity)
                                        )
                                    }

                                    is Screen.PortfolioChart -> {
                                        PortfolioChartScreen(navController = navController)
                                    }

                                    is Screen.AddHolding -> {
                                        AddHoldingScreen(navController = navController)
                                    }

                                    is Screen.CoinDetail -> {
                                        CoinDetailScreen(
                                            coinDetailMainUiData = route.coinDetailMainData,
                                            navController = navController
                                        )
                                    }

                                    is Screen.Search -> {
                                        SearchScreen(
                                            navController = navController,
                                            viewModel = hiltViewModel(viewModelStoreOwner = this@MainActivity)
                                        )
                                    }

                                    is Screen.Settings -> {
                                        SettingsScreen(
                                            navController = navController,
                                            viewModel = hiltViewModel(viewModelStoreOwner = this@MainActivity)
                                        )
                                    }

                                    is Screen.About -> {
                                        AboutScreen(
                                            navController = navController,
                                            // This fork is not published: links go to the original app
                                            playStoreCoinTrendPackageName = ORIGINAL_APP_PACKAGE_NAME,
                                            onLinkClick = { url ->
                                                this@MainActivity.openUrlInExternalBrowser(url = url)
                                            },
                                            onPlayStoreClick = {
                                                openAppInPlayStore(packageName = ORIGINAL_APP_PACKAGE_NAME)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }


                if (showPlayStoreReviewAlert && !showLockScreen) {
                    LaunchedEffect(key1 = null) {
                        viewModel.onPlayStoreReviewAlertShown()
                    }

                    PlayStoreReviewAlert(
                        onConfirmClick = {
                            openAppInPlayStore(packageName = packageName)
                            exitApp()
                        },
                        onDismissClick = {
                            exitApp()
                        }
                    )
                }



                LaunchedEffect(isAppLockEnabled) {
                    // Hides the app content in the recent apps screen
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        setRecentsScreenshotEnabled(!isAppLockEnabled)
                    }
                }

                if (showLockScreen) {
                    LaunchedEffect(Unit) {
                        // The prompt can be shown only while the activity is in foreground
                        lifecycle.withResumed { showUnlockPrompt() }
                    }

                    LockScreen(
                        errorMessage = viewModel.unlockError,
                        onUnlockClick = { showUnlockPrompt() }
                    )
                }

            }
        }

        viewModel.init()
    }

    override fun onStart() {
        super.onStart()
        // The clock format can be changed in the system settings while the app is in background
        AppFormatting.is24HourClock = android.text.format.DateFormat.is24HourFormat(this)
        AppVisibility.onVisibilityChanged(isVisible = true)
        viewModel.onAppForegrounded()
    }

    override fun onStop() {
        super.onStop()
        AppVisibility.onVisibilityChanged(isVisible = false)
        viewModel.onAppBackgrounded()
    }

    private fun showUnlockPrompt() {
        if (!AppLockPrompt.isDeviceSecure(this)) {
            // The screen lock was removed: the prompt can't be shown. Unlocking will report
            // whether the holdings key is still usable.
            viewModel.onAuthenticated()
            return
        }

        AppLockPrompt.show(
            activity = this,
            title = "Unlock CoinTrend",
            onSuccess = { viewModel.onAuthenticated() },
            onError = { viewModel.onAuthenticationError(it) }
        )
    }

    /** Dark status and navigation bar icons in the light theme, light icons in the dark theme. */
    private fun applySystemBarStyle(darkTheme: Boolean) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                lightScrim = android.graphics.Color.TRANSPARENT,
                darkScrim = android.graphics.Color.TRANSPARENT,
            ) { darkTheme },
            navigationBarStyle = SystemBarStyle.auto(
                lightScrim = LightNavigationBarScrim,
                darkScrim = DarkNavigationBarScrim,
            ) { darkTheme },
        )
    }

    private fun exitApp() {
        viewModel.onExit()
        finish()
    }
}


@Composable
private fun PlayStoreReviewAlert(
    onConfirmClick: () -> Unit,
    onDismissClick: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        confirmButton = {
            Text(
                text = "Ok, I'll leave a review",
                modifier = Modifier
                    .clickable {
                        onConfirmClick()

                    }
                    .padding(end = 8.dp),
                color = CoinTrendTheme.colors.secondaryText
            )
        },
        dismissButton = {
            Text(
                text = "No, thanks",
                modifier = Modifier
                    .clickable {
                        onDismissClick()
                    }
                    .padding(end = 8.dp),
                color = CoinTrendTheme.colors.secondaryText
            )
        },
        title = { Text(text = "What would you like to see in the next update?") },
        text = {
            Text(
                text = "Let us know by leaving a rate and a review on Google Play Store.",
                color = CoinTrendTheme.colors.primaryText
            )
        },
        icon = {
            Icon(
                imageVector = Icons.Outlined.TipsAndUpdates,
                contentDescription = null,
                tint = CoinTrendTheme.colors.primaryText
            )
        }
    )
}

// Default scrims used by enableEdgeToEdge() for the 3-button navigation bar
private val LightNavigationBarScrim = android.graphics.Color.argb(0xe6, 0xFF, 0xFF, 0xFF)
private val DarkNavigationBarScrim = android.graphics.Color.argb(0x80, 0x1b, 0x1b, 0x1b)

/** Package of the original CoinTrend app on Google Play. */
private const val ORIGINAL_APP_PACKAGE_NAME = "com.cointrend"
