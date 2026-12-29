package com.cardnest.vault.ui.screens.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cardnest.vault.data.backup.VaultBackupManager
import com.cardnest.vault.data.preferences.AppPreferences
import com.cardnest.vault.domain.model.AppSettings
import com.cardnest.vault.domain.model.ThemeMode
import com.cardnest.vault.domain.repository.CardRepository
import com.cardnest.vault.security.AutoLockManager
import com.cardnest.vault.security.AutoLockTimeout
import com.cardnest.vault.worker.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(
    private val appPreferences: AppPreferences,
    private val autoLockManager: AutoLockManager,
    private val repository: CardRepository,
    private val onDestroyVault: () -> Unit
) : ViewModel() {

    val settings: StateFlow<AppSettings> = appPreferences.settings

    private val _events = MutableSharedFlow<String>()
    val events = _events.asSharedFlow()

    fun setThemeMode(mode: ThemeMode) = appPreferences.setThemeMode(mode)

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        appPreferences.setAutoLockTimeout(timeout)
        autoLockManager.updateTimeout(timeout)
    }

    fun setClipboardAutoClearSeconds(seconds: Int) = appPreferences.setClipboardAutoClearSeconds(seconds)
    fun setFlagSecureEnabled(enabled: Boolean) = appPreferences.setFlagSecureEnabled(enabled)
    fun setBillRemindersEnabled(enabled: Boolean) = appPreferences.setBillRemindersEnabled(enabled)
    fun setExpiryRemindersEnabled(enabled: Boolean) = appPreferences.setExpiryRemindersEnabled(enabled)
    fun setExpiryWarningDays(days: Int) = appPreferences.setExpiryWarningDays(days)
    fun setAnnualFeeRemindersEnabled(enabled: Boolean) = appPreferences.setAnnualFeeRemindersEnabled(enabled)
    fun setEmiRemindersEnabled(enabled: Boolean) = appPreferences.setEmiRemindersEnabled(enabled)

    fun runReminderCheckNow(context: Context) {
        ReminderScheduler.triggerImmediateCheck(context)
    }

    fun exportBackup(context: Context, uri: Uri, password: String) {
        if (password.length < 4) {
            viewModelScope.launch { _events.emit("Backup password must be at least 4 characters") }
            return
        }
        viewModelScope.launch {
            runCatching {
                val chars = password.toCharArray()
                val encryptedBytes = withContext(Dispatchers.IO) {
                    VaultBackupManager.exportEncryptedBackup(repository, chars)
                }
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(encryptedBytes) }
                        ?: error("Unable to open backup file")
                }
            }.onSuccess {
                _events.emit("Encrypted backup saved (.cardnest)")
            }.onFailure { err ->
                _events.emit("Backup failed: ${err.message}")
            }
        }
    }

    fun restoreBackup(context: Context, uri: Uri, password: String) {
        if (password.isEmpty()) {
            viewModelScope.launch { _events.emit("Please enter your backup password") }
            return
        }
        viewModelScope.launch {
            runCatching {
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to read backup file")
                }
                withContext(Dispatchers.IO) {
                    VaultBackupManager.restoreEncryptedBackup(repository, bytes, password.toCharArray())
                }
            }.onSuccess { summary ->
                _events.emit(summary)
            }.onFailure {
                _events.emit("Restore failed — wrong password or invalid .cardnest file")
            }
        }
    }

    fun wipeAllData() {
        onDestroyVault()
        autoLockManager.lockNow()
    }

    class Factory(
        private val appPreferences: AppPreferences,
        private val autoLockManager: AutoLockManager,
        private val repository: CardRepository,
        private val onDestroyVault: () -> Unit
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(appPreferences, autoLockManager, repository, onDestroyVault) as T
        }
    }
}
