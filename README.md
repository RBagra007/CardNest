# CardNest — Offline Encrypted Credit Card, EMI & Loan Vault

A privacy-first, offline-only Android app built with **Kotlin, Jetpack Compose, and Material 3** (`com.cardnest.vault`, `minSdk = 26`, `targetSdk = 35`).

## Privacy & Security Guarantees
- **Zero Internet Permission:** `android.permission.INTERNET`, `ACCESS_NETWORK_STATE`, and `ACCESS_WIFI_STATE` are strictly omitted and stripped from the merged manifest with `tools:node="remove"`.
- **Zero SMS Permission:** Bank SMS parsing works strictly via copy-paste in memory (`BankSmsParser`) — no `READ_SMS` permission required.
- **SQLCipher AES-256 Database:** Local Room database (schema v6) encrypted with `net.zetetic:sqlcipher-android:4.6.1`.
- **Android Keystore Key Management:** 256-bit `SecureRandom` database passphrase sealed in `EncryptedSharedPreferences` backed by an AES-256-GCM `MasterKey`.
- **Optional Encrypted CVV:** CVV/CVC is strictly optional, stored only inside SQLCipher AES-256, masked by default, and never scanned by OCR.
- **Biometric App Lock & Auto-Lock:** `BiometricPrompt` (Fingerprint / Face Unlock + PIN/pattern fallback) + monotonic `AutoLockManager` (`Immediate`, `30s`, `1m`, `5m`).
- **FLAG_SECURE & Clipboard Protection:** Blocks screenshots/recordings; sensitive copies use `EXTRA_IS_SENSITIVE` (API 33+) with configurable auto-clear (`15s` / `30s` / `60s`).
- **Encrypted Portable Backups (`.cardnest`):** Password-protected PBKDF2WithHmacSHA256 (120k iterations) + AES-256-GCM via Storage Access Framework.
- **No Cloud Backups / No Ads / No Tracking:** `allowBackup="false"` with full exclusion rules.

## What's New in v3.0.0 (All 11 Upgrades)
1. **Installment-by-Installment EMI / Loan Schedule Table:** Month-by-month due dates, principal vs interest split, closing balance, and individual **Paid / Unpaid** toggle.
2. **Foreclosure Charge + 18% GST Estimator:** Remaining principal + configurable foreclosure % + 18% GST vs remaining EMIs net savings.
3. **Recurring Subscriptions Tracker:** Track streaming/cloud/SaaS plans linked to cards, monthly/yearly totals, pause/resume, mark renewed, and renewal reminders.
4. **Offline PDF / CSV Report Export:** Built-in `PdfDocument` & CSV masked summaries (no full card numbers or CVV) via SAF.
5. **Card Net-Value (ROI) Calculator:** Annual fee + 18% GST vs reward points + cashback + lounge visits → Keep / Review / Close recommendation.
6. **Custom Notification Time & Snooze 1d:** User-selected daily reminder time + **"Snooze 1d"** action button alongside **"Mark Bill Paid"**.
7. **Card-Wise Monthly Spending Cap Alerts:** Progress bar, 80%/100% warning badge on Home & Detail, and local WorkManager alert.
8. **Forex Markup & International Spend Helper:** Compares active cards for foreign currency spend including markup % + 18% GST.
9. **Hindi / Hinglish Language Toggle:** Instant reactive switching between **English**, **Hinglish**, and **हिंदी**.
10. **Quick Settings Tile & App Shortcuts:** Android Quick Settings tile (`CardNestTileService`) + long-press icon shortcuts (**Add Card**, **Scan Card**, **Upcoming Bills**).
11. **Auto Scheduled Encrypted Local Backup:** Weekly/Monthly offline `.cardnest` backup written to your chosen SAF folder.

## What's New in v3.1.0
1. **Redesigned Premium App Icon:** Glassmorphic credit card + gold chip + padlock inside an emerald-cyan gradient shield on deep midnight navy (`#0C1222`).
2. **Multi-Step `← Unpaid` with Minimum Due-Date Floor:** Step card bills backward month-by-month repeatedly on both **Home Dashboard** and **Card Details** — automatically stopping at the current upcoming due date so it never goes unpaid before the active cycle.
3. **Smart Auto-Calculate for Loans & Card EMIs:** Native Android `DatePickerDialog` for 1st EMI / Start Date + Total Amount + Monthly EMI auto-calculates Tenure, EMIs Paid Till Today, Remaining EMIs, Next Due Date, Last EMI Date, Remaining Balance, Total Payable & Interest!
4. **Simplified Home Dashboard:** Clean 2-icon top bar (`Lock` & `Settings`) + tidy **2×2 Quick Tools Grid** (`Loans`, `Subscriptions`, `Banks`, `ROI & Forex`).
5. **Clear Helper Hints on Every Input:** Descriptive `placeholder` + `supportingText` across Card, Loan, EMI, Bill Reset, Subscription, and Forex forms.

## Releases (Optimized APKs — v3.1.0)
| File | Size | Target Devices | SHA-256 |
| --- | --- | --- | --- |
| [`CardNest-v8-arm64.apk`](https://github.com/RBagra007/CardNest/raw/downloads/CardNest-v8-arm64.apk) | 12 MB | Modern 64-bit Android (`arm64-v8a`) | `a33b00149bdb5ca3831019d4ed4ef73dbfea55ebb5b866ea2f9efa14b9bff8a0` |
| [`CardNest-v7-armeabi.apk`](https://github.com/RBagra007/CardNest/raw/downloads/CardNest-v7-armeabi.apk) | 10 MB | Older 32-bit Android (`armeabi-v7a`) | `8342e7726bd58aad453fb9e0b8e890569aac39f41dbfa585459d989d066e63bb` |
| [`CardNest-universal.apk`](https://github.com/RBagra007/CardNest/raw/downloads/CardNest-universal.apk) | 31 MB | All devices | `4b123b507d61f72f7b4413d4a3506fa38edaca3ee7ded8a335af84cac8ce703e` |

## Developer
- **App developed by:** Raman Mehta
- **Email:** mehta.raman1991@gmail.com
