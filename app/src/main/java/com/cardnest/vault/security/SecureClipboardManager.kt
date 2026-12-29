package com.cardnest.vault.security

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Copies sensitive card fields (last 4, full card number, expiry) with:
 * - Android 13+ (API 33+) `EXTRA_IS_SENSITIVE` flag so the system clipboard preview masks it.
 * - Automatic clipboard clear after [AUTO_CLEAR_DELAY_SECONDS] seconds (if the clipboard still
 *   holds the exact text we placed there, preventing accidental loss of unrelated copies).
 */
class SecureClipboardManager(context: Context) {

    private val clipboard = context.applicationContext
        .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var clearJob: Job? = null
    private var lastCopiedValue: String? = null

    fun copySensitive(
        label: String,
        value: String,
        autoClearSeconds: Long = AUTO_CLEAR_DELAY_SECONDS,
        onAutoCleared: (() -> Unit)? = null
    ) {
        val clip = ClipData.newPlainText(label, value).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                description.extras = PersistableBundle().apply {
                    putBoolean(ClipDescription.EXTRA_IS_SENSITIVE, true)
                }
            }
        }
        clipboard.setPrimaryClip(clip)
        lastCopiedValue = value

        clearJob?.cancel()
        clearJob = scope.launch {
            delay(autoClearSeconds * 1_000L)
            if (clearIfMatches(value)) {
                onAutoCleared?.invoke()
            }
        }
    }

    /**
     * Immediately wipes the clipboard if it still contains the last sensitive value we copied.
     */
    fun clearNow(): Boolean {
        clearJob?.cancel()
        val target = lastCopiedValue ?: return false
        return clearIfMatches(target)
    }

    private fun clearIfMatches(expected: String): Boolean {
        val currentClip = try {
            clipboard.primaryClip?.getItemAt(0)?.text?.toString()
        } catch (_: SecurityException) {
            // Android 10+ restricts background clipboard reads; best-effort clear on API 28+.
            null
        }

        if (currentClip == null || currentClip == expected) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    clipboard.clearPrimaryClip()
                } else {
                    clipboard.setPrimaryClip(ClipData.newPlainText("", ""))
                }
                lastCopiedValue = null
                return true
            } catch (_: SecurityException) {
                return false
            }
        }
        lastCopiedValue = null
        return false
    }

    companion object {
        const val AUTO_CLEAR_DELAY_SECONDS = 30L
    }
}
