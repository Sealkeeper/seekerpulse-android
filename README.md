# SeekerPulse — Native Solana Mobile Token & Risk Radar

> **Built for Superteam × CoinGecko — Long Tail: Seeker Mobile Apps with CoinGecko Data**  
> 100% Native Android **Kotlin + Jetpack Compose + Material 3 + Solana Mobile Wallet Adapter (`2.0.3`) + Solana JSON-RPC + [CoinGecko API](https://www.coingecko.com/en/api) v3**. Zero WebView, zero wrappers, zero hardcoded API keys.

[![Android CI & MWA Emulator Demo](https://github.com/Sealkeeper/seekerpulse-android/actions/workflows/android-ci-and-demo.yml/badge.svg)](https://github.com/Sealkeeper/seekerpulse-android/actions/workflows/android-ci-and-demo.yml)

- **Live Showcase Page**: **[https://sealkeeper.github.io/seekerpulse-android/](https://sealkeeper.github.io/seekerpulse-android/)**
- **Video Demo (73s Narrated Android 34 KVM MWA Walkthrough)**: **[https://sealkeeper.github.io/seekerpulse-android/SeekerPulse_Solana_Mobile_Demo.mp4](https://sealkeeper.github.io/seekerpulse-android/SeekerPulse_Solana_Mobile_Demo.mp4)**
- **Direct APK Download (`v1.0.0`)**: **[https://github.com/Sealkeeper/seekerpulse-android/releases/download/v1.0.0/seekerpulse-v1.0.apk](https://github.com/Sealkeeper/seekerpulse-android/releases/download/v1.0.0/seekerpulse-v1.0.apk)**
- **Data Attribution**: Live Solana ecosystem market & valuation data powered by **[CoinGecko API](https://www.coingecko.com/en/api)**.

---

## Architecture & Screens

1. **Tab 1 — Live Market & Risk Radar (`RadarScreen.kt`)**:
   - Real-time Solana ecosystem token prices, 24h/7d changes, Market Cap, FDV, and 24h volume from CoinGecko.
   - Multi-factor deterministic `RiskEngine` scoring (`0–100`): Liquidity-to-MCap ratio, FDV/MCap dilution overhang, 24h volatility/intraday range spikes, and on-chain SPL authority flags.
   - Search, Watchlist star toggles, and risk tier filters (`All`, `Watchlist`, `Low Risk`, `Elevated+`).
2. **Tab 2 — Token On-Chain Inspector (`InspectorScreen.kt`)**:
   - Deep CoinGecko valuation breakdown paired with live Solana JSON-RPC `getAccountInfo` (`encoding: "jsonParsed"`) SPL Token Mint inspection.
   - Live check for **Mint Authority** (Immutable/Renounced vs Active), **Freeze Authority** (Safe/Renounced vs Active), decimals, and supply across **Mainnet-Beta** & **Devnet**.
3. **Tab 3 — Seeker Wallet & MWA Vault (`WalletScreen.kt`)**:
   - Real Solana Mobile Wallet Adapter (`com.solanamobile:mobile-wallet-adapter-clientlib-ktx:2.0.3`) using `ActivityResultSender`, `MobileWalletAdapter`, `connect`, and `signMessagesDetached`.
   - Connects to **Solana Mobile FakeWallet / Phantom / Seed Vault**, displays connected Base58 public key & live RPC SOL balance, and signs cryptographic Ed25519 **Verification Messages** and **Watchlist Sync Attestations** with an on-screen signature receipt.

---

## How CoinGecko API is Used

- `CoinGeckoRepository` queries `/api/v3/coins/markets?vs_currency=usd&category=solana-ecosystem&order=market_cap_desc&per_page=25&page=1&sparkline=false&price_change_percentage=24h,7d` via `OkHttpClient`.
- Zero API keys are hardcoded in source. Out-of-the-box public endpoints work immediately with a 60-second local `SharedPreferences` cache and 429 retry backoff. Users may optionally supply their own CoinGecko Demo (`x-cg-demo-api-key`) or Pro (`x-cg-pro-api-key`) key inside the in-app **Settings** dialog.

## How Solana & MWA 2.0 are Used

- **Solana Mobile Wallet Adapter (`2.0.3`)**: `MainViewModel` initializes `MobileWalletAdapter(ConnectionIdentity(...))` and binds `ActivityResultSender(this)` in `MainActivity` to invoke `walletAdapter.connect(sender)` (`authorize`) and `walletAdapter.transact(sender) { signMessagesDetached(...) }` across `solana:devnet` and `solana:mainnet`.
- **Solana JSON-RPC (`SolanaRpcClient.kt`)**: Queries `getBalance` for connected wallet SOL holdings and `getAccountInfo` (`jsonParsed`) to verify SPL Mint & Freeze authorities in real time.

---

## Build & Test Locally

```bash
./gradlew testDebugUnitTest
./gradlew assembleDebug assembleRelease
```

Automated CI runs unit tests, builds `seekerpulse-v1.0.apk`, boots an Android 34 KVM emulator, installs Solana Mobile `FakeWallet` + `SeekerPulse`, executes the full MWA `Authorize` + `Sign Verification Message` UI flow via `uiautomator`, records `seekerpulse_raw.mp4`, and publishes the APK to GitHub Releases.
