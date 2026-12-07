package com.seekerpulse.app.data

import com.seekerpulse.app.model.OnChainMintInfo
import com.seekerpulse.app.model.SolanaCluster
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Lightweight Solana JSON-RPC client for querying SPL Token Mint authority state
 * (`getAccountInfo` with `jsonParsed`) and wallet SOL balances (`getBalance`).
 */
class SolanaRpcClient(
    private val httpClient: OkHttpClient = defaultHttpClient(),
) {
    suspend fun getSolBalance(addressBase58: String, cluster: SolanaCluster): Result<Double> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", 1)
                    put("method", "getBalance")
                    put("params", JSONArray().put(addressBase58))
                }
                val respText = postJsonRpc(cluster.rpcUrl, payload.toString())
                parseBalanceResponse(respText)
            }
        }

    suspend fun inspectMintAccount(mintAddress: String, cluster: SolanaCluster): OnChainMintInfo =
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            try {
                val config = JSONObject().put("encoding", "jsonParsed")
                val params = JSONArray().put(mintAddress.trim()).put(config)
                val payload = JSONObject().apply {
                    put("jsonrpc", "2.0")
                    put("id", 1)
                    put("method", "getAccountInfo")
                    put("params", params)
                }
                val respText = postJsonRpc(cluster.rpcUrl, payload.toString())
                parseMintAccountResponse(mintAddress.trim(), cluster, respText, now)
            } catch (e: Exception) {
                OnChainMintInfo(
                    mintAddress = mintAddress.trim(),
                    cluster = cluster,
                    supplyRaw = "0",
                    decimals = 0,
                    mintAuthority = null,
                    freezeAuthority = null,
                    isInitialized = false,
                    fetchedAtEpochMs = now,
                    errorMessage = e.message ?: "Solana RPC error",
                )
            }
        }

    private fun postJsonRpc(rpcUrl: String, jsonBody: String): String {
        val request = Request.Builder()
            .url(rpcUrl)
            .post(jsonBody.toRequestBody(JSON_MEDIA))
            .header("Content-Type", "application/json")
            .build()
        httpClient.newCall(request).execute().use { resp ->
            if (!resp.isSuccessful) {
                throw IllegalStateException("Solana RPC HTTP ${resp.code}")
            }
            return resp.body?.string() ?: throw IllegalStateException("Empty RPC response")
        }
    }

    companion object {
        private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        private const val LAMPORTS_PER_SOL = 1_000_000_000.0

        fun defaultHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        fun parseBalanceResponse(jsonText: String): Double {
            val root = JSONObject(jsonText)
            if (root.has("error")) {
                val err = root.optJSONObject("error")?.optString("message") ?: "RPC error"
                throw IllegalStateException(err)
            }
            val lamports = root.getJSONObject("result").getLong("value")
            return lamports.toDouble() / LAMPORTS_PER_SOL
        }

        fun parseMintAccountResponse(
            mintAddress: String,
            cluster: SolanaCluster,
            jsonText: String,
            nowMs: Long,
        ): OnChainMintInfo {
            val root = JSONObject(jsonText)
            if (root.has("error")) {
                val err = root.optJSONObject("error")?.optString("message") ?: "RPC error"
                return OnChainMintInfo(
                    mintAddress = mintAddress,
                    cluster = cluster,
                    supplyRaw = "0",
                    decimals = 0,
                    mintAuthority = null,
                    freezeAuthority = null,
                    isInitialized = false,
                    fetchedAtEpochMs = nowMs,
                    errorMessage = err,
                )
            }

            val value = root.optJSONObject("result")?.optJSONObject("value")
                ?: return OnChainMintInfo(
                    mintAddress = mintAddress,
                    cluster = cluster,
                    supplyRaw = "0",
                    decimals = 0,
                    mintAuthority = null,
                    freezeAuthority = null,
                    isInitialized = false,
                    fetchedAtEpochMs = nowMs,
                    errorMessage = "Mint account not found on ${cluster.displayName}",
                )

            val parsed = value.optJSONObject("data")?.optJSONObject("parsed")
            val parsedType = parsed?.optString("type").orEmpty()
            val info = parsed?.optJSONObject("info")
                ?: return OnChainMintInfo(
                    mintAddress = mintAddress,
                    cluster = cluster,
                    supplyRaw = "0",
                    decimals = 0,
                    mintAuthority = null,
                    freezeAuthority = null,
                    isInitialized = false,
                    fetchedAtEpochMs = nowMs,
                    errorMessage = "Account is not a jsonParsed SPL Mint ($parsedType)",
                )

            val mintAuth = if (info.isNull("mintAuthority")) null else info.optString("mintAuthority").takeIf { it.isNotBlank() }
            val freezeAuth = if (info.isNull("freezeAuthority")) null else info.optString("freezeAuthority").takeIf { it.isNotBlank() }
            val supplyRaw = info.optString("supply", "0")
            val decimals = info.optInt("decimals", 0)
            val isInit = info.optBoolean("isInitialized", true)

            return OnChainMintInfo(
                mintAddress = mintAddress,
                cluster = cluster,
                supplyRaw = supplyRaw,
                decimals = decimals,
                mintAuthority = mintAuth,
                freezeAuthority = freezeAuth,
                isInitialized = isInit,
                fetchedAtEpochMs = nowMs,
                errorMessage = null,
            )
        }
    }
}
