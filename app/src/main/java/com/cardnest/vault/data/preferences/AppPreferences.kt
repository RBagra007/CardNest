package com.cardnest.vault.data.preferences

import com.cardnest.vault.domain.model.AppSettings
import com.cardnest.vault.domain.model.ThemeMode
import com.cardnest.vault.security.AutoLockTimeout
import com.cardnest.vault.security.KeystoreManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores app settings inside the Keystore-backed [EncryptedSharedPreferences]
 * so even preferences (like reminder lead times and lock timers) are encrypted at rest.
 */
class AppPreferences(private val keystoreManager: KeystoreManager) {

    private val prefs get() = keystoreManager.encryptedPrefs

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun getSettingsSnapshot(): AppSettings = _settings.value

    private fun loadSettings(): AppSettings {
        return AppSettings(
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key)),
            autoLockTimeout = AutoLockTimeout.fromKey(
                prefs.getString(KEY_AUTO_LOCK_TIMEOUT, AutoLockTimeout.IMMEDIATE.key)
            ),
            flagSecureEnabled = prefs.getBoolean(KEY_FLAG_SECURE, true),
            billRemindersEnabled = prefs.getBoolean(KEY_BILL_REMINDERS, true),
            expiryRemindersEnabled = prefs.getBoolean(KEY_EXPIRY_REMINDERS, true),
            expiryWarningDays = prefs.getInt(KEY_EXPIRY_WARNING_DAYS, 45).coerceIn(30, 60),
            annualFeeRemindersEnabled = prefs.getBoolean(KEY_FEE_REMINDERS, true),
            emiRemindersEnabled = prefs.getBoolean(KEY_EMI_REMINDERS, true),
            clipboardAutoClearSeconds = prefs.getInt(KEY_CLIPBOARD_CLEAR_SEC, 30)
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        prefs.edit().putString(KEY_AUTO_LOCK_TIMEOUT, timeout.key).apply()
        _settings.value = _settings.value.copy(autoLockTimeout = timeout)
    }

    fun setFlagSecureEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FLAG_SECURE, enabled).apply()
        _settings.value = _settings.value.copy(flagSecureEnabled = enabled)
    }

    fun setBillRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BILL_REMINDERS, enabled).apply()
        _settings.value = _settings.value.copy(billRemindersEnabled = enabled)
    }

    fun setExpiryRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EXPIRY_REMINDERS, enabled).apply()
        _settings.value = _settings.value.copy(expiryRemindersEnabled = enabled)
    }

    fun setExpiryWarningDays(days: Int) {
        val clamped = days.coerceIn(30, 60)
        prefs.edit().putInt(KEY_EXPIRY_WARNING_DAYS, clamped).apply()
        _settings.value = _settings.value.copy(expiryWarningDays = clamped)
    }

    fun setAnnualFeeRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_FEE_REMINDERS, enabled).apply()
        _settings.value = _settings.value.copy(annualFeeRemindersEnabled = enabled)
    }

    fun setEmiRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_EMI_REMINDERS, enabled).apply()
        _settings.value = _settings.value.copy(emiRemindersEnabled = enabled)
    }

    fun setClipboardAutoClearSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(10, 120)
        prefs.edit().putInt(KEY_CLIPBOARD_CLEAR_SEC, clamped).apply()
        _settings.value = _settings.value.copy(clipboardAutoClearSeconds = clamped)
    }

    companion object {
        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_AUTO_LOCK_TIMEOUT = "pref_auto_lock_timeout"
        private const val KEY_FLAG_SECURE = "pref_flag_secure"
        private const val KEY_BILL_REMINDERS = "pref_bill_reminders"
        private const val KEY_EXPIRY_REMINDERS = "pref_expiry_reminders"
        private const val KEY_EXPIRY_WARNING_DAYS = "pref_expiry_warning_days"
        private const val KEY_FEE_REMINDERS = "pref_fee_reminders"
        private const val KEY_EMI_REMINDERS = "pref_emi_reminders"
        private const val KEY_CLIPBOARD_CLEAR_SEC = "pref_clipboard_clear_sec"
    }
}
