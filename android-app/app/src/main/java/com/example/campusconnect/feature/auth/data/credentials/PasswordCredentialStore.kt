package com.example.campusconnect.feature.auth.data.credentials

import android.content.Context
import androidx.credentials.CreatePasswordRequest
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetPasswordOption
import androidx.credentials.PasswordCredential
import kotlinx.coroutines.CancellationException

/**
 * Delegates password storage and retrieval to the user's configured password manager.
 * Campus Connect never persists the account password itself.
 */
object PasswordCredentialStore {

    private const val PREFERENCES_NAME = "campus_connect_credential_preferences"
    private const val KEY_PROMPTED_USER = "password_save_prompted_user"

    /** Credential Manager has no silent query for an existing password.
     * Remember that this username has already been offered the save flow.
     */
    fun shouldOfferSavePassword(context: Context, username: String): Boolean {
        if (username.isBlank()) return false
        val promptedUser = context.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        ).getString(KEY_PROMPTED_USER, null)
        return !promptedUser.equals(username.trim(), ignoreCase = true)
    }

    fun markSavePasswordPrompted(context: Context, username: String) {
        if (username.isBlank()) return
        context.getSharedPreferences(
            PREFERENCES_NAME,
            Context.MODE_PRIVATE
        ).edit().putString(KEY_PROMPTED_USER, username.trim()).apply()
    }

    data class SavedPassword(
        val username: String,
        val password: String
    )

    suspend fun getSavedPassword(context: Context): SavedPassword? {
        return try {
            val credentialManager = CredentialManager.create(context)
            val result = credentialManager.getCredential(
                context = context,
                request = GetCredentialRequest.Builder()
                    .addCredentialOption(GetPasswordOption())
                    .build()
            )
            val credential = result.credential as? PasswordCredential ?: return null
            SavedPassword(credential.id, credential.password)
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePassword(
        context: Context,
        username: String,
        password: String
    ): Boolean {
        if (username.isBlank() || password.isBlank()) return false

        return try {
            CredentialManager.create(context).createCredential(
                context = context,
                request = CreatePasswordRequest(
                    id = username.trim(),
                    password = password
                )
            )
            true
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            false
        }
    }

    /** Updates an existing saved credential after the user changes their password. */
    suspend fun updateExistingPassword(
        context: Context,
        newPassword: String
    ): Boolean {
        if (newPassword.isBlank()) return false
        val saved = getSavedPassword(context) ?: return false
        return savePassword(context, saved.username, newPassword)
    }
}
