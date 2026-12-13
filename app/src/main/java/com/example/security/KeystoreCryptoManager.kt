package com.example.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.example.config.AppConfig
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore AES-256-GCM encryption manager.
 * Generates non-exportable device-bound keys per user UID so private profile data
 * and saved UPI IDs can ONLY be decrypted by the account creator on their verified device.
 */
object KeystoreCryptoManager {
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH_BYTES = 12
    private const val GCM_TAG_LENGTH_BITS = 128

    private val UPI_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9]{2,32}$")

    fun ensureKeyForAlias(alias: String): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(alias, null) as? SecretKey
        if (existing != null) return existing

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE,
        )
        val spec = KeyGenParameterSpec.Builder(
            alias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    fun encrypt(alias: String, plaintext: String): String {
        val secretKey = ensureKeyForAlias(alias)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext.toByteArray(StandardCharsets.UTF_8))
        val combined = ByteArray(iv.size + ciphertext.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    fun decrypt(alias: String, encodedPayload: String): Result<String> = runCatching {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val secretKey = keyStore.getKey(alias, null) as? SecretKey
            ?: error("Hardware decryption key is not present on this device.")
        val combined = Base64.decode(encodedPayload, Base64.NO_WRAP)
        require(combined.size > GCM_IV_LENGTH_BYTES) { "Encrypted vault payload is invalid." }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH_BYTES)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH_BYTES, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_LENGTH_BITS, iv))
        val plaintextBytes = cipher.doFinal(ciphertext)
        String(plaintextBytes, StandardCharsets.UTF_8)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun normalizePhoneDigits(raw: String): String = raw.filter { it.isDigit() }

    fun maskPhone(phone: String): String {
        val digits = normalizePhoneDigits(phone)
        if (digits.length < 4) return "••••"
        return "+${digits.dropLast(4).replace(Regex("\\d"), "•")}${digits.takeLast(4)}"
    }

    fun maskUpiId(upi: String): String {
        val trimmed = upi.trim()
        val atIdx = trimmed.indexOf('@')
        if (atIdx <= 2) return trimmed
        val prefix = trimmed.substring(0, 2)
        val handle = trimmed.substring(atIdx)
        return "$prefix••••$handle"
    }

    fun isValidUpiId(upi: String): Boolean = UPI_REGEX.matches(upi.trim())

    /**
     * Constant-time verification of App Owner Mobile Number + Password against salted SHA-256 hash.
     */
    fun verifyOwnerCredentials(phoneInput: String, passwordInput: String): Boolean {
        val digits = normalizePhoneDigits(phoneInput)
        if (digits.length < 10) return false
        val phoneMatches = MessageDigest.isEqual(
            digits.takeLast(10).toByteArray(StandardCharsets.UTF_8),
            AppConfig.OWNER_PHONE_LAST_10.toByteArray(StandardCharsets.UTF_8),
        )
        val computedHash = sha256Hex("${AppConfig.OWNER_PASSWORD_SALT}:${passwordInput.trim()}")
        val passwordMatches = MessageDigest.isEqual(
            computedHash.toByteArray(StandardCharsets.UTF_8),
            AppConfig.OWNER_PASSWORD_SHA256.toByteArray(StandardCharsets.UTF_8),
        )
        return phoneMatches && passwordMatches
    }
}
