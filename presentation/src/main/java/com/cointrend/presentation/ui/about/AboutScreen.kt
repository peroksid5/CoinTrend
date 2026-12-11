package com.cointrend.presentation.ui.about

import com.cointrend.presentation.BuildConfig
import androidx.compose.ui.platform.LocalContext
import android.os.Build
import android.content.pm.PackageManager
import com.cointrend.presentation.theme.CoinTrendTheme
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cointrend.presentation.R
import com.cointrend.presentation.commoncomposables.SectionTitle
import com.cointrend.presentation.models.REPOSITORY_DONATE_URL
import com.cointrend.presentation.models.FORK_ISSUES_URL
import com.cointrend.presentation.models.REPOSITORY_RELEASES_URL
import com.cointrend.presentation.models.REPOSITORY_URL
import com.cointrend.presentation.models.Screen
import dev.olshevski.navigation.reimagined.NavController
import dev.olshevski.navigation.reimagined.pop


private val defaultHorizontalPadding = 16.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController<Screen>,
    playStoreCoinTrendPackageName: String,
    onLinkClick: (String) -> Unit,
    onPlayStoreClick: () -> Unit
) {

    Scaffold(
        modifier = Modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = "About") },
                navigationIcon = {
                    IconButton(onClick = {
                        navController.pop()
                    }) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_arrow_back_ios),
                            contentDescription = "Return to previous screen",
                            modifier = Modifier.padding(start = 12.dp)
                        )
                    }
                },
            )
        }
    ) { padding ->


        LazyColumn(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {

            item {
                Spacer(modifier = Modifier.size(32.dp))
            }

            item {
                CoinTrend(modifier = Modifier.fillMaxWidth())
            }

            item {
                Text(
                    modifier = Modifier
                        .padding(horizontal = 8.dp, vertical = 16.dp)
                        .background(
                            color = CoinTrendTheme.colors.selectedChip,
                            shape = MaterialTheme.shapes.large
                        )
                        .padding(16.dp),
                    text = "Unofficial fork of CoinTrend. The portfolio, app lock, backups and the other " +
                            "changes of this fork are not made by the original developers: please report " +
                            "problems to this fork, not to them. Licensed under GPL-3.0, without any warranty.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoinTrendTheme.colors.primaryText
                )
            }

            item {
                Spacer(modifier = Modifier.size(16.dp))
            }

            item {
                SectionTitle(
                    title = "Source Code", modifier = Modifier.padding(
                        defaultHorizontalPadding
                    )
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.selectedChip,
                            shape = MaterialTheme.shapes.large
                        ),
                ) {
                    SectionInfoItemAbout(
                        name = "GitHub",
                        info = REPOSITORY_URL,
                        image = R.drawable.ic_github,
                        showDivider = true,
                        onClick = {
                            onLinkClick(REPOSITORY_URL)
                        }
                    )
                    SectionInfoItemAbout(
                        name = "Changelog",
                        info = REPOSITORY_RELEASES_URL,
                        image = R.drawable.ic_github,
                        showDivider = false,
                        onClick = {
                            onLinkClick(REPOSITORY_RELEASES_URL)
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.size(16.dp))
            }

            item {
                SectionTitle(
                    title = "Contact", modifier = Modifier.padding(
                        defaultHorizontalPadding
                    )
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.selectedChip,
                            shape = MaterialTheme.shapes.large
                        ),
                ) {
                    // Issues of this fork: problems with the fork must not reach the original developers
                    SectionInfoItemAbout(
                        name = "GitHub Issues (this fork)",
                        info = FORK_ISSUES_URL,
                        image = R.drawable.ic_github,
                        showDivider = false,
                        onClick = {
                            onLinkClick(FORK_ISSUES_URL)
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.size(16.dp))
            }

            item {
                SectionTitle(
                    title = "Support", modifier = Modifier.padding(
                        defaultHorizontalPadding
                    )
                )
            }

            item {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 8.dp)
                        .background(
                            color = CoinTrendTheme.colors.selectedChip,
                            shape = MaterialTheme.shapes.large
                        ),
                ) {
                    SectionInfoItemAbout(
                        name = "Donate",
                        info = REPOSITORY_DONATE_URL,
                        image = R.drawable.ic_donate,
                        showDivider = true,
                        onClick = {
                            onLinkClick(REPOSITORY_DONATE_URL)
                        }
                    )
                    SectionInfoItemAbout(
                        name = "Rate the original app on Google Play",
                        info = "https://play.google.com/store/apps/details?id=$playStoreCoinTrendPackageName",
                        image = R.drawable.ic_google_play,
                        showDivider = false,
                        onClick = {
                            onPlayStoreClick()
                        }
                    )
                }
            }

            item {
                VersionFootnote(modifier = Modifier.fillMaxWidth())
            }

            item {
                Spacer(modifier = Modifier.size(32.dp))
            }

        }
    }
}

/**
 * Number of the last patch of this fork included in the app (e.g. 30 = 0030).
 * Raised by every patch that changes the app (not by documentation-only patches).
 */
private const val FORK_PATCH_LEVEL = 30

/** App version, fork patch level and git commit, e.g. "1.3.5-fork · patch 29 · 77fd229". */
@Composable
private fun VersionFootnote(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val versionName = remember(context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                ).versionName
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0).versionName
            }
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
    }

    Text(
        modifier = modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        text = "Version ${versionName ?: "unknown"} · patch $FORK_PATCH_LEVEL · build ${BuildConfig.GIT_COMMIT}",
        style = MaterialTheme.typography.bodySmall,
        color = CoinTrendTheme.colors.secondaryText,
        textAlign = TextAlign.Center
    )
}

@Composable
private fun CoinTrend(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(
            modifier = Modifier
                .requiredHeight(120.dp),
            contentDescription = "CoinTrend logo icon",
            contentScale = ContentScale.Fit,
            // Vector copy of the launcher icon: painterResource can't draw adaptive icons
            painter = painterResource(id = R.drawable.ic_launcher_square),
        )
        Text(
            modifier = Modifier.padding(top = 2.dp),
            text = "CoinTrend",
            fontSize = MaterialTheme.typography.bodyLarge.lineHeight,
            color = MaterialTheme.colorScheme.onBackground,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
fun SectionInfoItemAbout(
    name: String,
    info: String?,
    image: Int,
    showDivider: Boolean,
    onClick: () -> Unit
) {
    val showInfo by remember {
        derivedStateOf {
            info?.isNotBlank() ?: false
        }
    }

    Row(
        modifier = Modifier
            .clickable { onClick.invoke() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        Image(
            modifier = Modifier
                .size(size = 30.dp)
                .clip(shape = MaterialTheme.shapes.small),
            painter = painterResource(id = image),
            contentDescription = null
        )
        Column {
            Text(
                text = name,
                fontWeight = FontWeight.Bold,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1
            )

            if (showInfo) {
                Spacer(modifier = Modifier.size(2.dp))
                Text(
                    text = info.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    fontWeight = FontWeight.Medium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
    if (showDivider) {
        HorizontalDivider(
            modifier = Modifier
                .padding(horizontal = 8.dp)
                .alpha(.2f),
            color = CoinTrendTheme.colors.primaryText
        )
    }
}