package com.seekerpulse.app.data

import android.content.Context
import android.content.SharedPreferences
import com.seekerpulse.app.model.SolanaCluster

/**
 * Local SharedPreferences store for user-supplied CoinGecko API key,
 * preferred Solana cluster, watchlist token IDs, and market response cache.
 * No API keys are ever hardcoded in source code.
 */
class SettingsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var coinGeckoApiKey: String
        get() = prefs.getString(KEY_CG_API_KEY, "")?.trim().orEmpty()
        set(value) = prefs.edit().putString(KEY_CG_API_KEY, value.trim()).apply()

    var useProEndpoint: Boolean
        get() = prefs.getBoolean(KEY_CG_USE_PRO, false)
        set(value) = prefs.edit().putBoolean(KEY_CG_USE_PRO, value).apply()

    var selectedCluster: SolanaCluster
        get() {
            val raw = prefs.getString(KEY_CLUSTER, SolanaCluster.MAINNET.name)
            return runCatching { SolanaCluster.valueOf(raw ?: SolanaCluster.MAINNET.name) }
                .getOrDefault(SolanaCluster.MAINNET)
        }
        set(value) = prefs.edit().putString(KEY_CLUSTER, value.name).apply()

    var watchlistIds: Set<String>
        get() = prefs.getStringSet(KEY_WATCHLIST, DEFAULT_WATCHLIST)?.toSet() ?: DEFAULT_WATCHLIST
        set(value) = prefs.edit().putStringSet(KEY_WATCHLIST, value.toSet()).apply()

    fun saveMarketCache(json: String, timestampMs: Long) {
        prefs.edit()
            .putString(KEY_MARKET_CACHE_JSON, json)
            .putLong(KEY_MARKET_CACHE_TS, timestampMs)
            .apply()
    }

    fun getCachedMarketJson(): String? = prefs.getString(KEY_MARKET_CACHE_JSON, null)

    fun getCachedMarketTimestampMs(): Long = prefs.getLong(KEY_MARKET_CACHE_TS, 0L)

    companion object {
        private const val PREFS_NAME = "seekerpulse_prefs"
        private const val KEY_CG_API_KEY = "cg_api_key"
        private const val KEY_CG_USE_PRO = "cg_use_pro"
        private const val KEY_CLUSTER = "solana_cluster"
        private const val KEY_WATCHLIST = "watchlist_ids"
        private const val KEY_MARKET_CACHE_JSON = "market_cache_json"
        private const val KEY_MARKET_CACHE_TS = "market_cache_ts"

        private val DEFAULT_WATCHLIST = setOf(
            "solana",
            "jupiter-exchange-solana",
            "jito-governance-token",
            "bonk",
        )
    }
}
