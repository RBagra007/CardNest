package com.cardnest.vault

import android.app.Application
import com.cardnest.vault.data.database.CardNestDatabase
import com.cardnest.vault.data.preferences.AppPreferences
import com.cardnest.vault.data.repository.CardRepositoryImpl
import com.cardnest.vault.domain.repository.CardRepository
import com.cardnest.vault.security.AutoLockManager
import com.cardnest.vault.security.KeystoreManager
import com.cardnest.vault.security.SecureClipboardManager
import com.cardnest.vault.worker.NotificationHelper
import com.cardnest.vault.worker.ReminderScheduler

/**
 * Lightweight, zero-overhead dependency container for CardNest.
 * Lazily opens the SQLCipher database so vault keys are initialized once per process.
 */
class AppContainer(private val application: Application) {

    val keystoreManager: KeystoreManager by lazy {
        KeystoreManager(application)
    }

    val appPreferences: AppPreferences by lazy {
        AppPreferences(keystoreManager)
    }

    val autoLockManager: AutoLockManager by lazy {
        AutoLockManager(initialTimeout = appPreferences.getSettingsSnapshot().autoLockTimeout)
    }

    val clipboardManager: SecureClipboardManager by lazy {
        SecureClipboardManager(application)
    }

    private val database: CardNestDatabase
        get() = CardNestDatabase.getInstance(application, keystoreManager)

    val cardRepository: CardRepository by lazy {
        CardRepositoryImpl(
            cardDao = database.creditCardDao(),
            emiDao = database.emiReminderDao(),
            bankDao = database.bankDao(),
            loanDao = database.loanDao(),
            historyDao = database.paymentHistoryDao(),
            subscriptionDao = database.subscriptionDao()
        )
    }

    fun destroyAllVaultData() {
        CardNestDatabase.destroyVault(application, keystoreManager)
        ReminderScheduler.cancelAll(application)
    }
}

class CardNestApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.autoLockManager.attach()
        NotificationHelper.createChannels(this)
        val settings = container.appPreferences.getSettingsSnapshot()
        ReminderScheduler.scheduleDailyReminders(
            this,
            hour = settings.reminderHour,
            minute = settings.reminderMinute
        )
        com.cardnest.vault.worker.AutoBackupScheduler.schedule(this, settings.autoBackupFrequency)
    }
}
