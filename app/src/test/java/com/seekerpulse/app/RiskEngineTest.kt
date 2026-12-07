package com.seekerpulse.app

import com.seekerpulse.app.domain.RiskEngine
import com.seekerpulse.app.model.OnChainMintInfo
import com.seekerpulse.app.model.RiskLevel
import com.seekerpulse.app.model.SolanaCluster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskEngineTest {

    @Test
    fun `deep liquidity and low dilution yields LOW risk`() {
        val report = RiskEngine.evaluate(
            marketCap = 10_000_000_000.0,
            fdv = 11_000_000_000.0,
            totalVolume24h = 800_000_000.0,
            priceChange24hPct = 2.5,
            high24h = 103.0,
            low24h = 98.0,
            currentPrice = 101.0,
        )
        assertEquals(RiskLevel.LOW, report.level)
        assertTrue(report.score < 28)
    }

    @Test
    fun `thin liquidity plus extreme FDV and active authorities yields HIGH risk`() {
        val activeMintInfo = OnChainMintInfo(
            mintAddress = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
            cluster = SolanaCluster.MAINNET,
            supplyRaw = "1000000000",
            decimals = 6,
            mintAuthority = "Auth1111111111111111111111111111111111111111",
            freezeAuthority = "Frz1111111111111111111111111111111111111111",
            isInitialized = true,
            fetchedAtEpochMs = 1_700_000_000_000L,
        )

        val report = RiskEngine.evaluate(
            marketCap = 5_000_000.0,
            fdv = 45_000_000.0,
            totalVolume24h = 20_000.0,
            priceChange24hPct = -42.0,
            high24h = 1.6,
            low24h = 0.7,
            currentPrice = 0.9,
            onChainMintInfo = activeMintInfo,
        )

        assertEquals(RiskLevel.HIGH, report.level)
        assertTrue(report.score >= 70)
        assertTrue(report.flags.any { it.contains("Mint Authority") })
        assertTrue(report.flags.any { it.contains("Freeze Authority") })
    }
}
