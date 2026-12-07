package com.seekerpulse.app.data

import com.seekerpulse.app.model.SolanaCluster

/**
 * Verified SPL Token Mint addresses for major CoinGecko Solana ecosystem assets.
 * Used to link market telemetry to live Solana RPC getAccountInfo(jsonParsed) checks.
 */
object SolanaTokenRegistry {

    data class QuickMintPreset(
        val symbol: String,
        val coinGeckoId: String,
        val mainnetMint: String,
        val devnetMint: String,
    )

    val presets: List<QuickMintPreset> = listOf(
        QuickMintPreset(
            symbol = "JUP",
            coinGeckoId = "jupiter-exchange-solana",
            mainnetMint = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
            devnetMint = "4zMMC9srt5Ri5X14GAgXhaHii3GnPAEERYPJgZJDncDU",
        ),
        QuickMintPreset(
            symbol = "BONK",
            coinGeckoId = "bonk",
            mainnetMint = "DezXAZ8z7PnrnRJjz3wXBoRgixCa6xjnB7YaB1pPB263",
            devnetMint = "Gh9ZwEmdLJ8DscKNTkTqPbNwLNNBjuSzaG9Vp2KGtKJr",
        ),
        QuickMintPreset(
            symbol = "WIF",
            coinGeckoId = "dogwifcoin",
            mainnetMint = "EKpQGSJtjMFqKZ9KQanSqYXRcF8fBopzLHYxdM65zcjm",
            devnetMint = "So11111111111111111111111111111111111111112",
        ),
        QuickMintPreset(
            symbol = "JTO",
            coinGeckoId = "jito-governance-token",
            mainnetMint = "jtojtomepa8beP8AuQc6eXt5FriJwfFMwQx2v2f9mCL",
            devnetMint = "4zMMC9srt5Ri5X14GAgXhaHii3GnPAEERYPJgZJDncDU",
        ),
        QuickMintPreset(
            symbol = "PYTH",
            coinGeckoId = "pyth-network",
            mainnetMint = "HZ1JovNiVvGrGNiiYvEozEVgZ58xaU3RKwX8eACQBCt3",
            devnetMint = "So11111111111111111111111111111111111111112",
        ),
        QuickMintPreset(
            symbol = "RAY",
            coinGeckoId = "raydium",
            mainnetMint = "4k3Dyjzvzp8eMZWUXbBCjEvwSkkk59S5iCNLY3QrkX6R",
            devnetMint = "Gh9ZwEmdLJ8DscKNTkTqPbNwLNNBjuSzaG9Vp2KGtKJr",
        ),
    )

    private val extraCoinGeckoToMainnetMint = mapOf(
        "solana" to "So11111111111111111111111111111111111111112",
        "usd-coin" to "EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v",
        "tether" to "Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB",
        "orca" to "orcaEKTdK7LKz57vaAYr9QeNsVEPfiu6QeMU1kektZE",
        "render-token" to "rndrizKT3MK1iimdxRdWabcF7Zg7AR5T4nud4EkHBof",
        "helium" to "hntyVP6YFm1Hg25TN9WGLqM12b8TQmcknKrdu1oxWux",
        "popcat" to "7GCihgDB8fe6KNjn2MYtkzZcRjQy3t9GHdC8uHYmW2hr",
        "drift-protocol" to "DriFtupJYLTosbwoN8koMbEYSx54aFAVLddWsbksjwg7",
        "marinade" to "MNDEFzGvMt87ueuHvVU9VcTqsAP5b3fTGPsHuuPA5ey",
        "tensor" to "TNSRxcUxoT9xBG3de7PiJyTDYu7kskLqcpddxnEJAS6",
        "pudgy-penguins" to "2zMMhcVQEXDtdE6vsFS7S7D5oUodfJHE8vd1gnBouauv",
        "official-trump" to "6p6xgHyF7AeE6TZkSmFsko444wqoP15icUSqi2jfGiPN",
    )

    fun resolveMintAddress(coinGeckoId: String, cluster: SolanaCluster = SolanaCluster.MAINNET): String? {
        val preset = presets.firstOrNull { it.coinGeckoId == coinGeckoId }
        if (preset != null) {
            return if (cluster == SolanaCluster.DEVNET) preset.devnetMint else preset.mainnetMint
        }
        return if (cluster == SolanaCluster.MAINNET) {
            extraCoinGeckoToMainnetMint[coinGeckoId]
        } else {
            // Devnet fallback test SPL mint (Devnet USDC) when inspecting non-preset tokens on Devnet
            extraCoinGeckoToMainnetMint[coinGeckoId]?.let { "4zMMC9srt5Ri5X14GAgXhaHii3GnPAEERYPJgZJDncDU" }
        }
    }
}
