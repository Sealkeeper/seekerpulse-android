package com.seekerpulse.app.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.solana.mobilewalletadapter.clientlib.ConnectionIdentity
import com.solana.mobilewalletadapter.clientlib.MobileWalletAdapter
import com.solana.mobilewalletadapter.clientlib.Solana
import com.solana.mobilewalletadapter.clientlib.TransactionResult
import com.seekerpulse.app.data.CoinGeckoRepository
import com.seekerpulse.app.data.SettingsStore
import com.seekerpulse.app.data.SolanaRpcClient
import com.seekerpulse.app.data.SolanaTokenRegistry
import com.seekerpulse.app.domain.RiskEngine
import com.seekerpulse.app.model.DataSourceMode
import com.seekerpulse.app.model.OnChainMintInfo
import com.seekerpulse.app.model.RadarFilter
import com.seekerpulse.app.model.RiskLevel
import com.seekerpulse.app.model.SolanaCluster
import com.seekerpulse.app.model.TokenMarketItem
import com.seekerpulse.app.model.WalletState
import com.seekerpulse.app.util.Base58
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    RADAR("Radar"),
    INSPECTOR("Inspector"),
    WALLET("Wallet"),
}

data class SeekerPulseUiState(
    val activeTab: AppTab = AppTab.RADAR,
    val cluster: SolanaCluster = SolanaCluster.MAINNET,
    val isLoadingMarkets: Boolean = true,
    val tokens: List<TokenMarketItem> = emptyList(),
    val dataSourceMode: DataSourceMode = DataSourceMode.LIVE,
    val marketWarning: String? = null,
    val lastUpdatedEpochMs: Long = 0L,
    val searchQuery: String = "",
    val radarFilter: RadarFilter = RadarFilter.ALL,
    val watchlistIds: Set<String> = emptySet(),
    val selectedTokenId: String = "jupiter-exchange-solana",
    val customMintInput: String = "JUPyiwrYJFskUPiHa7hkeR8VUtAeFoSYbKedZNsDvCN",
    val isInspectingChain: Boolean = false,
    val onChainMintInfo: OnChainMintInfo? = null,
    val walletState: WalletState = WalletState(),
    val coinGeckoApiKey: String = "",
    val useProEndpoint: Boolean = false,
    val showSettingsDialog: Boolean = false,
) {
    val selectedToken: TokenMarketItem?
        get() = tokens.firstOrNull { it.id == selectedTokenId } ?: tokens.firstOrNull()

    val filteredTokens: List<TokenMarketItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return tokens.filter { item ->
                val matchesQuery = q.isEmpty() ||
                    item.symbol.lowercase().contains(q) ||
                    item.name.lowercase().contains(q) ||
                    (item.mintAddress?.lowercase()?.contains(q) == true)

                val matchesFilter = when (radarFilter) {
                    RadarFilter.ALL -> true
                    RadarFilter.WATCHLIST -> watchlistIds.contains(item.id)
                    RadarFilter.LOW_RISK -> item.riskReport.level == RiskLevel.LOW
                    RadarFilter.HIGH_RISK -> item.riskReport.level == RiskLevel.ELEVATED ||
                        item.riskReport.level == RiskLevel.HIGH
                }
                matchesQuery && matchesFilter
            }
        }
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = SettingsStore(application)
    private val coinGeckoRepo = CoinGeckoRepository(settingsStore)
    private val solanaRpc = SolanaRpcClient()

    private val walletAdapter = MobileWalletAdapter(
        connectionIdentity = ConnectionIdentity(
            identityUri = Uri.parse("https://sealkeeper.github.io/seekerpulse-android"),
            iconUri = Uri.parse("favicon.png"),
            identityName = "SeekerPulse",
        ),
    )

    private val _uiState = MutableStateFlow(
        SeekerPulseUiState(
            cluster = settingsStore.selectedCluster,
            watchlistIds = settingsStore.watchlistIds,
            coinGeckoApiKey = settingsStore.coinGeckoApiKey,
            useProEndpoint = settingsStore.useProEndpoint,
        ),
    )
    val uiState: StateFlow<SeekerPulseUiState> = _uiState.asStateFlow()

    init {
        walletAdapter.blockchain = if (settingsStore.selectedCluster == SolanaCluster.DEVNET) {
            Solana.Devnet
        } else {
            Solana.Mainnet
        }
        refreshMarkets(forceRefresh = false)
        inspectTokenMint(_uiState.value.customMintInput)
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setRadarFilter(filter: RadarFilter) {
        _uiState.update { it.copy(radarFilter = filter) }
    }

    fun toggleWatchlist(tokenId: String) {
        val updated = _uiState.value.watchlistIds.toMutableSet()
        if (!updated.add(tokenId)) {
            updated.remove(tokenId)
        }
        settingsStore.watchlistIds = updated
        _uiState.update { it.copy(watchlistIds = updated) }
    }

    fun refreshMarkets(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMarkets = true, marketWarning = null) }
            val result = coinGeckoRepo.fetchSolanaMarkets(forceRefresh = forceRefresh)
            _uiState.update { state ->
                val chosen = result.tokens.firstOrNull { it.id == state.selectedTokenId }
                    ?: result.tokens.firstOrNull()
                val resolvedMint = chosen?.let {
                    SolanaTokenRegistry.resolveMintAddress(it.id, state.cluster) ?: it.mintAddress
                } ?: state.customMintInput

                state.copy(
                    isLoadingMarkets = false,
                    tokens = result.tokens,
                    dataSourceMode = result.sourceMode,
                    marketWarning = result.warningMessage,
                    lastUpdatedEpochMs = result.fetchedAtEpochMs,
                    selectedTokenId = chosen?.id ?: state.selectedTokenId,
                    customMintInput = resolvedMint,
                )
            }
        }
    }

    fun openTokenInspector(token: TokenMarketItem) {
        val cluster = _uiState.value.cluster
        val resolvedMint = SolanaTokenRegistry.resolveMintAddress(token.id, cluster)
            ?: token.mintAddress
            ?: _uiState.value.customMintInput
        _uiState.update {
            it.copy(
                activeTab = AppTab.INSPECTOR,
                selectedTokenId = token.id,
                customMintInput = resolvedMint,
            )
        }
        inspectTokenMint(resolvedMint)
    }

    fun updateMintInput(mint: String) {
        _uiState.update { it.copy(customMintInput = mint) }
    }

    fun inspectTokenMint(mintAddress: String = _uiState.value.customMintInput) {
        val trimmed = mintAddress.trim()
        if (!Base58.isValidSolanaAddress(trimmed)) {
            _uiState.update {
                it.copy(
                    onChainMintInfo = OnChainMintInfo(
                        mintAddress = trimmed,
                        cluster = it.cluster,
                        supplyRaw = "0",
                        decimals = 0,
                        mintAuthority = null,
                        freezeAuthority = null,
                        isInitialized = false,
                        fetchedAtEpochMs = System.currentTimeMillis(),
                        errorMessage = "Invalid Base58 Solana mint address",
                    ),
                )
            }
            return
        }

        viewModelScope.launch {
            val cluster = _uiState.value.cluster
            _uiState.update { it.copy(isInspectingChain = true, customMintInput = trimmed) }
            val mintInfo = solanaRpc.inspectMintAccount(trimmed, cluster)
            _uiState.update { state ->
                val updatedTokens = state.tokens.map { token ->
                    if (token.id == state.selectedTokenId && mintInfo.errorMessage == null) {
                        val updatedRisk = RiskEngine.evaluate(
                            marketCap = token.marketCap,
                            fdv = token.fullyDilutedValuation,
                            totalVolume24h = token.totalVolume24h,
                            priceChange24hPct = token.priceChange24hPct,
                            high24h = token.high24h,
                            low24h = token.low24h,
                            currentPrice = token.currentPrice,
                            onChainMintInfo = mintInfo,
                        )
                        token.copy(riskReport = updatedRisk)
                    } else {
                        token
                    }
                }
                state.copy(
                    isInspectingChain = false,
                    onChainMintInfo = mintInfo,
                    tokens = updatedTokens,
                )
            }
        }
    }

    fun switchCluster(cluster: SolanaCluster) {
        if (_uiState.value.cluster == cluster) return
        settingsStore.selectedCluster = cluster
        walletAdapter.blockchain = if (cluster == SolanaCluster.DEVNET) {
            Solana.Devnet
        } else {
            Solana.Mainnet
        }

        val currentSelected = _uiState.value.selectedToken
        val nextMint = currentSelected?.let {
            SolanaTokenRegistry.resolveMintAddress(it.id, cluster)
        } ?: _uiState.value.customMintInput

        _uiState.update {
            it.copy(
                cluster = cluster,
                customMintInput = nextMint,
                walletState = it.walletState.copy(
                    solBalance = null,
                    statusMessage = "Switched RPC & MWA cluster to ${cluster.displayName}",
                ),
            )
        }
        inspectTokenMint(nextMint)

        val connectedPubkey = _uiState.value.walletState.publicKeyBase58
        if (_uiState.value.walletState.isConnected && connectedPubkey.isNotBlank()) {
            refreshWalletBalance(connectedPubkey, cluster)
        }
    }

    fun openSettings(open: Boolean) {
        _uiState.update { it.copy(showSettingsDialog = open) }
    }

    fun saveSettings(apiKey: String, usePro: Boolean) {
        settingsStore.coinGeckoApiKey = apiKey
        settingsStore.useProEndpoint = usePro
        _uiState.update {
            it.copy(
                coinGeckoApiKey = apiKey.trim(),
                useProEndpoint = usePro,
                showSettingsDialog = false,
            )
        }
        refreshMarkets(forceRefresh = true)
    }

    fun connectWallet(sender: ActivityResultSender) {
        viewModelScope.launch {
            val cluster = _uiState.value.cluster
            walletAdapter.blockchain = if (cluster == SolanaCluster.DEVNET) {
                Solana.Devnet
            } else {
                Solana.Mainnet
            }
            _uiState.update {
                it.copy(
                    walletState = it.walletState.copy(
                        isBusy = true,
                        statusMessage = "Opening Solana Mobile Wallet Adapter...",
                    ),
                )
            }

            when (val result = walletAdapter.connect(sender)) {
                is TransactionResult.Success -> {
                    val account = result.authResult.accounts.firstOrNull()
                    val pubKeyBytes = account?.publicKey ?: result.authResult.publicKey
                    val pubKeyBase58 = Base58.encode(pubKeyBytes)
                    val label = account?.accountLabel ?: result.authResult.accountLabel ?: "Seeker MWA Account"

                    _uiState.update {
                        it.copy(
                            walletState = it.walletState.copy(
                                isConnected = true,
                                publicKeyBase58 = pubKeyBase58,
                                accountLabel = label,
                                isBusy = false,
                                statusMessage = "Authorized via MWA 2.0 on ${cluster.displayName}",
                            ),
                        )
                    }
                    refreshWalletBalance(pubKeyBase58, cluster)
                }

                is TransactionResult.NoWalletFound -> {
                    _uiState.update {
                        it.copy(
                            walletState = it.walletState.copy(
                                isBusy = false,
                                statusMessage = "No MWA-compatible wallet installed (install FakeWallet, Phantom, or Seed Vault).",
                            ),
                        )
                    }
                }

                is TransactionResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            walletState = it.walletState.copy(
                                isBusy = false,
                                statusMessage = "MWA authorization cancelled/failed: ${result.message}",
                            ),
                        )
                    }
                }
            }
        }
    }

    fun signVerificationMessage(sender: ActivityResultSender, isWatchlistSync: Boolean = false) {
        viewModelScope.launch {
            val state = _uiState.value
            val cluster = state.cluster
            walletAdapter.blockchain = if (cluster == SolanaCluster.DEVNET) {
                Solana.Devnet
            } else {
                Solana.Mainnet
            }

            val watchedSymbols = state.tokens
                .filter { state.watchlistIds.contains(it.id) }
                .joinToString(",") { it.symbol }
                .ifEmpty { "SOL,JUP,BONK" }

            val nowSec = System.currentTimeMillis() / 1000L
            val messageText = if (isWatchlistSync) {
                "SeekerPulse Watchlist Sync | Cluster: ${cluster.mwaChain} | Tokens: $watchedSymbols | Timestamp: $nowSec"
            } else {
                "SeekerPulse Radar Attestation | Cluster: ${cluster.mwaChain} | Top Risk Check Verified | Nonce: $nowSec"
            }

            _uiState.update {
                it.copy(
                    walletState = it.walletState.copy(
                        isBusy = true,
                        statusMessage = if (isWatchlistSync) {
                            "Requesting MWA signature for Watchlist Sync..."
                        } else {
                            "Requesting MWA signature for verification message..."
                        },
                    ),
                )
            }

            val txResult = walletAdapter.transact(sender) { authResult ->
                val account = authResult.accounts.firstOrNull()
                val pubKeyBytes = account?.publicKey ?: authResult.publicKey
                val signResult = signMessagesDetached(
                    messages = arrayOf(messageText.encodeToByteArray()),
                    addresses = arrayOf(pubKeyBytes),
                )
                Pair(authResult, signResult)
            }

            when (txResult) {
                is TransactionResult.Success -> {
                    val (authResult, signResult) = txResult.payload
                    val account = authResult.accounts.firstOrNull()
                    val pubKeyBytes = account?.publicKey ?: authResult.publicKey
                    val pubKeyBase58 = Base58.encode(pubKeyBytes)
                    val sigBytes = signResult.messages.first().signatures.first()
                    val sigBase58 = Base58.encode(sigBytes)
                    val label = account?.accountLabel ?: authResult.accountLabel ?: "Seeker MWA Account"
                    val nowMs = System.currentTimeMillis()

                    _uiState.update {
                        it.copy(
                            walletState = it.walletState.copy(
                                isConnected = true,
                                publicKeyBase58 = pubKeyBase58,
                                accountLabel = label,
                                lastSignatureBase58 = sigBase58,
                                lastSignedMessage = messageText,
                                lastSyncEpochMs = nowMs,
                                isBusy = false,
                                statusMessage = if (isWatchlistSync) {
                                    "Watchlist attestation signed & synced via MWA!"
                                } else {
                                    "Ed25519 verification signature confirmed via MWA!"
                                },
                            ),
                        )
                    }
                    refreshWalletBalance(pubKeyBase58, cluster)
                }

                is TransactionResult.NoWalletFound -> {
                    _uiState.update {
                        it.copy(
                            walletState = it.walletState.copy(
                                isBusy = false,
                                statusMessage = "No MWA-compatible wallet found on device.",
                            ),
                        )
                    }
                }

                is TransactionResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            walletState = it.walletState.copy(
                                isBusy = false,
                                statusMessage = "Signing failed: ${txResult.message}",
                            ),
                        )
                    }
                }
            }
        }
    }

    fun disconnectWallet(sender: ActivityResultSender) {
        viewModelScope.launch {
            walletAdapter.disconnect(sender)
            _uiState.update {
                it.copy(
                    walletState = WalletState(
                        statusMessage = "Disconnected from MWA session.",
                    ),
                )
            }
        }
    }

    private fun refreshWalletBalance(pubKeyBase58: String, cluster: SolanaCluster) {
        viewModelScope.launch {
            val balResult = solanaRpc.getSolBalance(pubKeyBase58, cluster)
            _uiState.update { state ->
                state.copy(
                    walletState = state.walletState.copy(
                        solBalance = balResult.getOrNull(),
                    ),
                )
            }
        }
    }
}
