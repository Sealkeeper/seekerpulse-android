package com.seekerpulse.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.seekerpulse.app.model.SolanaCluster
import com.seekerpulse.app.ui.AppTab
import com.seekerpulse.app.ui.MainViewModel
import com.seekerpulse.app.ui.components.SettingsDialog
import com.seekerpulse.app.ui.screens.InspectorScreen
import com.seekerpulse.app.ui.screens.RadarScreen
import com.seekerpulse.app.ui.screens.WalletScreen
import com.seekerpulse.app.ui.theme.SeekerColors
import com.seekerpulse.app.ui.theme.SeekerPulseTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val activityResultSender = ActivityResultSender(this)

        setContent {
            SeekerPulseTheme {
                SeekerPulseRoot(
                    viewModel = viewModel,
                    activityResultSender = activityResultSender,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeekerPulseRoot(
    viewModel: MainViewModel,
    activityResultSender: ActivityResultSender,
) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.showSettingsDialog) {
        SettingsDialog(
            initialApiKey = uiState.coinGeckoApiKey,
            initialUsePro = uiState.useProEndpoint,
            onDismiss = { viewModel.openSettings(false) },
            onSave = { key, pro -> viewModel.saveSettings(key, pro) },
        )
    }

    Scaffold(
        containerColor = SeekerColors.Background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = SeekerColors.Surface,
                    titleContentColor = SeekerColors.TextPrimary,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                text = "SeekerPulse",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = SeekerColors.TextPrimary,
                            )
                            Text(
                                text = "Solana Token & Risk Radar",
                                fontSize = 11.sp,
                                color = SeekerColors.SolanaGreen,
                            )
                        }
                    }
                },
                actions = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Surface(
                            color = if (uiState.cluster == SolanaCluster.DEVNET) {
                                SeekerColors.SolanaPurple.copy(alpha = 0.25f)
                            } else {
                                SeekerColors.SolanaGreen.copy(alpha = 0.18f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.cluster == SolanaCluster.DEVNET) {
                                    SeekerColors.SolanaPurple
                                } else {
                                    SeekerColors.SolanaGreen
                                },
                            ),
                            shape = RoundedCornerShape(999.dp),
                            onClick = {
                                val next = if (uiState.cluster == SolanaCluster.MAINNET) {
                                    SolanaCluster.DEVNET
                                } else {
                                    SolanaCluster.MAINNET
                                }
                                viewModel.switchCluster(next)
                            },
                        ) {
                            Text(
                                text = uiState.cluster.shortLabel,
                                color = SeekerColors.TextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                        IconButton(onClick = { viewModel.openSettings(true) }) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Settings",
                                tint = SeekerColors.TextSecondary,
                            )
                        }
                    }
                },
            )
        },
        bottomBar = {
            NavigationBar(containerColor = SeekerColors.Surface) {
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.RADAR,
                    onClick = { viewModel.selectTab(AppTab.RADAR) },
                    icon = { Icon(Icons.Default.Radar, contentDescription = "Radar Tab") },
                    label = { Text(AppTab.RADAR.label, fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SeekerColors.SolanaGreen,
                        selectedTextColor = SeekerColors.SolanaGreen,
                        indicatorColor = SeekerColors.SolanaGreen.copy(alpha = 0.15f),
                        unselectedIconColor = SeekerColors.TextSecondary,
                        unselectedTextColor = SeekerColors.TextSecondary,
                    ),
                )
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.INSPECTOR,
                    onClick = { viewModel.selectTab(AppTab.INSPECTOR) },
                    icon = { Icon(Icons.Default.QueryStats, contentDescription = "Inspector Tab") },
                    label = { Text(AppTab.INSPECTOR.label, fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SeekerColors.SolanaGreen,
                        selectedTextColor = SeekerColors.SolanaGreen,
                        indicatorColor = SeekerColors.SolanaGreen.copy(alpha = 0.15f),
                        unselectedIconColor = SeekerColors.TextSecondary,
                        unselectedTextColor = SeekerColors.TextSecondary,
                    ),
                )
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.WALLET,
                    onClick = { viewModel.selectTab(AppTab.WALLET) },
                    icon = { Icon(Icons.Default.AccountBalanceWallet, contentDescription = "Wallet Tab") },
                    label = { Text(AppTab.WALLET.label, fontSize = 12.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = SeekerColors.SolanaGreen,
                        selectedTextColor = SeekerColors.SolanaGreen,
                        indicatorColor = SeekerColors.SolanaGreen.copy(alpha = 0.15f),
                        unselectedIconColor = SeekerColors.TextSecondary,
                        unselectedTextColor = SeekerColors.TextSecondary,
                    ),
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState.activeTab) {
                AppTab.RADAR -> RadarScreen(
                    uiState = uiState,
                    onSearchChange = viewModel::setSearchQuery,
                    onFilterChange = viewModel::setRadarFilter,
                    onRefresh = { viewModel.refreshMarkets(forceRefresh = true) },
                    onToggleWatchlist = viewModel::toggleWatchlist,
                    onSelectToken = viewModel::openTokenInspector,
                )

                AppTab.INSPECTOR -> InspectorScreen(
                    uiState = uiState,
                    onMintInputChange = viewModel::updateMintInput,
                    onInspectMint = { mint -> viewModel.inspectTokenMint(mint) },
                    onSwitchCluster = viewModel::switchCluster,
                )

                AppTab.WALLET -> WalletScreen(
                    uiState = uiState,
                    onConnectWallet = { viewModel.connectWallet(activityResultSender) },
                    onSignVerification = {
                        viewModel.signVerificationMessage(activityResultSender, isWatchlistSync = false)
                    },
                    onWatchlistSync = {
                        viewModel.signVerificationMessage(activityResultSender, isWatchlistSync = true)
                    },
                    onDisconnect = { viewModel.disconnectWallet(activityResultSender) },
                    onSwitchCluster = viewModel::switchCluster,
                )
            }
        }
    }
}
