package com.seekerpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seekerpulse.app.data.SolanaTokenRegistry
import com.seekerpulse.app.model.OnChainMintInfo
import com.seekerpulse.app.model.SolanaCluster
import com.seekerpulse.app.model.TokenMarketItem
import com.seekerpulse.app.ui.SeekerPulseUiState
import com.seekerpulse.app.ui.theme.SeekerColors
import com.seekerpulse.app.util.Formatters
import java.util.Locale

@Composable
fun InspectorScreen(
    uiState: SeekerPulseUiState,
    onMintInputChange: (String) -> Unit,
    onInspectMint: (String) -> Unit,
    onSwitchCluster: (SolanaCluster) -> Unit,
) {
    val token = uiState.selectedToken

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (token != null) {
            item {
                TokenValuationCard(token = token)
            }
        }

        item {
            MintQueryCard(
                cluster = uiState.cluster,
                mintInput = uiState.customMintInput,
                isLoading = uiState.isInspectingChain,
                onMintInputChange = onMintInputChange,
                onInspect = { onInspectMint(uiState.customMintInput) },
                onPickPreset = { preset ->
                    val mint = if (uiState.cluster == SolanaCluster.DEVNET) preset.devnetMint else preset.mainnetMint
                    onMintInputChange(mint)
                    onInspectMint(mint)
                },
                onSwitchCluster = onSwitchCluster,
            )
        }

        item {
            OnChainAuditResultCard(
                mintInfo = uiState.onChainMintInfo,
                isLoading = uiState.isInspectingChain,
            )
        }

        if (token != null) {
            item {
                RiskFactorsCard(token = token)
            }
        }
    }
}

