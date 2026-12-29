package com.cardnest.vault.data.preferences

import com.cardnest.vault.domain.model.AppLanguage
import com.cardnest.vault.domain.model.AppSettings
import com.cardnest.vault.domain.model.AutoBackupFrequency
import com.cardnest.vault.domain.model.ThemeMode
import com.cardnest.vault.security.AutoLockTimeout
import com.cardnest.vault.security.KeystoreManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Stores app settings inside the Keystore-backed [EncryptedSharedPreferences]
 * so even preferences (reminder times, language, auto-backup password/folder URI) are encrypted at rest.
 */
class AppPreferences(private val keystoreManager: KeystoreManager) {

    private val prefs get() = keystoreManager.encryptedPrefs

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun getSettingsSnapshot(): AppSettings = _settings.value

    private fun loadSettings(): AppSettings {
        val savedPwd = prefs.getString(KEY_AUTO_BACKUP_PASSWORD, "").orEmpty()
        return AppSettings(
            themeMode = ThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.key)),
            appLanguage = AppLanguage.fromKey(prefs.getString(KEY_APP_LANGUAGE, AppLanguage.ENGLISH.key)),
            autoLockTimeout = AutoLockTimeout.fromKey(
                prefs.getString(KEY_AUTO_LOCK_TIMEOUT, AutoLockTimeout.IMMEDIATE.key)
            ),
            flagSecureEnabled = prefs.getBoolean(KEY_FLAG_SECURE, true),
            billRemindersEnabled = prefs.getBoolean(KEY_BILL_REMINDERS, true),
            expiryRemindersEnabled = prefs.getBoolean(KEY_EXPIRY_REMINDERS, true),
            expiryWarningDays = prefs.getInt(KEY_EXPIRY_WARNING_DAYS, 45).coerceIn(30, 60),
            annualFeeRemindersEnabled = prefs.getBoolean(KEY_FEE_REMINDERS, true),
            emiRemindersEnabled = prefs.getBoolean(KEY_EMI_REMINDERS, true),
            subscriptionRemindersEnabled = prefs.getBoolean(KEY_SUB_REMINDERS, true),
            spendCapAlertsEnabled = prefs.getBoolean(KEY_SPEND_CAP_ALERTS, true),
            reminderHour = prefs.getInt(KEY_REMINDER_HOUR, 9).coerceIn(0, 23),
            reminderMinute = prefs.getInt(KEY_REMINDER_MINUTE, 0).coerceIn(0, 59),
            clipboardAutoClearSeconds = prefs.getInt(KEY_CLIPBOARD_CLEAR_SEC, 30),
            autoBackupFrequency = AutoBackupFrequency.fromKey(
                prefs.getString(KEY_AUTO_BACKUP_FREQ, AutoBackupFrequency.OFF.key)
            ),
            autoBackupFolderUri = prefs.getString(KEY_AUTO_BACKUP_FOLDER_URI, "").orEmpty(),
            autoBackupLastEpochMs = prefs.getLong(KEY_AUTO_BACKUP_LAST_MS, 0L),
            hasAutoBackupPassword = savedPwd.isNotBlank()
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
        _settings.value = _settings.value.copy(themeMode = mode)
    }

    fun setAppLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_APP_LANGUAGE, language.key).apply()
        _settings.value = _settings.value.copy(appLanguage = language)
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

    fun setSubscriptionRemindersEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SUB_REMINDERS, enabled).apply()
        _settings.value = _settings.value.copy(subscriptionRemindersEnabled = enabled)
    }

    fun setSpendCapAlertsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SPEND_CAP_ALERTS, enabled).apply()
        _settings.value = _settings.value.copy(spendCapAlertsEnabled = enabled)
    }

    fun setReminderTime(hour: Int, minute: Int) {
        val h = hour.coerceIn(0, 23)
        val m = minute.coerceIn(0, 59)
        prefs.edit()
            .putInt(KEY_REMINDER_HOUR, h)
            .putInt(KEY_REMINDER_MINUTE, m)
            .apply()
        _settings.value = _settings.value.copy(reminderHour = h, reminderMinute = m)
    }

    fun setClipboardAutoClearSeconds(seconds: Int) {
        val clamped = seconds.coerceIn(10, 120)
        prefs.edit().putInt(KEY_CLIPBOARD_CLEAR_SEC, clamped).apply()
        _settings.value = _settings.value.copy(clipboardAutoClearSeconds = clamped)
    }

    fun setAutoBackupFrequency(frequency: AutoBackupFrequency) {
        prefs.edit().putString(KEY_AUTO_BACKUP_FREQ, frequency.key).apply()
        _settings.value = _settings.value.copy(autoBackupFrequency = frequency)
    }

    fun setAutoBackupFolderUri(uri: String) {
        prefs.edit().putString(KEY_AUTO_BACKUP_FOLDER_URI, uri).apply()
        _settings.value = _settings.value.copy(autoBackupFolderUri = uri)
    }

    fun setAutoBackupPassword(password: String) {
        prefs.edit().putString(KEY_AUTO_BACKUP_PASSWORD, password).apply()
        _settings.value = _settings.value.copy(hasAutoBackupPassword = password.isNotBlank())
    }

    fun getAutoBackupPassword(): String {
        return prefs.getString(KEY_AUTO_BACKUP_PASSWORD, "").orEmpty()
    }

    fun setAutoBackupLastEpochMs(epochMs: Long) {
        prefs.edit().putLong(KEY_AUTO_BACKUP_LAST_MS, epochMs).apply()
        _settings.value = _settings.value.copy(autoBackupLastEpochMs = epochMs)
    }

    companion object {
        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_APP_LANGUAGE = "pref_app_language"
        private const val KEY_AUTO_LOCK_TIMEOUT = "pref_auto_lock_timeout"
        private const val KEY_FLAG_SECURE = "pref_flag_secure"
        private const val KEY_BILL_REMINDERS = "pref_bill_reminders"
        private const val KEY_EXPIRY_REMINDERS = "pref_expiry_reminders"
        private const val KEY_EXPIRY_WARNING_DAYS = "pref_expiry_warning_days"
        private const val KEY_FEE_REMINDERS = "pref_fee_reminders"
        private const val KEY_EMI_REMINDERS = "pref_emi_reminders"
        private const val KEY_SUB_REMINDERS = "pref_sub_reminders"
        private const val KEY_SPEND_CAP_ALERTS = "pref_spend_cap_alerts"
        private const val KEY_REMINDER_HOUR = "pref_reminder_hour"
        private const val KEY_REMINDER_MINUTE = "pref_reminder_minute"
        private const val KEY_CLIPBOARD_CLEAR_SEC = "pref_clipboard_clear_sec"
        private const val KEY_AUTO_BACKUP_FREQ = "pref_auto_backup_freq"
        private const val KEY_AUTO_BACKUP_FOLDER_URI = "pref_auto_backup_folder_uri"
        private const val KEY_AUTO_BACKUP_LAST_MS = "pref_auto_backup_last_ms"
        private const val KEY_AUTO_BACKUP_PASSWORD = "pref_auto_backup_password"
    }
}
