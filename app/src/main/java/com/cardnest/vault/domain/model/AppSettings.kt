package com.cardnest.vault.domain.model

import com.cardnest.vault.security.AutoLockTimeout

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "System default"),
    LIGHT("light", "Light"),
    DARK("dark", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode {
            return entries.firstOrNull { it.key == key } ?: SYSTEM
        }
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val flagSecureEnabled: Boolean = true,
    val billRemindersEnabled: Boolean = true,
    val expiryRemindersEnabled: Boolean = true,
    val expiryWarningDays: Int = 45, // 30..60 days before card expiry
    val annualFeeRemindersEnabled: Boolean = true,
    val emiRemindersEnabled: Boolean = true,
    val clipboardAutoClearSeconds: Int = 30
)
