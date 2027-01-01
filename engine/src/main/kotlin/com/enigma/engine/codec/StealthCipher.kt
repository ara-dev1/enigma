package com.enigma.engine.codec

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Modern authenticated encryption mode ("Stealth AES-256-GCM") combining the user's
 * Enigma key configuration with a personal passphrase via PBKDF2-HMAC-SHA256.
 *
 * Output format: ENX1:<url-safe-base64(salt[16] || nonce[12] || aes_gcm_ciphertext_and_tag)>
 */
object StealthCipher {
    private const val PREFIX = "ENX1:"
    private const val AAD_TAG = "ENX1"
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BITS = 128
    private const val KEY_BITS = 256
    private const val PBKDF2_ITERATIONS = 100_000

    private val secureRandom = SecureRandom()

    private fun deriveKey(
        keyConfig: EnigmaKeyConfig,
        passphrase: String,
        salt: ByteArray
    ): SecretKeySpec {
        // Canonicalize without rotor stepping ambiguity by using the exact EnigmaKeyConfig
        val canonicalKey = KeyCodec.encode(keyConfig)
        val combinedChars = ("$canonicalKey\u0000$passphrase").toCharArray()
        val spec = PBEKeySpec(combinedChars, salt, PBKDF2_ITERATIONS, KEY_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val secretBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(secretBytes, "AES")
        } finally {
            spec.clearPassword()
            combinedChars.fill('\u0000')
        }
    }

    fun encrypt(
        plainText: String,
        keyConfig: EnigmaKeyConfig,
        passphrase: String
    ): Result<String> = runCatching {
        require(plainText.isNotEmpty()) { "Message cannot be empty." }
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters." }

        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val nonce = ByteArray(NONCE_BYTES).also { secureRandom.nextBytes(it) }
        val secretKey = deriveKey(keyConfig, passphrase, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(AAD_TAG.toByteArray(Charsets.UTF_8))

        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val packed = ByteArray(SALT_BYTES + NONCE_BYTES + cipherBytes.size)
        System.arraycopy(salt, 0, packed, 0, SALT_BYTES)
        System.arraycopy(nonce, 0, packed, SALT_BYTES, NONCE_BYTES)
        System.arraycopy(cipherBytes, 0, packed, SALT_BYTES + NONCE_BYTES, cipherBytes.size)

        PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(packed)
    }

    fun decrypt(
        cipherText: String,
        keyConfig: EnigmaKeyConfig,
        passphrase: String
    ): Result<String> = runCatching {
        val trimmed = cipherText.trim()
        require(trimmed.startsWith(PREFIX)) {
            "Expected Stealth ciphertext starting with $PREFIX"
        }
        require(passphrase.length >= 4) { "Passphrase must be at least 4 characters." }

        val encodedPayload = trimmed.removePrefix(PREFIX).filter { !it.isWhitespace() }
        val packed = Base64.getUrlDecoder().decode(encodedPayload)
        require(packed.size > SALT_BYTES + NONCE_BYTES + 16) {
            "Ciphertext is truncated or corrupted."
        }

        val salt = packed.copyOfRange(0, SALT_BYTES)
        val nonce = packed.copyOfRange(SALT_BYTES, SALT_BYTES + NONCE_BYTES)
        val cipherBytes = packed.copyOfRange(SALT_BYTES + NONCE_BYTES, packed.size)

        val secretKey = deriveKey(keyConfig, passphrase, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(AAD_TAG.toByteArray(Charsets.UTF_8))

        val plainBytes = try {
            cipher.doFinal(cipherBytes)
        } catch (_: Exception) {
            throw IllegalArgumentException(
                "Decryption failed: wrong Enigma key, wrong passphrase, or tampered message."
            )
        }
        String(plainBytes, Charsets.UTF_8)
    }

    fun isStealthCiphertext(text: String): Boolean = text.trim().startsWith(PREFIX)
}
