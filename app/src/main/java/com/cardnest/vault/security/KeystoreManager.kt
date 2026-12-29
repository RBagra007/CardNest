package com.cardnest.vault.security

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.security.SecureRandom

/**
 * Manages the cryptographic root of trust for CardNest.
 *
 * 1. Creates/retrieves an AES-256-GCM MasterKey backed by the Android Keystore
 *    (hardware-backed TEE/StrongBox on supported devices).
 * 2. Opens an [EncryptedSharedPreferences] store encrypted with AES256-SIV keys
 *    and AES256-GCM values.
 * 3. Generates a 256-bit random passphrase via [SecureRandom] on first launch,
 *    persists it inside [EncryptedSharedPreferences], and exposes it as a
 *    zero-able [ByteArray] for SQLCipher.
 *
 * Security invariant: Never log, serialize, or expose the raw passphrase outside
 * database initialization.
 */
class KeystoreManager(context: Context) {

    private val appContext = context.applicationContext

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            appContext,
            PREFS_FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Returns the 32-byte (256-bit) SQLCipher database passphrase.
     * Callers should zero the returned array with [wipe] after passing it to SQLCipher.
     */
    @Synchronized
    fun getOrCreateDatabasePassphrase(): ByteArray {
        val existing = encryptedPrefs.getString(KEY_DB_PASSPHRASE, null)
        if (!existing.isNullOrEmpty()) {
            return Base64.decode(existing, Base64.NO_WRAP)
        }

        val generated = ByteArray(PASSPHRASE_BYTE_LENGTH)
        SecureRandom().nextBytes(generated)
        val encoded = Base64.encodeToString(generated, Base64.NO_WRAP)

        encryptedPrefs.edit()
            .putString(KEY_DB_PASSPHRASE, encoded)
            .commit() // Synchronous write to guarantee durability before DB creation

        return generated
    }

    /**
     * Removes the stored database passphrase (used only during a full vault wipe).
     */
    @Synchronized
    fun clearDatabasePassphrase() {
        encryptedPrefs.edit()
            .remove(KEY_DB_PASSPHRASE)
            .commit()
    }

    companion object {
        private const val PREFS_FILE_NAME = "cardnest_secure_keystore_prefs"
        private const val KEY_DB_PASSPHRASE = "sqlcipher_db_passphrase_v1"
        private const val PASSPHRASE_BYTE_LENGTH = 32

        /**
         * Overwrites sensitive bytes in memory immediately after use.
         */
        fun wipe(sensitiveBytes: ByteArray) {
            sensitiveBytes.fill(0)
        }
    }
}
