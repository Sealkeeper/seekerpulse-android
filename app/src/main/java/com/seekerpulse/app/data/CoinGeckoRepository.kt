package com.seekerpulse.app.data

import com.seekerpulse.app.domain.RiskEngine
import com.seekerpulse.app.model.DataSourceMode
import com.seekerpulse.app.model.SolanaCluster
import com.seekerpulse.app.model.TokenMarketItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.util.concurrent.TimeUnit

data class MarketFetchResult(
    val tokens: List<TokenMarketItem>,
    val sourceMode: DataSourceMode,
    val fetchedAtEpochMs: Long,
    val warningMessage: String? = null,
)

/**
 * Fetches Solana ecosystem market data from CoinGecko REST API v3 with retry,
 * 60-second local cache, optional user-provided Demo/Pro API key, and graceful fallback.
 */
class CoinGeckoRepository(
    private val settingsStore: SettingsStore,
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {
    suspend fun fetchSolanaMarkets(forceRefresh: Boolean = false): MarketFetchResult =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val cachedJson = settingsStore.getCachedMarketJson()
            val cachedTs = settingsStore.getCachedMarketTimestampMs()

            if (!forceRefresh && !cachedJson.isNullOrBlank() && (now - cachedTs) < CACHE_TTL_MS) {
                val parsed = parseMarketsJson(cachedJson)
                if (parsed.isNotEmpty()) {
                    return@withContext MarketFetchResult(
                        tokens = parsed,
                        sourceMode = DataSourceMode.CACHED,
                        fetchedAtEpochMs = cachedTs,
                    )
                }
            }

            val apiKey = settingsStore.coinGeckoApiKey
            val usePro = settingsStore.useProEndpoint && apiKey.isNotBlank()
            val baseHost = if (usePro) "https://pro-api.coingecko.com" else "https://api.coingecko.com"
            val url = "$baseHost/api/v3/coins/markets?vs_currency=usd&category=solana-ecosystem" +
                "&order=market_cap_desc&per_page=25&page=1&sparkline=false&price_change_percentage=24h,7d"

            var lastError: String? = null
            for (attempt in 0..1) {
                if (attempt > 0) delay(900L)
                val reqBuilder = Request.Builder()
                    .url(url)
                    .header("Accept", "application/json")
                    .header("User-Agent", "SeekerPulse-Android/1.0")

                if (apiKey.isNotBlank()) {
                    val headerName = if (usePro) "x-cg-pro-api-key" else "x-cg-demo-api-key"
                    reqBuilder.header(headerName, apiKey)
                }

                var stopRetrying = false
                try {
                    httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                        if (resp.isSuccessful) {
                            val body = resp.body?.string().orEmpty()
                            val parsed = parseMarketsJson(body)
                            if (parsed.isNotEmpty()) {
                                val ts = System.currentTimeMillis()
                                settingsStore.saveMarketCache(body, ts)
                                return@withContext MarketFetchResult(
                                    tokens = parsed,
                                    sourceMode = DataSourceMode.LIVE,
                                    fetchedAtEpochMs = ts,
                                )
                            }
                            lastError = "Empty CoinGecko response"
                        } else {
                            lastError = "CoinGecko HTTP ${resp.code}"
                            if (resp.code != 429 && resp.code < 500) {
                                stopRetrying = true
                            }
                        }
                    }
                } catch (e: Exception) {
                    lastError = e.message ?: "Network error"
                }
                if (stopRetrying) break
            }

            if (!cachedJson.isNullOrBlank()) {
                val cachedTokens = parseMarketsJson(cachedJson)
                if (cachedTokens.isNotEmpty()) {
                    return@withContext MarketFetchResult(
                        tokens = cachedTokens,
                        sourceMode = DataSourceMode.CACHED,
                        fetchedAtEpochMs = cachedTs,
                        warningMessage = "Showing cached market snapshot ($lastError)",
                    )
                }
            }

            MarketFetchResult(
                tokens = parseMarketsJson(RESILIENCE_FALLBACK_JSON),
                sourceMode = DataSourceMode.FALLBACK,
                fetchedAtEpochMs = now,
                warningMessage = "Upstream throttled ($lastError); displaying resilience snapshot",
            )
        }

    companion object {
        private const val CACHE_TTL_MS = 60_000L

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        /**
         * Pure JSON parser for CoinGecko /api/v3/coins/markets array response.
         */
        fun parseMarketsJson(jsonText: String): List<TokenMarketItem> {
            val array = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
            val items = ArrayList<TokenMarketItem>(array.length())

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id", "").trim()
                val symbol = obj.optString("symbol", "").uppercase().trim()
                val name = obj.optString("name", "").trim()
                if (id.isEmpty() || symbol.isEmpty()) continue

                val price = obj.optDouble("current_price", 0.0).takeIf { !it.isNaN() } ?: 0.0
                val marketCap = obj.optDouble("market_cap", 0.0).takeIf { !it.isNaN() } ?: 0.0
                val fdvRaw = obj.optDouble("fully_diluted_valuation", Double.NaN)
                val fdv = if (fdvRaw.isNaN() || fdvRaw <= 0.0) marketCap else fdvRaw
                val volume24h = obj.optDouble("total_volume", 0.0).takeIf { !it.isNaN() } ?: 0.0
                val change24h = obj.optDouble("price_change_percentage_24h", 0.0).takeIf { !it.isNaN() } ?: 0.0
                val change7dRaw = obj.optDouble("price_change_percentage_7d_in_currency", Double.NaN)
                val change7d = if (change7dRaw.isNaN()) null else change7dRaw
                val high24h = obj.optDouble("high_24h", price).takeIf { !it.isNaN() && it > 0.0 } ?: price
                val low24h = obj.optDouble("low_24h", price).takeIf { !it.isNaN() && it > 0.0 } ?: price
                val circ = obj.optDouble("circulating_supply", 0.0).takeIf { !it.isNaN() } ?: 0.0
                val total = obj.optDouble("total_supply", circ).takeIf { !it.isNaN() } ?: circ
                val rank = if (obj.isNull("market_cap_rank")) null else obj.optInt("market_cap_rank", 0).takeIf { it > 0 }

                val risk = RiskEngine.evaluate(
                    marketCap = marketCap,
                    fdv = fdv,
                    totalVolume24h = volume24h,
                    priceChange24hPct = change24h,
                    high24h = high24h,
                    low24h = low24h,
                    currentPrice = price,
                )

                items += TokenMarketItem(
                    id = id,
                    symbol = symbol,
                    name = name.ifEmpty { symbol },
                    currentPrice = price,
                    marketCap = marketCap,
                    fullyDilutedValuation = fdv,
                    totalVolume24h = volume24h,
                    priceChange24hPct = change24h,
                    priceChange7dPct = change7d,
                    high24h = high24h,
                    low24h = low24h,
                    circulatingSupply = circ,
                    totalSupply = total,
                    marketCapRank = rank,
                    mintAddress = SolanaTokenRegistry.resolveMintAddress(id, SolanaCluster.MAINNET),
                    riskReport = risk,
                )
            }
            return items
        }

        private const val RESILIENCE_FALLBACK_JSON = """
        [
          {"id":"solana","symbol":"sol","name":"Solana","current_price":184.50,"market_cap":88200000000,"fully_diluted_valuation":108500000000,"total_volume":5400000000,"price_change_percentage_24h":3.42,"price_change_percentage_7d_in_currency":11.20,"high_24h":188.10,"low_24h":176.80,"circulating_supply":478000000,"total_supply":588000000,"market_cap_rank":5},
          {"id":"jupiter-exchange-solana","symbol":"jup","name":"Jupiter","current_price":0.92,"market_cap":1240000000,"fully_diluted_valuation":9200000000,"total_volume":195000000,"price_change_percentage_24h":5.15,"price_change_percentage_7d_in_currency":14.80,"high_24h":0.95,"low_24h":0.86,"circulating_supply":1350000000,"total_supply":10000000000,"market_cap_rank":72},
          {"id":"jito-governance-token","symbol":"jto","name":"Jito","current_price":2.84,"market_cap":780000000,"fully_diluted_valuation":2840000000,"total_volume":88000000,"price_change_percentage_24h":-1.85,"price_change_percentage_7d_in_currency":6.40,"high_24h":2.95,"low_24h":2.76,"circulating_supply":274000000,"total_supply":1000000000,"market_cap_rank":96},
          {"id":"bonk","symbol":"bonk","name":"Bonk","current_price":0.0000284,"market_cap":2120000000,"fully_diluted_valuation":2620000000,"total_volume":415000000,"price_change_percentage_24h":8.60,"price_change_percentage_7d_in_currency":19.30,"high_24h":0.0000296,"low_24h":0.0000255,"circulating_supply":74600000000000,"total_supply":92700000000000,"market_cap_rank":52},
          {"id":"dogwifcoin","symbol":"wif","name":"dogwifhat","current_price":2.14,"market_cap":2138000000,"fully_diluted_valuation":2138000000,"total_volume":510000000,"price_change_percentage_24h":-4.20,"price_change_percentage_7d_in_currency":3.10,"high_24h":2.28,"low_24h":2.04,"circulating_supply":998900000,"total_supply":998900000,"market_cap_rank":51},
          {"id":"pyth-network","symbol":"pyth","name":"Pyth Network","current_price":0.39,"market_cap":1410000000,"fully_diluted_valuation":3900000000,"total_volume":76000000,"price_change_percentage_24h":2.10,"price_change_percentage_7d_in_currency":-1.40,"high_24h":0.41,"low_24h":0.37,"circulating_supply":3620000000,"total_supply":10000000000,"market_cap_rank":66},
          {"id":"raydium","symbol":"ray","name":"Raydium","current_price":4.45,"market_cap":1290000000,"fully_diluted_valuation":2470000000,"total_volume":142000000,"price_change_percentage_24h":6.30,"price_change_percentage_7d_in_currency":16.50,"high_24h":4.60,"low_24h":4.15,"circulating_supply":290000000,"total_supply":555000000,"market_cap_rank":70}
        ]
        """
    }
}
