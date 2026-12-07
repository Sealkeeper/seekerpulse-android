package com.seekerpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seekerpulse.app.model.SolanaCluster
import com.seekerpulse.app.ui.SeekerPulseUiState
import com.seekerpulse.app.ui.theme.SeekerColors
import com.seekerpulse.app.util.Formatters
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun WalletScreen(
    uiState: SeekerPulseUiState,
    onConnectWallet: () -> Unit,
    onSignVerification: () -> Unit,
    onWatchlistSync: () -> Unit,
    onDisconnect: () -> Unit,
    onSwitchCluster: (SolanaCluster) -> Unit,
) {
    val wallet = uiState.walletState

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SeekerColors.SurfaceElevated),
                border = BorderStroke(
                    1.dp,
                    if (wallet.isConnected) SeekerColors.SolanaGreen else SeekerColors.Border,
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "SEEKER MOBILE WALLET VAULT",
                                color = SeekerColors.SolanaGreen,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            Text(
                                text = if (wallet.isConnected) "MWA 2.0 Authorized" else "Wallet Disconnected",
                                color = SeekerColors.TextPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Surface(
                            color = if (wallet.isConnected) {
                                SeekerColors.SolanaGreen.copy(alpha = 0.2f)
                            } else {
                                SeekerColors.Surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (wallet.isConnected) SeekerColors.SolanaGreen else SeekerColors.Border,
                            ),
                            shape = RoundedCornerShape(999.dp),
                        ) {
                            Text(
                                text = uiState.cluster.shortLabel,
                                color = if (wallet.isConnected) SeekerColors.SolanaGreen else SeekerColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SolanaCluster.entries.forEach { cluster ->
                            val selected = uiState.cluster == cluster
                            Surface(
                                color = if (selected) SeekerColors.SolanaPurple.copy(alpha = 0.25f) else SeekerColors.Surface,
                                border = BorderStroke(1.dp, if (selected) SeekerColors.SolanaPurple else SeekerColors.Border),
                                shape = RoundedCornerShape(8.dp),
                                onClick = { onSwitchCluster(cluster) },
                            ) {
                                Text(
                                    text = cluster.displayName,
                                    color = if (selected) SeekerColors.TextPrimary else SeekerColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    if (wallet.isConnected) {
                        Surface(
                            color = SeekerColors.Surface,
                            border = BorderStroke(1.dp, SeekerColors.Border),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "Connected Public Key (Base58)",
                                    color = SeekerColors.TextSecondary,
                                    fontSize = 11.sp,
                                )
                                Text(
                                    text = wallet.publicKeyBase58,
                                    color = SeekerColors.SolanaGreen,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Label: ${wallet.accountLabel.ifBlank { "Seeker Account" }}",
                                        color = SeekerColors.TextSecondary,
                                        fontSize = 12.sp,
                                    )
                                    val balStr = wallet.solBalance?.let {
                                        String.format(Locale.US, "%.4f SOL", it)
                                    } ?: "Fetching..."
                                    Text(
                                        text = balStr,
                                        color = SeekerColors.TextPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = wallet.statusMessage,
                        color = SeekerColors.TextSecondary,
                        fontSize = 12.sp,
                    )
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onConnectWallet,
                    enabled = !wallet.isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SeekerColors.SolanaGreen,
                        contentColor = SeekerColors.Background,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    if (wallet.isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = SeekerColors.Background,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountBalanceWallet,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Connect Mobile Wallet (MWA)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }

                Button(
                    onClick = onSignVerification,
                    enabled = !wallet.isBusy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SeekerColors.SolanaPurple,
                        contentColor = SeekerColors.TextPrimary,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Verification Message (MWA)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                    )
                }

                OutlinedButton(
                    onClick = onWatchlistSync,
                    enabled = !wallet.isBusy,
                    border = BorderStroke(1.dp, SeekerColors.CyanAccent),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SeekerColors.CyanAccent),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Watchlist Sync (${uiState.watchlistIds.size} Tokens)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }

                if (wallet.isConnected) {
                    OutlinedButton(
                        onClick = onDisconnect,
                        enabled = !wallet.isBusy,
                        border = BorderStroke(1.dp, SeekerColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SeekerColors.TextSecondary),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Disconnect Session", fontSize = 13.sp)
                    }
                }
            }
        }

        if (wallet.lastSignatureBase58.isNotBlank()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
                    border = BorderStroke(1.dp, SeekerColors.SolanaGreen),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SeekerColors.SolanaGreen,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "MWA SIGNATURE RECEIPT VERIFIED",
                                color = SeekerColors.SolanaGreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Text(
                            text = "Signed Message",
                            color = SeekerColors.TextSecondary,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = wallet.lastSignedMessage,
                            color = SeekerColors.TextPrimary,
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                        )

                        Text(
                            text = "Ed25519 Signature (Base58)",
                            color = SeekerColors.TextSecondary,
                            fontSize = 11.sp,
                        )
                        Text(
                            text = wallet.lastSignatureBase58,
                            color = SeekerColors.CyanAccent,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                        )

                        if (wallet.lastSyncEpochMs != null) {
                            val formattedTime = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
                                .format(Date(wallet.lastSyncEpochMs))
                            Text(
                                text = "Attested at: $formattedTime • Signer: ${Formatters.shortenAddress(wallet.publicKeyBase58)}",
                                color = SeekerColors.TextSecondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
                border = BorderStroke(1.dp, SeekerColors.Border),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "WATCHLIST TOKENS (${uiState.watchlistIds.size})",
                        color = SeekerColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val watchedTokens = uiState.tokens.filter { uiState.watchlistIds.contains(it.id) }
                    if (watchedTokens.isEmpty()) {
                        Text(
                            text = "Star tokens in Radar to include them in Watchlist Sync attestations.",
                            color = SeekerColors.TextSecondary,
                            fontSize = 12.sp,
                        )
                    } else {
                        watchedTokens.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${item.symbol} (${item.name})",
                                    color = SeekerColors.TextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "${Formatters.formatUsdPrice(item.currentPrice)} • Risk ${item.riskReport.score}",
                                    color = SeekerColors.SolanaGreen,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
