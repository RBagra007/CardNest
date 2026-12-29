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

enum class AppLanguage(val key: String, val label: String) {
    ENGLISH("en", "English"),
    HINGLISH("hi_latn", "Hinglish"),
    HINDI("hi", "हिंदी");

    companion object {
        fun fromKey(key: String?): AppLanguage {
            return entries.firstOrNull { it.key == key } ?: ENGLISH
        }
    }
}

enum class AutoBackupFrequency(val key: String, val label: String, val intervalDays: Long) {
    OFF("off", "Off", 0L),
    WEEKLY("weekly", "Weekly", 7L),
    MONTHLY("monthly", "Monthly", 30L);

    companion object {
        fun fromKey(key: String?): AutoBackupFrequency {
            return entries.firstOrNull { it.key == key } ?: OFF
        }
    }
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE,
    val flagSecureEnabled: Boolean = true,
    val billRemindersEnabled: Boolean = true,
    val expiryRemindersEnabled: Boolean = true,
    val expiryWarningDays: Int = 45, // 30..60 days before card expiry
    val annualFeeRemindersEnabled: Boolean = true,
    val emiRemindersEnabled: Boolean = true,
    val subscriptionRemindersEnabled: Boolean = true,
    val spendCapAlertsEnabled: Boolean = true,
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val clipboardAutoClearSeconds: Int = 30,
    val autoBackupFrequency: AutoBackupFrequency = AutoBackupFrequency.OFF,
    val autoBackupFolderUri: String = "",
    val autoBackupLastEpochMs: Long = 0L,
    val hasAutoBackupPassword: Boolean = false
)
