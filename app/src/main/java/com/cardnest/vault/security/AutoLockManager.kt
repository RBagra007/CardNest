package com.cardnest.vault.security

import android.os.SystemClock
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Configurable timeout controlling how quickly CardNest re-locks after moving to the background.
 */
enum class AutoLockTimeout(val key: String, val label: String, val delayMillis: Long) {
    IMMEDIATE("immediate", "Immediate", 0L),
    THIRTY_SECONDS("30s", "30 seconds", 30_000L),
    ONE_MINUTE("1m", "1 minute", 60_000L),
    FIVE_MINUTES("5m", "5 minutes", 300_000L);

    companion object {
        fun fromKey(key: String?): AutoLockTimeout {
            return entries.firstOrNull { it.key == key } ?: IMMEDIATE
        }
    }
}

/**
 * Process-level lifecycle observer that locks the vault whenever the app stays in the
 * background longer than the user's configured [AutoLockTimeout].
 *
 * Uses [SystemClock.elapsedRealtime] (monotonic clock) so changing the system wall clock
 * cannot bypass the auto-lock timer.
 */
class AutoLockManager(
    initialTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATE
) : DefaultLifecycleObserver {

    private var timeout: AutoLockTimeout = initialTimeout
    private var backgroundedAtElapsedMs: Long? = null
    private var isTemporarilySuppressed: Boolean = false

    private val _isLocked = MutableStateFlow(true)
    val isLocked: StateFlow<Boolean> = _isLocked.asStateFlow()

    fun attach() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    fun updateTimeout(newTimeout: AutoLockTimeout) {
        timeout = newTimeout
    }

    /**
     * Suppresses immediate locking during transient system prompts (e.g., runtime permission dialog
     * or BiometricPrompt overlay). Reset automatically on resume.
     */
    fun suppressNextBackgroundLock() {
        isTemporarilySuppressed = true
    }

    fun unlock() {
        backgroundedAtElapsedMs = null
        _isLocked.value = false
    }

    fun lockNow() {
        backgroundedAtElapsedMs = null
        _isLocked.value = true
    }

    override fun onStop(owner: LifecycleOwner) {
        if (isTemporarilySuppressed) {
            return
        }
        backgroundedAtElapsedMs = SystemClock.elapsedRealtime()
        if (timeout == AutoLockTimeout.IMMEDIATE) {
            _isLocked.value = true
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        if (isTemporarilySuppressed) {
            isTemporarilySuppressed = false
            return
        }
        val backgroundedAt = backgroundedAtElapsedMs ?: return
        val elapsedInBackground = SystemClock.elapsedRealtime() - backgroundedAt
        if (elapsedInBackground >= timeout.delayMillis) {
            _isLocked.value = true
        }
        backgroundedAtElapsedMs = null
    }
}
