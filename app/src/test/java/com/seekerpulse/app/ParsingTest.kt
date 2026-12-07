package com.seekerpulse.app

import com.seekerpulse.app.data.CoinGeckoRepository
import com.seekerpulse.app.data.SolanaRpcClient
import com.seekerpulse.app.model.SolanaCluster
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParsingTest {

    @Test
    fun `parseMarketsJson parses coingecko market payload accurately`() {
        val sampleJson = """
        [
          {
            "id": "jupiter-exchange-solana",
            "symbol": "jup",
            "name": "Jupiter",
            "current_price": 0.95,
            "market_cap": 1280000000,
            "fully_diluted_valuation": 9500000000,
            "total_volume": 210000000,
            "price_change_percentage_24h": 4.25,
            "price_change_percentage_7d_in_currency": 12.10,
            "high_24h": 0.98,
            "low_24h": 0.89,
            "circulating_supply": 1350000000,
            "total_supply": 10000000000,
            "market_cap_rank": 70
          }
        ]
        """.trimIndent()

        val items = CoinGeckoRepository.parseMarketsJson(sampleJson)
        assertEquals(1, items.size)
        val jup = items.first()
        assertEquals("JUP", jup.symbol)
        assertEquals("Jupiter", jup.name)
        assertEquals(0.95, jup.currentPrice, 0.0001)
        assertEquals("JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN", jup.mintAddress)
        assertEquals(12.10, jup.priceChange7dPct!!, 0.01)
    }

    @Test
    fun `parseMintAccountResponse extracts renounced authorities and supply`() {
        val rpcJson = """
        {
          "jsonrpc": "2.0",
          "result": {
            "value": {
              "data": {
                "parsed": {
                  "info": {
                    "decimals": 6,
                    "freezeAuthority": null,
                    "isInitialized": true,
                    "mintAuthority": null,
                    "supply": "9999999999999999"
                  },
                  "type": "mint"
                },
                "program": "spl-token"
              }
            }
          },
          "id": 1
        }
        """.trimIndent()

        val info = SolanaRpcClient.parseMintAccountResponse(
            mintAddress = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
            cluster = SolanaCluster.MAINNET,
            jsonText = rpcJson,
            nowMs = 1_700_000_000_000L,
        )

        assertNull(info.errorMessage)
        assertTrue(info.isMintRenounced)
        assertTrue(info.isFreezeRenounced)
        assertEquals(6, info.decimals)
        assertEquals("9999999999999999", info.supplyRaw)
    }

    @Test
    fun `parseBalanceResponse converts lamports to SOL`() {
        val rpcBalanceJson = """
        {"jsonrpc":"2.0","result":{"context":{"slot":123},"value":2500000000},"id":1}
        """.trimIndent()

        val sol = SolanaRpcClient.parseBalanceResponse(rpcBalanceJson)
        assertEquals(2.5, sol, 0.00001)
        assertFalse(sol.isNaN())
    }
}
