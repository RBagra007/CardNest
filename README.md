# CardNest — Offline Encrypted Credit Card, EMI & Loan Vault

A privacy-first, offline-only Android app built with **Kotlin, Jetpack Compose, and Material 3** (`com.cardnest.vault`, `minSdk = 26`, `targetSdk = 35`).

## Privacy & Security Guarantees
- **Zero Internet Permission:** `android.permission.INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE` are strictly omitted and stripped from the merged manifest with `tools:node="remove"`.
- **Zero SMS Permission:** Bank SMS parsing works strictly via copy-paste in memory (`BankSmsParser`) — no `READ_SMS` permission required.
- **SQLCipher AES-256 Database:** Local Room database (schema v5) encrypted with `net.zetetic:sqlcipher-android:4.6.1`.
- **Android Keystore Key Management:** 256-bit `SecureRandom` database passphrase sealed in `EncryptedSharedPreferences` backed by an AES-256-GCM `MasterKey`.
- **Optional Encrypted CVV:** CVV/CVC is strictly optional, stored only inside SQLCipher AES-256, masked by default, and never scanned by OCR.
- **Biometric App Lock & Auto-Lock:** `BiometricPrompt` (Fingerprint / Face Unlock + PIN/pattern fallback) + monotonic `AutoLockManager` (`Immediate`, `30s`, `1m`, `5m`).
- **FLAG_SECURE & Clipboard Protection:** Blocks screenshots/recordings; sensitive copies use `EXTRA_IS_SENSITIVE` (API 33+) with configurable auto-clear (`15s` / `30s` / `60s`).
- **Encrypted Portable Backups (`.cardnest`):** Password-protected PBKDF2WithHmacSHA256 (120k iterations) + AES-256-GCM via Storage Access Framework.
- **No Cloud Backups / No Ads / No Tracking:** `allowBackup="false"` with full exclusion rules.

## What's New in v2.1.0
- **Complete Unpaid Reset (Bills, Card EMIs & Loans):** Reset items completely back to unpaid (`0/N` paid, full payment history cleared, loan outstanding restored to principal, and custom bill due date/billed amount reset dialog) alongside the existing 1-step `-1` undo.
- **Full Card EMI Details:** Add/Edit monthly EMI, principal amount, interest rate (% p.a.), processing fee, **1st EMI statement date**, total tenure (months), paid months, and notes — with auto-derived end date, next due date, total payable, interest cost, and progress bar shown on both Card Details and Home Dashboard.
- **Full Loan Details:** Same rich schedule fields for Loans (`firstEmiDate`, `processingFee`, `paidMonths`, auto-derived `endDate`, `nextDueDate`, `totalPayable`, `totalInterestCost`, and `All Unpaid` reset).
- **Developer Credit & Contact:** Added developer info (`Raman Mehta` / `mehta.raman1991@gmail.com`) in Settings About card (with tappable email link) and Lock Screen footer.

## Key Features
- **Manual Add + Bundled Offline ML Kit OCR Scanner** (RAM-only frames closed immediately after parsing)
- **Saved Banks & Card Variants Manager** (pre-seeded Indian banks with default grace days after statement; add/edit/delete custom banks & variants)
- **Bank → Variant Category View** (`Cards` stacked deck vs `By Bank` grouped toggle) + Search & LTF/Fee/Due filters
- **Statement Date + Bank-Specific Grace Days** auto-calculating bill due dates & live countdowns
- **Lifetime Free (LTF) vs Annual Fee** toggle with fee-waiver progress tracker & quick `+ Spend` logger
- **Best Card to Spend Today Advisor** (maximum interest-free credit days calculator)
- **Mark Paid + Undo (-1) / Complete Unpaid Reset** for Credit Card Bills, Card EMIs, and Loans
- **Dashboard Card EMIs Widget** + **Loans Manager** (Loan on Credit Card, Personal, Home, Auto, Education, Gold, Other) with **Prepayment & Amortization Calculator**
- **Monthly Cashflow Outflow Calendar, Payment History Log & Best Card by Category / Rewards Ledger**
- **Lounge Access Visit Counter** (Domestic/International, Quarterly/Yearly reset)
- **30% CIBIL Utilization Target Helper** (overall & per-card)
- **Privacy-Safe Home Screen AppWidget** (nickname + last 4 + due countdown + monthly EMIs/Loans only)
- **Offline Local Notifications** (`WorkManager` — bill due 5d/2d/0d, expiry 30–60d, reward expiry 30d/7d, annual fee + waiver note, card & loan EMIs 3d/0d)

## Releases (Optimized APKs — v2.1.0)
| File | Size | Target Devices | SHA-256 |
| --- | --- | --- | --- |
| [`CardNest-v8-arm64.apk`](https://github.com/RBagra007/CardNest/raw/downloads/CardNest-v8-arm64.apk) | 11 MB | Modern 64-bit Android (`arm64-v8a`) | `996a12eb5a89361ae74444e108f273c1796aaf12289b92a127453e58ace1e109` |
| [`CardNest-v7-armeabi.apk`](https://github.com/RBagra007/CardNest/raw/downloads/CardNest-v7-armeabi.apk) | 9.8 MB | Older 32-bit Android (`armeabi-v7a`) | `7e6edd410d5095ebc590d8c7925752f3f72bfb99314fde7630cbd4cda62594ff` |
| [`CardNest-universal.apk`](https://github.com/RBagra007/CardNest/raw/downloads/CardNest-universal.apk) | 30 MB | All devices | `3f062d368058d6522f41ece93555464351046ba70cb8198466bc82ff770b0900` |

## Developer
- **App developed by:** Raman Mehta
- **Email:** mehta.raman1991@gmail.com
