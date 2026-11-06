package com.example.campus_companion_prog.auth

import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

object BiometricHelper {

    private const val TAG = "BiometricHelper"

    /** Prefer biometrics only — more reliable on Samsung than BIOMETRIC + DEVICE_CREDENTIAL. */
    private const val AUTHENTICATORS = BiometricManager.Authenticators.BIOMETRIC_WEAK

    fun canAuthenticate(activity: FragmentActivity): Boolean {
        val manager = BiometricManager.from(activity)
        val result = manager.canAuthenticate(AUTHENTICATORS)
        Log.d(TAG, "canAuthenticate result=$result")
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun prompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (!canAuthenticate(activity)) {
            onError(activity.getString(com.example.campus_companion_prog.R.string.biometric_unavailable))
            return
        }

        // Prompt only when the window is ready — calling from onCreate often no-ops on Samsung.
        activity.window.decorView.post {
            if (activity.isFinishing || activity.isDestroyed) return@post
            showPrompt(activity, title, subtitle, onSuccess, onError)
        }
    }

    private fun showPrompt(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    Log.i(TAG, "Biometric success")
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    Log.w(TAG, "Biometric error $errorCode $errString")
                    if (errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString().ifBlank { "Biometric unlock cancelled." })
                        return
                    }
                    onError(errString.toString().ifBlank { "Biometric unlock failed." })
                }

                override fun onAuthenticationFailed() {
                    Log.w(TAG, "Biometric failed (unrecognised)")
                }
            }
        )

        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(AUTHENTICATORS)
                .setNegativeButtonText(activity.getString(android.R.string.cancel))
                .build()
        )
    }
}
