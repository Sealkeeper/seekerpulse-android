package com.seekerpulse.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seekerpulse.app.model.DataSourceMode
import com.seekerpulse.app.model.RadarFilter
import com.seekerpulse.app.model.RiskLevel
import com.seekerpulse.app.model.TokenMarketItem
import com.seekerpulse.app.ui.SeekerPulseUiState
import com.seekerpulse.app.ui.theme.SeekerColors
import com.seekerpulse.app.util.Formatters
import java.util.Locale

@Composable
fun RadarScreen(
    uiState: SeekerPulseUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (RadarFilter) -> Unit,
    onRefresh: () -> Unit,
    onToggleWatchlist: (String) -> Unit,
    onSelectToken: (TokenMarketItem) -> Unit,
) {
    val tokens = uiState.filteredTokens
    val avgRisk = if (uiState.tokens.isNotEmpty()) {
        uiState.tokens.map { it.riskReport.score }.average().toInt()
    } else {
        0
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            MarketPulseSummaryCard(
                totalTokens = uiState.tokens.size,
                avgRiskScore = avgRisk,
                watchlistCount = uiState.watchlistIds.size,
                sourceMode = uiState.dataSourceMode,
                warningMessage = uiState.marketWarning,
                isLoading = uiState.isLoadingMarkets,
                onRefresh = onRefresh,
            )
        }

        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search symbol, name, or mint...", fontSize = 13.sp) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Search",
                        tint = SeekerColors.TextSecondary,
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = SeekerColors.SolanaGreen,
                    unfocusedBorderColor = SeekerColors.Border,
                    focusedContainerColor = SeekerColors.Surface,
                    unfocusedContainerColor = SeekerColors.Surface,
                    focusedTextColor = SeekerColors.TextPrimary,
                    unfocusedTextColor = SeekerColors.TextPrimary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RadarFilter.entries.forEach { filter ->
                    val selected = uiState.radarFilter == filter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = {
                            Text(
                                text = filter.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SeekerColors.SolanaPurple.copy(alpha = 0.25f),
                            selectedLabelColor = SeekerColors.SolanaGreen,
                            containerColor = SeekerColors.Surface,
                            labelColor = SeekerColors.TextSecondary,
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = SeekerColors.Border,
                            selectedBorderColor = SeekerColors.SolanaPurple,
                        ),
                    )
                }
            }
        }

        if (uiState.isLoadingMarkets && uiState.tokens.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = SeekerColors.SolanaGreen)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Fetching Solana Ecosystem Radar...",
                            color = SeekerColors.TextSecondary,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
        } else if (tokens.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
                    border = BorderStroke(1.dp, SeekerColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No Solana tokens match the current filter.",
                        color = SeekerColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(tokens, key = { it.id }) { token ->
                TokenRadarCard(
                    token = token,
                    isWatchlisted = uiState.watchlistIds.contains(token.id),
                    onToggleWatchlist = { onToggleWatchlist(token.id) },
                    onClick = { onSelectToken(token) },
                )
            }
        }

        item {
            Text(
                text = "Market data provided by CoinGecko API • Tap any token for SPL Mint RPC audit",
                color = SeekerColors.TextSecondary,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun MarketPulseSummaryCard(
    totalTokens: Int,
    avgRiskScore: Int,
    watchlistCount: Int,
    sourceMode: DataSourceMode,
    warningMessage: String?,
    isLoading: Boolean,
    onRefresh: () -> Unit,
) {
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
                        text = "SOLANA RISK RADAR",
                        color = SeekerColors.SolanaGreen,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        text = sourceMode.label,
                        color = SeekerColors.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                IconButton(onClick = onRefresh, enabled = !isLoading) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = SeekerColors.SolanaGreen,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh CoinGecko Data",
                            tint = SeekerColors.SolanaGreen,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                SummaryStat(label = "Tracked", value = "$totalTokens", modifier = Modifier.weight(1f))
                SummaryStat(label = "Avg Risk", value = "$avgRiskScore/100", modifier = Modifier.weight(1f))
                SummaryStat(label = "Watchlist", value = "$watchlistCount", modifier = Modifier.weight(1f))
            }

            if (!warningMessage.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = warningMessage,
                    color = SeekerColors.RiskElevated,
                    fontSize = 11.sp,
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, color = SeekerColors.TextSecondary, fontSize = 11.sp)
        Text(
            text = value,
            color = SeekerColors.TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun TokenRadarCard(
    token: TokenMarketItem,
    isWatchlisted: Boolean,
    onToggleWatchlist: () -> Unit,
    onClick: () -> Unit,
) {
    val riskColor = riskLevelColor(token.riskReport.level)
    val changeColor = if (token.priceChange24hPct >= 0.0) SeekerColors.SolanaGreen else SeekerColors.RiskHigh

    Card(
        colors = CardDefaults.cardColors(containerColor = SeekerColors.Surface),
        border = BorderStroke(1.dp, SeekerColors.Border),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleWatchlist,
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = if (isWatchlisted) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle Watchlist ${token.symbol}",
                        tint = if (isWatchlisted) SeekerColors.RiskElevated else SeekerColors.TextSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = token.symbol,
                            color = SeekerColors.TextPrimary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        )
                        if (token.marketCapRank != null) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "#${token.marketCapRank}",
                                color = SeekerColors.TextSecondary,
                                fontSize = 11.sp,
                            )
                        }
                    }
                    Text(
                        text = token.name,
                        color = SeekerColors.TextSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.formatUsdPrice(token.currentPrice),
                        color = SeekerColors.TextPrimary,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 15.sp,
                    )
                    Text(
                        text = "24h ${Formatters.formatPercent(token.priceChange24hPct)}",
                        color = changeColor,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "MCap ${Formatters.formatCompactUsd(token.marketCap)} • Vol ${Formatters.formatCompactUsd(token.totalVolume24h)}",
                    color = SeekerColors.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = riskColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, riskColor.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = "Risk ${token.riskReport.score} • ${token.riskReport.level.label}",
                        color = riskColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { (token.riskReport.score / 100f).coerceIn(0.05f, 1f) },
                color = riskColor,
                trackColor = SeekerColors.SurfaceElevated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val liqPct = String.format(Locale.US, "%.1f%%", token.riskReport.liquidityToMcapRatio * 100.0)
                val fdvX = String.format(Locale.US, "%.2fx", token.riskReport.fdvToMcapRatio)
                Text(
                    text = "Liq/MCap: $liqPct • FDV/MCap: $fdvX",
                    color = SeekerColors.TextSecondary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "Inspect →",
                    color = SeekerColors.SolanaGreen,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

fun riskLevelColor(level: RiskLevel): Color = when (level) {
    RiskLevel.LOW -> SeekerColors.RiskLow
    RiskLevel.MODERATE -> SeekerColors.RiskModerate
    RiskLevel.ELEVATED -> SeekerColors.RiskElevated
    RiskLevel.HIGH -> SeekerColors.RiskHigh
}
