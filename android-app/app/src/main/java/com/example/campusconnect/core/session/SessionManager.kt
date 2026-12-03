package com.example.campusconnect.core.session

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.google.gson.JsonParser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object SessionManager {

    private const val PREF_NAME = "campus_connect_session"
    // Legacy plaintext key is read only during one-time migration.
    private const val LEGACY_KEY_ACCESS_TOKEN = "access_token"
    private const val KEY_ACCESS_TOKEN = "access_token_encrypted"
    private const val KEY_REFRESH_TOKEN = "refresh_token_encrypted"
    private const val KEY_ACCOUNT_ROLE = "account_role"

    private const val KEY_ALIAS = "campus_connect_session_aes"
    private const val ANDROID_KEY_STORE = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_IV_LENGTH = 12
    private const val GCM_TAG_BITS = 128

    private lateinit var preferences: SharedPreferences
    private val _sessionVersion = MutableStateFlow(0L)
    val sessionVersion: StateFlow<Long> = _sessionVersion.asStateFlow()
    private val _accountRole = MutableStateFlow<AppRole?>(null)
    val accountRole: StateFlow<AppRole?> = _accountRole.asStateFlow()

    fun initialize(context: Context) {
        preferences = context.applicationContext.getSharedPreferences(
            PREF_NAME,
            Context.MODE_PRIVATE
        )
        migrateLegacyAccessToken()
        _accountRole.value = AppRole.parse(preferences.getString(KEY_ACCOUNT_ROLE, null))
    }

    /**
     * Access and refresh credentials are encrypted with an AES-GCM key held by
     * Android Keystore. The refresh token is never persisted as plaintext.
     */
    fun saveSession(accessToken: String, refreshToken: String?, role: AppRole) {
        checkInitialized()
        require(accessToken.isNotBlank()) { "Access token cannot be blank." }

        val editor = preferences.edit()
            .putString(KEY_ACCESS_TOKEN, encrypt(accessToken))
            .putString(KEY_ACCOUNT_ROLE, role.name)
            .remove(LEGACY_KEY_ACCESS_TOKEN)

        if (refreshToken.isNullOrBlank()) {
            editor.remove(KEY_REFRESH_TOKEN)
        } else {
            editor.putString(KEY_REFRESH_TOKEN, encrypt(refreshToken))
        }

        editor.apply()
        _accountRole.value = role
        _sessionVersion.value += 1
    }

    /** Compatibility helper for code paths that only have an access token. */
    fun saveToken(token: String, role: AppRole) {
        saveSession(token, null, role)
    }

    /** Refresh the cached role only from a successful authenticated /auth/me response. */
    fun updateAccountRole(role: AppRole) {
        checkInitialized()
        preferences.edit().putString(KEY_ACCOUNT_ROLE, role.name).apply()
        _accountRole.value = role
        _sessionVersion.value += 1
    }

    fun getToken(): String? {
        checkInitialized()
        return decryptPreference(KEY_ACCESS_TOKEN)
    }

    fun getRefreshToken(): String? {
        checkInitialized()
        return decryptPreference(KEY_REFRESH_TOKEN)
    }

    /** Reads the backend user ID from the subject of the saved authenticated JWT. */
    fun getAuthenticatedUserId(): Int? = runCatching {
        val payload = getToken()
            ?.split('.')
            ?.getOrNull(1)
            ?.let { Base64.decode(it, Base64.URL_SAFE or Base64.NO_PADDING or Base64.NO_WRAP) }
            ?.toString(Charsets.UTF_8)
            ?: return null
        JsonParser()
            .parse(payload)
            .asJsonObject
            .get("sub")
            ?.asString
            ?.toIntOrNull()
    }.getOrNull()

    fun clearSession() {
        checkInitialized()
        preferences.edit()
            .remove(KEY_ACCESS_TOKEN)
            .remove(KEY_REFRESH_TOKEN)
            .remove(LEGACY_KEY_ACCESS_TOKEN)
            .remove(KEY_ACCOUNT_ROLE)
            .apply()
        _accountRole.value = null
        _sessionVersion.value += 1
    }

    fun isLoggedIn(): Boolean {
        return !getToken().isNullOrBlank()
    }

    private fun migrateLegacyAccessToken() {
        val legacy = preferences.getString(LEGACY_KEY_ACCESS_TOKEN, null)
        if (!legacy.isNullOrBlank() && preferences.getString(KEY_ACCESS_TOKEN, null).isNullOrBlank()) {
            runCatching {
                preferences.edit()
                    .putString(KEY_ACCESS_TOKEN, encrypt(legacy))
                    .remove(LEGACY_KEY_ACCESS_TOKEN)
                    .apply()
            }.onFailure {
                // If the keystore cannot migrate the old token, fail closed.
                preferences.edit()
                    .remove(LEGACY_KEY_ACCESS_TOKEN)
                    .remove(KEY_REFRESH_TOKEN)
                    .remove(KEY_ACCOUNT_ROLE)
                    .apply()
            }
        } else {
            preferences.edit().remove(LEGACY_KEY_ACCESS_TOKEN).apply()
        }
    }

    private fun decryptPreference(key: String): String? {
        val encrypted = preferences.getString(key, null) ?: return null
        return runCatching { decrypt(encrypted) }.getOrElse {
            // Invalidated/corrupt local credentials must not be sent to the backend.
            clearSession()
            null
        }
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val ciphertext = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        val combined = cipher.iv + ciphertext
        return Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val combined = Base64.decode(value, Base64.NO_WRAP)
        require(combined.size > GCM_IV_LENGTH) { "Invalid encrypted session value." }
        val iv = combined.copyOfRange(0, GCM_IV_LENGTH)
        val ciphertext = combined.copyOfRange(GCM_IV_LENGTH, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateKey(),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun checkInitialized() {
        check(::preferences.isInitialized) {
            "SessionManager.initialize(context) must be called first"
        }
    }
}
