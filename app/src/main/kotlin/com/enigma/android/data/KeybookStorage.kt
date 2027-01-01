package com.enigma.android.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SavedKeyEntry(
    val id: String,
    val name: String,
    val keyCode: String,
    val passphrase: String = "",
    val preferredMode: String = "STEALTH_AES"
)

data class ActiveImeConfig(
    val keyCode: String,
    val passphrase: String,
    val modeName: String
)

interface KeybookStorage {
    fun loadEntries(): List<SavedKeyEntry>
    fun saveEntries(entries: List<SavedKeyEntry>)
    fun loadActiveConfig(): ActiveImeConfig?
    fun saveActiveConfig(config: ActiveImeConfig)
    fun loadLanguage(): String
    fun saveLanguage(language: String)
}

class InMemoryKeybookStorage : KeybookStorage {
    private var entries: List<SavedKeyEntry> = emptyList()
    private var activeConfig: ActiveImeConfig? = null
    private var language: String = "FA"

    override fun loadEntries(): List<SavedKeyEntry> = entries
    override fun saveEntries(entries: List<SavedKeyEntry>) {
        this.entries = entries
    }

    override fun loadActiveConfig(): ActiveImeConfig? = activeConfig
    override fun saveActiveConfig(config: ActiveImeConfig) {
        this.activeConfig = config
    }

    override fun loadLanguage(): String = language
    override fun saveLanguage(language: String) {
        this.language = language
    }
}

/**
 * Persists saved Contact Keybook entries and the active IME session configuration.
 * Any saved passphrases are encrypted on-device using an AndroidKeyStore AES-256-GCM key
 * so they cannot be read in plaintext from SharedPreferences.
 */
class SharedPrefsKeybookStorage(context: Context) : KeybookStorage {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun getOrCreateKeystoreSecretKey(): SecretKey? {
        return try {
            val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
            if (existing != null) return existing

            val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEYSTORE_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGen.init(spec)
            keyGen.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    private fun encryptSecret(plain: String): String {
        if (plain.isEmpty()) return ""
        val key = getOrCreateKeystoreSecretKey() ?: return ""
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
            val packed = ByteArray(1 + iv.size + encrypted.size)
            packed[0] = iv.size.toByte()
            System.arraycopy(iv, 0, packed, 1, iv.size)
            System.arraycopy(encrypted, 0, packed, 1 + iv.size, encrypted.size)
            "KS1:" + Base64.encodeToString(packed, Base64.NO_WRAP)
        } catch (_: Exception) {
            ""
        }
    }

    private fun decryptSecret(stored: String): String {
        if (stored.isEmpty() || !stored.startsWith("KS1:")) return ""
        val key = getOrCreateKeystoreSecretKey() ?: return ""
        return try {
            val packed = Base64.decode(stored.removePrefix("KS1:"), Base64.NO_WRAP)
            val ivLen = packed[0].toInt() and 0xFF
            val iv = packed.copyOfRange(1, 1 + ivLen)
            val cipherBytes = packed.copyOfRange(1 + ivLen, packed.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            ""
        }
    }

    override fun loadEntries(): List<SavedKeyEntry> {
        val raw = prefs.getString(KEY_ENTRIES, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val id = obj.optString("id", "")
                    val name = obj.optString("name", "")
                    val keyCode = obj.optString("keyCode", "")
                    val encPass = obj.optString("encPass", "")
                    val mode = obj.optString("preferredMode", "STEALTH_AES")
                    if (id.isNotBlank() && name.isNotBlank() && keyCode.isNotBlank()) {
                        add(
                            SavedKeyEntry(
                                id = id,
                                name = name,
                                keyCode = keyCode,
                                passphrase = decryptSecret(encPass),
                                preferredMode = mode
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    override fun saveEntries(entries: List<SavedKeyEntry>) {
        val array = JSONArray()
        for (entry in entries) {
            val obj = JSONObject()
                .put("id", entry.id)
                .put("name", entry.name)
                .put("keyCode", entry.keyCode)
                .put("encPass", encryptSecret(entry.passphrase))
                .put("preferredMode", entry.preferredMode)
            array.put(obj)
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    override fun loadActiveConfig(): ActiveImeConfig? {
        val keyCode = prefs.getString(KEY_ACTIVE_KEY_CODE, null) ?: return null
        val encPass = prefs.getString(KEY_ACTIVE_ENC_PASS, "") ?: ""
        val mode = prefs.getString(KEY_ACTIVE_MODE, "STEALTH_AES") ?: "STEALTH_AES"
        return ActiveImeConfig(
            keyCode = keyCode,
            passphrase = decryptSecret(encPass),
            modeName = mode
        )
    }

    override fun saveActiveConfig(config: ActiveImeConfig) {
        prefs.edit()
            .putString(KEY_ACTIVE_KEY_CODE, config.keyCode)
            .putString(KEY_ACTIVE_ENC_PASS, encryptSecret(config.passphrase))
            .putString(KEY_ACTIVE_MODE, config.modeName)
            .apply()
    }

    override fun loadLanguage(): String {
        return prefs.getString(KEY_LANGUAGE, "FA") ?: "FA"
    }

    override fun saveLanguage(language: String) {
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
    }

    private companion object {
        const val PREFS_NAME = "enigma_keybook_prefs"
        const val KEY_ENTRIES = "saved_keys"
        const val KEY_ACTIVE_KEY_CODE = "active_ime_key_code"
        const val KEY_ACTIVE_ENC_PASS = "active_ime_enc_pass"
        const val KEY_ACTIVE_MODE = "active_ime_mode"
        const val KEY_LANGUAGE = "app_language"
        const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        const val KEYSTORE_ALIAS = "enigma_keybook_master_key"
    }
}
