package com.clearsms.app.data.crypto

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Pure JVM-compatible AES-256-GCM encryption utility for local backups.
 * Key derivation uses PBKDF2WithHmacSHA256 with a random 16-byte salt and 120,000 iterations.
 */
object BackupCryptoManager {

    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val KDF_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_LENGTH_BITS = 128

    data class EncryptedPayload(
        val saltBase64: String,
        val ivBase64: String,
        val ciphertextBase64: String,
        val sha256Checksum: String
    )

    fun encrypt(plaintext: ByteArray, passphrase: String): EncryptedPayload {
        require(passphrase.length >= 6) { "Passphrase must be at least 6 characters." }
        val random = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { random.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { random.nextBytes(it) }

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext)

        return EncryptedPayload(
            saltBase64 = encodeB64(salt),
            ivBase64 = encodeB64(iv),
            ciphertextBase64 = encodeB64(ciphertext),
            sha256Checksum = sha256Hex(plaintext)
        )
    }

    fun decrypt(payload: EncryptedPayload, passphrase: String): ByteArray {
        val salt = decodeB64(payload.saltBase64)
        val iv = decodeB64(payload.ivBase64)
        val ciphertext = decodeB64(payload.ciphertextBase64)

        val key = deriveKey(passphrase, salt)
        val cipher = Cipher.getInstance(ALGORITHM)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_LENGTH_BITS, iv))
        val plaintext = cipher.doFinal(ciphertext)

        val actualChecksum = sha256Hex(plaintext)
        if (actualChecksum != payload.sha256Checksum) {
            throw SecurityException("Backup checksum verification failed.")
        }
        return plaintext
    }

    fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deriveKey(passphrase: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        val secretKey = SecretKeyFactory.getInstance(KDF_ALGORITHM).generateSecret(spec)
        return SecretKeySpec(secretKey.encoded, "AES")
    }

    private fun encodeB64(bytes: ByteArray): String =
        java.util.Base64.getEncoder().encodeToString(bytes)

    private fun decodeB64(str: String): ByteArray =
        java.util.Base64.getDecoder().decode(str)
}
