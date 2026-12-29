package com.cardnest.vault.security

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts and decrypts portable `.cardnest` offline backup files using:
 * - PBKDF2WithHmacSHA256 (120,000 iterations, random 16-byte salt)
 * - AES-256-GCM (random 12-byte IV, 128-bit authentication tag)
 *
 * File format (binary):
 * `[4 bytes magic "CNBK"][1 byte version=1][16 bytes salt][12 bytes IV][ciphertext+tag]`
 */
object VaultBackupCrypto {

    private val MAGIC = byteArrayOf('C'.code.toByte(), 'N'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun encrypt(plaintextUtf8: ByteArray, password: CharArray): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintextUtf8)

        return ByteBuffer.allocate(MAGIC.size + 1 + SALT_BYTES + IV_BYTES + ciphertext.size)
            .put(MAGIC)
            .put(VERSION)
            .put(salt)
            .put(iv)
            .put(ciphertext)
            .array()
    }

    fun decrypt(blob: ByteArray, password: CharArray): ByteArray {
        val headerSize = MAGIC.size + 1 + SALT_BYTES + IV_BYTES
        require(blob.size > headerSize) { "Invalid backup file format." }

        val buffer = ByteBuffer.wrap(blob)
        val magic = ByteArray(MAGIC.size).also { buffer.get(it) }
        require(magic.contentEquals(MAGIC)) { "Not a valid .cardnest backup file." }

        val version = buffer.get()
        require(version == VERSION) { "Unsupported backup version: $version" }

        val salt = ByteArray(SALT_BYTES).also { buffer.get(it) }
        val iv = ByteArray(IV_BYTES).also { buffer.get(it) }
        val ciphertext = ByteArray(buffer.remaining()).also { buffer.get(it) }

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val keyBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(keyBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }
}
