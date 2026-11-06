package com.example.campus_companion_prog.ui.activities

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.auth.BiometricCredentialsStore
import com.example.campus_companion_prog.auth.BiometricHelper
import com.example.campus_companion_prog.data.AuthRepository
import com.example.campus_companion_prog.data.LocalPreferences
import com.example.campus_companion_prog.databinding.ActivitySignInBinding
import kotlinx.coroutines.launch

/**
 * Existing users — email + password, or biometric unlock when Settings biometric
 * is on and encrypted credentials (or an existing Firebase session) are available.
 */
class SignInActivity : LocalizedActivity() {

    private lateinit var binding: ActivitySignInBinding
    private val authRepository = AuthRepository()
    private lateinit var localPreferences: LocalPreferences
    private var biometricPromptShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySignInBinding.inflate(layoutInflater)
        localPreferences = LocalPreferences(this)
        setContentView(binding.root)
        window.statusBarColor = getColor(R.color.sign_in_status_bar)
        Log.d(TAG, "onCreate — signedIn=${authRepository.isSignedIn()} bio=${localPreferences.biometricEnabled}")

        binding.btnBack.setOnClickListener {
            startActivity(Intent(this, LaunchActivity::class.java))
            finish()
        }

        binding.tvNewHereHint.setOnClickListener {
            startActivity(Intent(this, CreateAccountActivity::class.java))
            finish()
        }

        binding.btnMicrosoftSso.setOnClickListener {
            attemptSignIn()
        }

        refreshBiometricButton()
        binding.btnBiometric.setOnClickListener { startBiometricUnlock() }
    }

    override fun onResume() {
        super.onResume()
        refreshBiometricButton()
        if (!biometricPromptShown && isBiometricReady()) {
            biometricPromptShown = true
            startBiometricUnlock()
        }
    }

    private fun isBiometricReady(): Boolean {
        if (!localPreferences.biometricEnabled) return false
        if (!BiometricHelper.canAuthenticate(this)) return false
        return authRepository.isSignedIn() || BiometricCredentialsStore.hasCredentials(this)
    }

    private fun refreshBiometricButton() {
        binding.btnBiometric.visibility = if (isBiometricReady()) View.VISIBLE else View.GONE
    }

    private fun startBiometricUnlock() {
        if (!isBiometricReady()) {
            Toast.makeText(
                this,
                getString(R.string.biometric_sign_in_setup_hint),
                Toast.LENGTH_LONG
            ).show()
            return
        }

        BiometricHelper.prompt(
            activity = this,
            title = getString(R.string.biometric_login),
            subtitle = getString(R.string.unlock_with_biometrics),
            onSuccess = { completeBiometricUnlock() },
            onError = { msg ->
                Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
            }
        )
    }

    private fun completeBiometricUnlock() {
        // Existing Firebase session — just enter the app.
        if (authRepository.isSignedIn()) {
            goMain()
            return
        }

        val stored = BiometricCredentialsStore.load(this)
        if (stored == null) {
            Toast.makeText(this, getString(R.string.biometric_sign_in_setup_hint), Toast.LENGTH_LONG).show()
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            val result = authRepository.signIn(stored.first, stored.second)
            setLoading(false)
            result.onSuccess {
                goMain()
            }.onFailure { error ->
                BiometricCredentialsStore.clear(this@SignInActivity)
                Toast.makeText(
                    this@SignInActivity,
                    error.message ?: getString(R.string.biometric_sign_in_setup_hint),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun attemptSignIn() {
        val email = binding.etStudentEmail.text?.toString().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        setLoading(true)
        lifecycleScope.launch {
            val result = authRepository.signIn(email, password)
            setLoading(false)

            result.onSuccess { profile ->
                Log.i(TAG, "Sign-in completed")
                if (localPreferences.biometricEnabled) {
                    BiometricCredentialsStore.save(this@SignInActivity, email, password)
                }
                Toast.makeText(
                    this@SignInActivity,
                    getString(R.string.welcome_back, profile.name),
                    Toast.LENGTH_SHORT
                ).show()
                goMain()
            }.onFailure { error ->
                Log.w(TAG, "Sign-in failed: ${error.message}")
                Toast.makeText(
                    this@SignInActivity,
                    error.message ?: "Sign-in failed",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun goMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun setLoading(loading: Boolean) {
        binding.btnMicrosoftSso.isEnabled = !loading
        binding.btnMicrosoftSso.text = if (loading) getString(R.string.signing_in) else getString(R.string.sign_in)
        binding.etStudentEmail.isEnabled = !loading
        binding.etPassword.isEnabled = !loading
        binding.btnBiometric.isEnabled = !loading
        if (loading) {
            binding.btnBiometric.visibility = View.INVISIBLE
        } else {
            refreshBiometricButton()
        }
    }

    companion object {
        private const val TAG = "SignInActivity"
    }
}