@Composable
private fun TokenValuationCard(token: TokenMarketItem) {
    val riskColor = riskLevelColor(token.riskReport.level)
    val ch24Color = if (token.priceChange24hPct >= 0) SeekerColors.SolanaGreen else SeekerColors.RiskHigh
    val ch7dColor = if ((token.priceChange7dPct ?: 0.0) >= 0) SeekerColors.SolanaGreen else SeekerColors.RiskHigh

    Card(
        colors = CardDefaults.cardColors(containerColor = SeekerColors.SurfaceElevated),
        border = BorderStroke(1.dp, SeekerColors.Border),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${token.name} (${token.symbol})",
                        color = SeekerColors.TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "CoinGecko ID: ${token.id}",
                        color = SeekerColors.TextSecondary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Surface(
                    color = riskColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, riskColor),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "Score ${token.riskReport.score}/100",
                        color = riskColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Text(
                    text = Formatters.formatUsdPrice(token.currentPrice),
                    color = SeekerColors.TextPrimary,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                )
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "24h ${Formatters.formatPercent(token.priceChange24hPct)}",
                        color = ch24Color,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = "7d ${Formatters.formatPercent(token.priceChange7dPct)}",
                        color = ch7dColor,
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                MetricBox("Market Cap", Formatters.formatCompactUsd(token.marketCap), Modifier.weight(1f))
                MetricBox("FDV", Formatters.formatCompactUsd(token.fullyDilutedValuation), Modifier.weight(1f))
                MetricBox("24h Vol", Formatters.formatCompactUsd(token.totalVolume24h), Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val liqRatio = String.format(Locale.US, "%.2f%%", token.riskReport.liquidityToMcapRatio * 100.0)
                val fdvMultiple = String.format(Locale.US, "%.2fx", token.riskReport.fdvToMcapRatio)
                val rangePct = String.format(Locale.US, "%.1f%%", token.riskReport.intradayRangePct)
                MetricBox("Liq / MCap", liqRatio, Modifier.weight(1f))
                MetricBox("FDV / MCap", fdvMultiple, Modifier.weight(1f))
                MetricBox("24h Range", rangePct, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricBox(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, color = SeekerColors.TextSecondary, fontSize = 11.sp)
        Text(
            text = value,
            color = SeekerColors.TextPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun MintQueryCard(
    cluster: SolanaCluster,
    mintInput: String,
    isLoading: Boolean,
    onMintInputChange: (String) -> Unit,
    onInspect: () -> Unit,
    onPickPreset: (SolanaTokenRegistry.QuickMintPreset) -> Unit,
    onSwitchCluster: (SolanaCluster) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
        border = BorderStroke(1.dp, SeekerColors.Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "SOLANA RPC MINT INSPECTOR",
                    color = SeekerColors.SolanaPurple,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SolanaCluster.entries.forEach { target ->
                        val active = target == cluster
                        Surface(
                            color = if (active) SeekerColors.SolanaGreen.copy(alpha = 0.2f) else SeekerColors.SurfaceElevated,
                            border = BorderStroke(
                                1.dp,
                                if (active) SeekerColors.SolanaGreen else SeekerColors.Border,
                            ),
                            shape = RoundedCornerShape(8.dp),
                            onClick = { onSwitchCluster(target) },
                        ) {
                            Text(
                                text = target.shortLabel,
                                color = if (active) SeekerColors.SolanaGreen else SeekerColors.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SolanaTokenRegistry.presets.forEach { preset ->
                    AssistChip(
                        onClick = { onPickPreset(preset) },
                        label = { Text(preset.symbol, fontSize = 12.sp) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = SeekerColors.SurfaceElevated,
                            labelColor = SeekerColors.TextPrimary,
                        ),
                    )
                }
            }

            OutlinedTextField(
                value = mintInput,
                onValueChange = onMintInputChange,
                label = { Text("SPL Token Mint Address (Base58)") },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SeekerColors.SolanaGreen,
                    unfocusedBorderColor = SeekerColors.Border,
                    focusedTextColor = SeekerColors.TextPrimary,
                    unfocusedTextColor = SeekerColors.TextPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Button(
                onClick = onInspect,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SeekerColors.SolanaGreen,
                    contentColor = SeekerColors.Background,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = SeekerColors.Background,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = "Query Solana RPC getAccountInfo (jsonParsed)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun OnChainAuditResultCard(mintInfo: OnChainMintInfo?, isLoading: Boolean) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
        border = BorderStroke(1.dp, SeekerColors.Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "ON-CHAIN SPL AUTHORITY AUDIT",
                color = SeekerColors.CyanAccent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )

            if (isLoading && mintInfo == null) {
                Text("Querying Solana RPC...", color = SeekerColors.TextSecondary, fontSize = 13.sp)
            } else if (mintInfo == null) {
                Text("Select a token or enter a Mint address above.", color = SeekerColors.TextSecondary, fontSize = 13.sp)
            } else if (mintInfo.errorMessage != null) {
                Text(
                    text = "RPC Notice (${mintInfo.cluster.displayName}): ${mintInfo.errorMessage}",
                    color = SeekerColors.RiskElevated,
                    fontSize = 13.sp,
                )
                Text(
                    text = "Mint: ${mintInfo.mintAddress}",
                    color = SeekerColors.TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            } else {
                AuditRow("Cluster", mintInfo.cluster.displayName, SeekerColors.TextPrimary)
                AuditRow("Mint Address", Formatters.shortenAddress(mintInfo.mintAddress, 8, 8), SeekerColors.TextPrimary)
                AuditRow(
                    "Total Supply",
                    "${Formatters.formatSupply(mintInfo.supplyRaw, mintInfo.decimals)} (${mintInfo.decimals} dec)",
                    SeekerColors.TextPrimary,
                )
                AuditRow(
                    "Mint Authority",
                    if (mintInfo.isMintRenounced) "Renounced (Immutable ✓)" else "Active: ${Formatters.shortenAddress(mintInfo.mintAuthority.orEmpty())}",
                    if (mintInfo.isMintRenounced) SeekerColors.SolanaGreen else SeekerColors.RiskHigh,
                )
                AuditRow(
                    "Freeze Authority",
                    if (mintInfo.isFreezeRenounced) "Renounced (Safe ✓)" else "Active: ${Formatters.shortenAddress(mintInfo.freezeAuthority.orEmpty())}",
                    if (mintInfo.isFreezeRenounced) SeekerColors.SolanaGreen else SeekerColors.RiskElevated,
                )
            }
        }
    }
}

@Composable
private fun AuditRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = SeekerColors.TextSecondary, fontSize = 12.sp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            color = valueColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun RiskFactorsCard(token: TokenMarketItem) {
    Card(
        colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
        border = BorderStroke(1.dp, SeekerColors.Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "MULTI-FACTOR RISK BREAKDOWN",
                color = SeekerColors.SolanaGreen,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Text(
                text = token.riskReport.summary,
                color = SeekerColors.TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
            Spacer(modifier = Modifier.height(2.dp))
            token.riskReport.flags.forEach { flag ->
                Text(
                    text = "• $flag",
                    color = SeekerColors.TextSecondary,
                    fontSize = 12.sp,
                )
            }
        }
    }
}
