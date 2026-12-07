package com.seekerpulse.app.model

/** Supported Solana JSON-RPC clusters selectable in SeekerPulse. */
enum class SolanaCluster(
    val displayName: String,
    val shortLabel: String,
    val rpcUrl: String,
    val mwaChain: String,
) {
    DEVNET(
        displayName = "Solana Devnet",
        shortLabel = "DEVNET",
        rpcUrl = "https://api.devnet.solana.com",
        mwaChain = "solana:devnet",
    ),
    MAINNET(
        displayName = "Solana Mainnet-Beta",
        shortLabel = "MAINNET",
        rpcUrl = "https://api.mainnet-beta.solana.com",
        mwaChain = "solana:mainnet",
    ),
}

enum class RiskLevel(val label: String) {
    LOW("Low Risk"),
    MODERATE("Moderate"),
    ELEVATED("Elevated"),
    HIGH("High Risk"),
}

enum class DataSourceMode(val label: String) {
    LIVE("CoinGecko Live"),
    CACHED("Cached Market Data"),
    FALLBACK("Resilience Snapshot"),
}

data class RiskReport(
    val score: Int,
    val level: RiskLevel,
    val liquidityToMcapRatio: Double,
    val fdvToMcapRatio: Double,
    val volatility24hPct: Double,
    val intradayRangePct: Double,
    val flags: List<String>,
    val summary: String,
)

data class TokenMarketItem(
    val id: String,
    val symbol: String,
    val name: String,
    val currentPrice: Double,
    val marketCap: Double,
    val fullyDilutedValuation: Double,
    val totalVolume24h: Double,
    val priceChange24hPct: Double,
    val priceChange7dPct: Double?,
    val high24h: Double,
    val low24h: Double,
    val circulatingSupply: Double,
    val totalSupply: Double,
    val marketCapRank: Int?,
    val mintAddress: String?,
    val riskReport: RiskReport,
)

data class OnChainMintInfo(
    val mintAddress: String,
    val cluster: SolanaCluster,
    val supplyRaw: String,
    val decimals: Int,
    val mintAuthority: String?,
    val freezeAuthority: String?,
    val isInitialized: Boolean,
    val fetchedAtEpochMs: Long,
    val errorMessage: String? = null,
) {
    val isMintRenounced: Boolean get() = mintAuthority.isNullOrBlank()
    val isFreezeRenounced: Boolean get() = freezeAuthority.isNullOrBlank()
}

data class WalletState(
    val isConnected: Boolean = false,
    val publicKeyBase58: String = "",
    val accountLabel: String = "",
    val solBalance: Double? = null,
    val lastSignatureBase58: String = "",
    val lastSignedMessage: String = "",
    val lastSyncEpochMs: Long? = null,
    val isBusy: Boolean = false,
    val statusMessage: String = "Ready to connect a Solana Mobile Wallet via MWA 2.0",
)

enum class RadarFilter(val label: String) {
    ALL("All"),
    WATCHLIST("Watchlist"),
    LOW_RISK("Low Risk"),
    HIGH_RISK("Elevated+"),
}
