package com.example.campus_companion_prog.ui

import androidx.appcompat.app.AppCompatDelegate
import com.example.campus_companion_prog.data.LocalPreferences

/** Applies the Settings light/dark preference across the whole app. */
object ThemeHelper {
    fun applyFromPreferences(prefs: LocalPreferences) {
        AppCompatDelegate.setDefaultNightMode(
            if (prefs.darkModeEnabled) {
                AppCompatDelegate.MODE_NIGHT_YES
            } else {
                AppCompatDelegate.MODE_NIGHT_NO
            }
        )
    }
}
