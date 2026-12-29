package com.cardnest.vault

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cardnest.vault.security.AuthResult
import com.cardnest.vault.security.BiometricAuthManager
import com.cardnest.vault.security.ScreenSecurity
import com.cardnest.vault.ui.i18n.AppStringBundles
import com.cardnest.vault.ui.i18n.LocalAppStrings
import com.cardnest.vault.ui.navigation.CardNestNavGraph
import com.cardnest.vault.ui.navigation.CardNestRoutes
import com.cardnest.vault.ui.screens.lock.LockScreen
import com.cardnest.vault.ui.theme.CardNestTheme
import com.cardnest.vault.worker.NotificationHelper

/**
 * Single-activity entry point extending [FragmentActivity] as required by [androidx.biometric.BiometricPrompt].
 *
 * Enforces:
 * - Biometric / device credential lock gate on cold launch and after background auto-lock timeout.
 * - `FLAG_SECURE` screenshot and screen-recording blocking based on vault settings.
 */
class MainActivity : FragmentActivity() {

    private var authErrorMessage by mutableStateOf<String?>(null)
    private var noCredentialEnrolled by mutableStateOf(false)
    private var pendingDeepLinkCardId by mutableStateOf<Long?>(null)
    private var pendingShortcutAction by mutableStateOf<String?>(null)

    private val appContainer: AppContainer
        get() = (application as CardNestApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Apply FLAG_SECURE immediately before Compose renders the first frame
        ScreenSecurity.setSecureFlag(
            this,
            appContainer.appPreferences.getSettingsSnapshot().flagSecureEnabled
        )

        extractDeepLinkCardId(intent)

        setContent {
            val settings by appContainer.appPreferences.settings.collectAsStateWithLifecycle()
            val isLocked by appContainer.autoLockManager.isLocked.collectAsStateWithLifecycle()

            LaunchedEffect(settings.flagSecureEnabled) {
                ScreenSecurity.setSecureFlag(this@MainActivity, settings.flagSecureEnabled)
            }

            // Automatically prompt biometric unlock when the vault is locked
            LaunchedEffect(isLocked) {
                if (isLocked) {
                    noCredentialEnrolled = !BiometricAuthManager.canAuthenticate(this@MainActivity)
                    if (!noCredentialEnrolled) {
                        triggerBiometricPrompt()
                    }
                }
            }

            val strings = AppStringBundles.forLanguage(settings.appLanguage)
            CompositionLocalProvider(LocalAppStrings provides strings) {
                CardNestTheme(themeMode = settings.themeMode) {
                    if (isLocked) {
                        LockScreen(
                            errorMessage = authErrorMessage,
                            noCredentialEnrolled = noCredentialEnrolled,
                            onUnlockClick = { triggerBiometricPrompt() },
                            onContinueWithoutDeviceLock = {
                                authErrorMessage = null
                                appContainer.autoLockManager.unlock()
                            }
                        )
                    } else {
                        CardNestNavGraph(
                            container = appContainer,
                            flagSecureGlobal = settings.flagSecureEnabled,
                            initialDeepLinkCardId = pendingDeepLinkCardId,
                            initialShortcutAction = pendingShortcutAction,
                            onDeepLinkConsumed = {
                                pendingDeepLinkCardId = null
                                pendingShortcutAction = null
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLinkCardId(intent)
    }

    private fun extractDeepLinkCardId(intent: Intent?) {
        val cardId = intent?.getLongExtra(NotificationHelper.EXTRA_CARD_ID, -1L) ?: -1L
        if (cardId > 0L) {
            pendingDeepLinkCardId = cardId
        }
        val extraShortcut = intent?.getStringExtra(CardNestRoutes.EXTRA_SHORTCUT_ACTION)
        val actionShortcut = when (intent?.action) {
            "com.cardnest.vault.SHORTCUT_ADD_CARD" -> CardNestRoutes.SHORTCUT_ADD_CARD
            "com.cardnest.vault.SHORTCUT_SCAN_CARD" -> CardNestRoutes.SHORTCUT_SCAN_CARD
            "com.cardnest.vault.SHORTCUT_UPCOMING_BILLS" -> CardNestRoutes.SHORTCUT_UPCOMING_BILLS
            else -> extraShortcut
        }
        if (!actionShortcut.isNullOrBlank()) {
            pendingShortcutAction = actionShortcut
        }
    }

    private fun triggerBiometricPrompt() {
        authErrorMessage = null
        appContainer.autoLockManager.suppressNextBackgroundLock()
        BiometricAuthManager.authenticate(
            activity = this,
            onResult = { result ->
                when (result) {
                    AuthResult.Success -> {
                        authErrorMessage = null
                        noCredentialEnrolled = false
                        appContainer.autoLockManager.unlock()
                    }
                    AuthResult.Cancelled -> {
                        authErrorMessage = null
                    }
                    AuthResult.NoCredentialEnrolled -> {
                        noCredentialEnrolled = true
                        authErrorMessage = null
                    }
                    is AuthResult.Error -> {
                        authErrorMessage = result.message
                    }
                }
            }
        )
    }
}
