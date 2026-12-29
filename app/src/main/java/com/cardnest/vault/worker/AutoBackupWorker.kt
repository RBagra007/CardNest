package com.cardnest.vault.worker

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.cardnest.vault.CardNestApp
import com.cardnest.vault.data.backup.VaultBackupManager
import com.cardnest.vault.domain.model.AutoBackupFrequency
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * Offline scheduled encrypted `.cardnest` local backup writer using Android's built-in
 * Storage Access Framework ([DocumentsContract]) — zero extra dependencies, zero network.
 */
object AutoBackupScheduler {
    private const val PERIODIC_WORK_NAME = "cardnest_auto_backup_periodic"
    private const val IMMEDIATE_WORK_NAME = "cardnest_auto_backup_now"

    fun schedule(context: Context, frequency: AutoBackupFrequency) {
        if (frequency == AutoBackupFrequency.OFF) {
            cancel(context)
            return
        }
        val request = PeriodicWorkRequestBuilder<AutoBackupWorker>(
            frequency.intervalDays.coerceAtLeast(1L),
            TimeUnit.DAYS
        ).build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun runNow(context: Context) {
        val request = OneTimeWorkRequestBuilder<AutoBackupWorker>().build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(IMMEDIATE_WORK_NAME)
    }

    /**
     * Writes an encrypted `.cardnest` backup file into the user-chosen SAF directory URI.
     * Returns the created filename on success or throws on error.
     */
    suspend fun writeBackupToFolder(app: CardNestApp): String {
        val prefs = app.container.appPreferences
        val settings = prefs.getSettingsSnapshot()
        val treeUriString = settings.autoBackupFolderUri
        val password = prefs.getAutoBackupPassword()
        require(treeUriString.isNotBlank()) { "Choose a backup folder first." }
        require(password.length >= 4) { "Set a backup password (min 4 characters)." }

        val treeUri = Uri.parse(treeUriString)
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
        val fileName = "CardNest-AutoBackup-${LocalDate.now()}.cardnest"

        val passwordChars = password.toCharArray()
        val bytes = try {
            VaultBackupManager.exportEncryptedBackup(app.container.cardRepository, passwordChars)
        } finally {
            passwordChars.fill('\u0000')
        }

        val targetUri = DocumentsContract.createDocument(
            app.contentResolver,
            parentDocUri,
            "application/octet-stream",
            fileName
        ) ?: error("Could not create backup file in selected folder.")

        app.contentResolver.openOutputStream(targetUri)?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: error("Could not write to backup file.")

        prefs.setAutoBackupLastEpochMs(System.currentTimeMillis())
        return fileName
    }
}

class AutoBackupWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as? CardNestApp ?: return Result.failure()
        val settings = app.container.appPreferences.getSettingsSnapshot()
        if (settings.autoBackupFolderUri.isBlank() || !settings.hasAutoBackupPassword) {
            return Result.success()
        }
        return runCatching {
            val fileName = AutoBackupScheduler.writeBackupToFolder(app)
            NotificationHelper.postGeneralReminder(
                context = applicationContext,
                channelId = NotificationHelper.CHANNEL_EXPIRY_FEE,
                notificationId = 77_001,
                cardId = -1L,
                title = "CardNest Auto Backup Saved",
                body = "Encrypted local backup written: $fileName"
            )
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}
