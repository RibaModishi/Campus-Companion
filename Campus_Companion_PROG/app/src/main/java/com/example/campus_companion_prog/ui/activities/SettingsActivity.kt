package com.example.campus_companion_prog.ui.activities

import android.content.Intent
import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.appcompat.app.AlertDialog
import androidx.lifecycle.lifecycleScope
import coil.load
import coil.transform.CircleCropTransformation
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.auth.BiometricCredentialsStore
import com.example.campus_companion_prog.auth.BiometricHelper
import com.example.campus_companion_prog.data.AuthRepository
import com.example.campus_companion_prog.data.LocalPreferences
import com.example.campus_companion_prog.data.ProfilePhotoRepository
import com.example.campus_companion_prog.databinding.ActivitySettingsBinding
import com.example.campus_companion_prog.i18n.LocaleHelper
import com.example.campus_companion_prog.ui.ThemeHelper
import kotlinx.coroutines.launch

/**
 * Settings — profile from API, preferred language (API + local LocaleHelper),
 * push/biometric toggles, and Firebase Storage profile photo (Riba blob storage).
 */
class SettingsActivity : LocalizedActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private val authRepository = AuthRepository()
    private val photoRepository = ProfilePhotoRepository()
    private lateinit var localPreferences: LocalPreferences

    /** Avoid firing switch listeners while we hydrate UI from disk/API. */
    private var suppressSwitchCallbacks = false

    private val pickProfilePhoto = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@registerForActivityResult
        uploadProfilePhoto(uri)
    }

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        localPreferences.pushNotificationsEnabled = granted
        binding.switchPushNotifications.isChecked = granted
        Toast.makeText(
            this,
            if (granted) getString(R.string.push_enabled) else getString(R.string.push_permission_denied),
            Toast.LENGTH_SHORT
        ).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySettingsBinding.inflate(layoutInflater)
        localPreferences = LocalPreferences(this)
        setContentView(binding.root)
        ensureSystemNavigationVisible()

        binding.btnSettingsBack.setOnClickListener { finish() }

        binding.btnDisplayNamePhoto.setOnClickListener {
            pickProfilePhoto.launch("image/*")
        }

        binding.btnLanguage.setOnClickListener { showLanguagePicker() }

        suppressSwitchCallbacks = true
        binding.switchPushNotifications.isChecked = localPreferences.pushNotificationsEnabled
        binding.switchBiometric.isChecked = localPreferences.biometricEnabled
        binding.switchDarkMode.isChecked = localPreferences.darkModeEnabled
        suppressSwitchCallbacks = false

        binding.switchPushNotifications.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (isChecked && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                return@setOnCheckedChangeListener
            }
            localPreferences.pushNotificationsEnabled = isChecked
            Toast.makeText(
                this,
                if (isChecked) getString(R.string.push_enabled)
                else getString(R.string.push_disabled),
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            localPreferences.darkModeEnabled = isChecked
            ThemeHelper.applyFromPreferences(localPreferences)
            Toast.makeText(
                this,
                if (isChecked) getString(R.string.dark_mode_enabled)
                else getString(R.string.dark_mode_disabled),
                Toast.LENGTH_SHORT
            ).show()
        }

        binding.switchBiometric.setOnCheckedChangeListener { _, isChecked ->
            if (suppressSwitchCallbacks) return@setOnCheckedChangeListener
            if (isChecked) {
                if (!BiometricHelper.canAuthenticate(this)) {
                    suppressSwitchCallbacks = true
                    binding.switchBiometric.isChecked = false
                    suppressSwitchCallbacks = false
                    Toast.makeText(this, getString(R.string.biometric_unavailable), Toast.LENGTH_LONG).show()
                    return@setOnCheckedChangeListener
                }
                BiometricHelper.prompt(
                    activity = this,
                    title = getString(R.string.biometric_login),
                    subtitle = getString(R.string.confirm_biometric),
                    onSuccess = {
                        localPreferences.biometricEnabled = true
                        val hasCreds = BiometricCredentialsStore.hasCredentials(this)
                        Toast.makeText(
                            this,
                            if (hasCreds) getString(R.string.biometric_enabled)
                            else getString(R.string.biometric_enabled_need_password_once),
                            Toast.LENGTH_LONG
                        ).show()
                    },
                    onError = { msg ->
                        suppressSwitchCallbacks = true
                        binding.switchBiometric.isChecked = false
                        suppressSwitchCallbacks = false
                        localPreferences.biometricEnabled = false
                        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
                    }
                )
            } else {
                localPreferences.biometricEnabled = false
                BiometricCredentialsStore.clear(this)
                Toast.makeText(this, getString(R.string.biometric_disabled), Toast.LENGTH_SHORT).show()
            }
        }

        binding.btnClearCache.setOnClickListener {
            localPreferences.clearLocalCache()
            Toast.makeText(this, getString(R.string.cache_cleared), Toast.LENGTH_SHORT).show()
        }

        binding.btnSignOut.setOnClickListener { signOut() }

        loadProfile()
        showAvatar(photoRepository.currentPhotoUrl(this))
    }

    private fun uploadProfilePhoto(uri: Uri) {
        Toast.makeText(this, getString(R.string.profile_photo_uploading), Toast.LENGTH_SHORT).show()
        lifecycleScope.launch {
            photoRepository.uploadAvatar(this@SettingsActivity, uri)
                .onSuccess { profile ->
                    showAvatar(profile.photoUrl)
                    Toast.makeText(
                        this@SettingsActivity,
                        getString(R.string.profile_photo_updated),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .onFailure { error ->
                    Log.w(TAG, "Photo upload failed: ${error.message}")
                    Toast.makeText(
                        this@SettingsActivity,
                        error.message ?: getString(R.string.profile_photo_failed),
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun showAvatar(url: String?) {
        if (url.isNullOrBlank()) {
            binding.ivAccountAvatar.visibility = View.GONE
            binding.tvAccountInitials.visibility = View.VISIBLE
            return
        }
        binding.ivAccountAvatar.visibility = View.VISIBLE
        binding.tvAccountInitials.visibility = View.GONE
        binding.ivAccountAvatar.load(url) {
            transformations(CircleCropTransformation())
            crossfade(true)
        }
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            authRepository.getProfile()
                .onSuccess { profile ->
                    Log.i(TAG, "Loaded settings profile language=${profile.preferredLanguage}")
                    binding.tvAccountName.text = profile.name
                    binding.tvAccountEmail.text = profile.email
                    binding.tvAccountInitials.text = initialsFor(profile.name)
                    localPreferences.preferredLanguage = profile.preferredLanguage
                    binding.tvSelectedLanguage.text = languageLabel(profile.preferredLanguage)
                    if (!profile.photoUrl.isNullOrBlank()) {
                        localPreferences.profilePhotoUrl = profile.photoUrl
                        showAvatar(profile.photoUrl)
                    }
                }
                .onFailure { error ->
                    Log.w(TAG, "Failed to load profile: ${error.message}")
                    binding.tvSelectedLanguage.text = languageLabel(localPreferences.preferredLanguage)
                    Toast.makeText(
                        this@SettingsActivity,
                        error.message ?: "Could not load profile",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }
    }

    private fun showLanguagePicker() {
        val options = arrayOf(
            getString(R.string.lang_english),
            getString(R.string.lang_zulu),
            getString(R.string.lang_afrikaans)
        )
        val codes = arrayOf("en", "zu", "af")

        AlertDialog.Builder(this)
            .setTitle(getString(R.string.preferred_language))
            .setItems(options) { _, which ->
                saveLanguage(codes[which])
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun saveLanguage(code: String) {
        lifecycleScope.launch {
            localPreferences.preferredLanguage = code
            authRepository.updatePreferredLanguage(code)
                .onSuccess { profile ->
                    binding.tvSelectedLanguage.text = languageLabel(profile.preferredLanguage)
                    Toast.makeText(
                        this@SettingsActivity,
                        getString(R.string.language_updated),
                        Toast.LENGTH_SHORT
                    ).show()
                    LocaleHelper.applyAppLocale(code)
                }
                .onFailure {
                    binding.tvSelectedLanguage.text = languageLabel(code)
                    Toast.makeText(
                        this@SettingsActivity,
                        getString(R.string.language_device_only),
                        Toast.LENGTH_LONG
                    ).show()
                    LocaleHelper.applyAppLocale(code)
                }
        }
    }

    private fun signOut() {
        authRepository.signOut()
        Toast.makeText(this, getString(R.string.sign_out), Toast.LENGTH_SHORT).show()
        startActivity(
            Intent(this, LaunchActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
        )
        finish()
    }

    private fun languageLabel(code: String): String = when (code.lowercase()) {
        "zu" -> "isiZulu ∨"
        "af" -> "Afrikaans ∨"
        else -> "English ∨"
    }

    private fun initialsFor(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 && parts[0].isNotEmpty() -> parts[0].take(2).uppercase()
            else -> "?"
        }
    }

    companion object {
        private const val TAG = "SettingsActivity"
    }
}
