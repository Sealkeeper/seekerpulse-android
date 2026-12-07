package com.seekerpulse.app.domain

import com.seekerpulse.app.model.OnChainMintInfo
import com.seekerpulse.app.model.RiskLevel
import com.seekerpulse.app.model.RiskReport
import kotlin.math.abs

/**
 * Multi-factor Solana token risk & liquidity scoring engine.
 * Combines CoinGecko market structure metrics with optional on-chain SPL Mint authority checks.
 */
object RiskEngine {

    /**
     * Computes a 0..100 risk score (0 = safest, 100 = highest risk).
     */
    fun evaluate(
        marketCap: Double,
        fdv: Double,
        totalVolume24h: Double,
        priceChange24hPct: Double,
        high24h: Double,
        low24h: Double,
        currentPrice: Double,
        onChainMintInfo: OnChainMintInfo? = null,
    ): RiskReport {
        val flags = mutableListOf<String>()
        var score = 12 // baseline market risk for crypto assets

        // 1. Liquidity-to-MCap Ratio (healthy spot range ~ 0.04 .. 1.50)
        val liqRatio = if (marketCap > 0.0) totalVolume24h / marketCap else 0.0
        when {
            marketCap <= 0.0 -> {
                score += 22
                flags += "Unverified market cap"
            }
            liqRatio < 0.01 -> {
                score += 26
                flags += "Thin liquidity (Vol/MCap < 1%)"
            }
            liqRatio < 0.03 -> {
                score += 14
                flags += "Moderate liquidity depth (Vol/MCap < 3%)"
            }
            liqRatio > 3.5 -> {
                score += 18
                flags += "Abnormal turnover spike (Vol/MCap > 3.5x)"
            }
        }

        // 2. FDV / MCap Dilution Overhang
        val fdvRatio = if (marketCap > 0.0 && fdv > 0.0) fdv / marketCap else 1.0
        when {
            fdvRatio > 6.0 -> {
                score += 24
                flags += "Severe FDV dilution (> 6x MCap)"
            }
            fdvRatio > 3.0 -> {
                score += 14
                flags += "Elevated token unlock overhang (> 3x FDV/MCap)"
            }
            fdvRatio > 1.8 -> {
                score += 6
                flags += "Moderate future supply emissions"
            }
        }

        // 3. 24h Volatility & Intraday Range Spike
        val absVol24h = abs(priceChange24hPct)
        val intradayRange = if (currentPrice > 0.0 && high24h >= low24h) {
            ((high24h - low24h) / currentPrice) * 100.0
        } else {
            absVol24h
        }

        when {
            absVol24h >= 35.0 || intradayRange >= 50.0 -> {
                score += 24
                flags += "Extreme 24h volatility spike"
            }
            absVol24h >= 18.0 || intradayRange >= 25.0 -> {
                score += 14
                flags += "Elevated intraday swing"
            }
            absVol24h >= 8.0 -> {
                score += 6
            }
        }

        // 4. On-Chain SPL Mint / Freeze Authority Audit
        if (onChainMintInfo != null && onChainMintInfo.errorMessage == null) {
            if (!onChainMintInfo.isMintRenounced) {
                score += 16
                flags += "Active Mint Authority (supply can inflate)"
            }
            if (!onChainMintInfo.isFreezeRenounced) {
                score += 14
                flags += "Active Freeze Authority (accounts can be frozen)"
            }
        }

        val clamped = score.coerceIn(0, 100)
        val level = when {
            clamped >= 70 -> RiskLevel.HIGH
            clamped >= 48 -> RiskLevel.ELEVATED
            clamped >= 28 -> RiskLevel.MODERATE
            else -> RiskLevel.LOW
        }

        if (flags.isEmpty()) {
            flags += "Healthy spot depth & low dilution profile"
        }

        val summary = when (level) {
            RiskLevel.LOW -> "Deep liquidity and controlled supply structure."
            RiskLevel.MODERATE -> "Balanced profile; monitor intraday swings."
            RiskLevel.ELEVATED -> "Thin depth, unlock overhang, or volatility warning."
            RiskLevel.HIGH -> "High structural risk; inspect on-chain authorities."
        }

        return RiskReport(
            score = clamped,
            level = level,
            liquidityToMcapRatio = liqRatio,
            fdvToMcapRatio = fdvRatio,
            volatility24hPct = absVol24h,
            intradayRangePct = intradayRange,
            flags = flags,
            summary = summary,
        )
    }
}
