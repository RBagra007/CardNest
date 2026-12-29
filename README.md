# CardNest — Offline Encrypted Credit Card, EMI & Loan Vault

A privacy-first, offline-only Android app built with **Kotlin, Jetpack Compose, and Material 3** (`com.cardnest.vault`, `minSdk = 26`, `targetSdk = 35`).

## Privacy & Security Guarantees
- **Zero Internet Permission:** `android.permission.INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE` are strictly omitted and stripped from the merged manifest with `tools:node="remove"`.
- **Zero SMS Permission:** Bank SMS parsing works strictly via copy-paste in memory (`BankSmsParser`) — no `READ_SMS` permission required.
- **SQLCipher AES-256 Database:** Local Room database (schema v4) encrypted with `net.zetetic:sqlcipher-android:4.6.1`.
- **Android Keystore Key Management:** 256-bit `SecureRandom` database passphrase sealed in `EncryptedSharedPreferences` backed by an AES-256-GCM `MasterKey`.
- **Optional Encrypted CVV:** CVV/CVC is strictly optional, stored only inside SQLCipher AES-256, masked by default, and never scanned by OCR.
- **Biometric App Lock & Auto-Lock:** `BiometricPrompt` (Fingerprint / Face Unlock + PIN/pattern fallback) + monotonic `AutoLockManager` (`Immediate`, `30s`, `1m`, `5m`).
- **FLAG_SECURE & Clipboard Protection:** Blocks screenshots/recordings; sensitive copies use `EXTRA_IS_SENSITIVE` (API 33+) with configurable auto-clear (`15s` / `30s` / `60s`).
- **Encrypted Portable Backups (`.cardnest`):** Password-protected PBKDF2WithHmacSHA256 (120k iterations) + AES-256-GCM via Storage Access Framework.
- **No Cloud Backups / No Ads / No Tracking:** `allowBackup="false"` with full exclusion rules.

## Key Features (v2.0.0)
- **Manual Add + Bundled Offline ML Kit OCR Scanner** (RAM-only frames closed immediately after parsing)
- **Saved Banks & Card Variants Manager** (pre-seeded Indian banks with default grace days after statement; add/edit/delete custom banks & variants)
- **Bank → Variant Category View** (`Cards` stacked deck vs `By Bank` grouped toggle) + Search & LTF/Fee/Due filters
- **Statement Date + Bank-Specific Grace Days** auto-calculating bill due dates & live countdowns
- **Lifetime Free (LTF) vs Annual Fee** toggle with fee-waiver progress tracker & quick `+ Spend` logger
- **Best Card to Spend Today Advisor** (maximum interest-free credit days calculator)
- **Mark Paid + Undo / Revert to Unpaid** for Credit Card Bills, Card EMIs, and Loans
- **Dashboard Card EMIs Widget** + **Loans Manager** (Loan on Credit Card, Personal, Home, Auto, Education, Gold, Other) with **Prepayment & Amortization Calculator**
- **Monthly Cashflow Outflow Calendar, Payment History Log & Best Card by Category / Rewards Ledger**
- **Lounge Access Visit Counter** (Domestic/International, Quarterly/Yearly reset)
- **30% CIBIL Utilization Target Helper** (overall & per-card)
- **Privacy-Safe Home Screen AppWidget** (nickname + last 4 + due countdown + monthly EMIs/Loans only)
- **Offline Local Notifications** (`WorkManager` — bill due 5d/2d/0d, expiry 30–60d, reward expiry 30d/7d, annual fee + waiver note, card & loan EMIs 3d/0d)

## Releases (Optimized APKs)
- `CardNest-v8-arm64.apk` (~11 MB) — Modern 64-bit Android phones (`arm64-v8a`)
- `CardNest-v7-armeabi.apk` (~9.8 MB) — Older 32-bit Android phones (`armeabi-v7a`)
- `CardNest-universal.apk` (~30 MB) — All devices
