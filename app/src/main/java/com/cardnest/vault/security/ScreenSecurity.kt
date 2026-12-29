package com.cardnest.vault.security

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalContext

/**
 * Utility to block screenshots, screen recording, and recents-screen thumbnails
 * via [WindowManager.LayoutParams.FLAG_SECURE].
 */
object ScreenSecurity {

    fun setSecureFlag(activity: Activity?, enabled: Boolean) {
        val window = activity?.window ?: return
        if (enabled) {
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun Context.findActivity(): Activity? {
        var current: Context? = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return null
    }
}

/**
 * Composable effect that forces FLAG_SECURE while a sensitive screen is on-screen,
 * and restores the global preference when leaving composition.
 */
@Composable
fun SecureScreenEffect(
    enforceAlways: Boolean = true,
    globalPreferenceEnabled: Boolean = true
) {
    val context = LocalContext.current
    DisposableEffect(enforceAlways, globalPreferenceEnabled) {
        val activity = with(ScreenSecurity) { context.findActivity() }
        if (enforceAlways || globalPreferenceEnabled) {
            ScreenSecurity.setSecureFlag(activity, true)
        }
        onDispose {
            ScreenSecurity.setSecureFlag(activity, globalPreferenceEnabled)
        }
    }
}
