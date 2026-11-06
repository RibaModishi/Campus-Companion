package com.example.campus_companion_prog.auth

import android.content.Context
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Stores the last successful email/password behind EncryptedSharedPreferences
 * so biometric unlock can re-authenticate with Firebase after Sign Out.
 */
object BiometricCredentialsStore {

    private const val TAG = "BiometricCreds"
    private const val PREFS = "campus_biometric_creds"
    private const val KEY_EMAIL = "email"
    private const val KEY_PASSWORD = "password"

    fun hasCredentials(context: Context): Boolean {
        val prefs = prefs(context) ?: return false
        return !prefs.getString(KEY_EMAIL, null).isNullOrBlank() &&
            !prefs.getString(KEY_PASSWORD, null).isNullOrBlank()
    }

    fun save(context: Context, email: String, password: String) {
        val prefs = prefs(context) ?: return
        prefs.edit()
            .putString(KEY_EMAIL, email.trim().lowercase())
            .putString(KEY_PASSWORD, password)
            .apply()
        Log.i(TAG, "Stored credentials for biometric unlock")
    }

    fun load(context: Context): Pair<String, String>? {
        val prefs = prefs(context) ?: return null
        val email = prefs.getString(KEY_EMAIL, null)?.takeIf { it.isNotBlank() } ?: return null
        val password = prefs.getString(KEY_PASSWORD, null)?.takeIf { it.isNotBlank() } ?: return null
        return email to password
    }

    fun clear(context: Context) {
        prefs(context)?.edit()?.clear()?.apply()
        Log.i(TAG, "Cleared biometric credentials")
    }

    private fun prefs(context: Context) = try {
        val masterKey = MasterKey.Builder(context.applicationContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context.applicationContext,
            PREFS,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    } catch (ex: Exception) {
        Log.e(TAG, "Encrypted prefs unavailable", ex)
        null
    }
}
