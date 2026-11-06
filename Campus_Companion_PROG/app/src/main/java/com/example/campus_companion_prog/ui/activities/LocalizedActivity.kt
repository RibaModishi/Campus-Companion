package com.example.campus_companion_prog.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.campus_companion_prog.R
import com.example.campus_companion_prog.data.LocalPreferences
import com.example.campus_companion_prog.i18n.LocaleHelper

/** Applies preferred language and keeps system navigation buttons visible. */
open class LocalizedActivity : AppCompatActivity() {

    override fun attachBaseContext(newBase: Context) {
        val lang = LocalPreferences(newBase).preferredLanguage
        super.attachBaseContext(LocaleHelper.wrap(newBase, lang))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureSystemNavigationVisible()
    }

    /**
     * Force an opaque dark navigation bar with light icons so Back / Home / Recents
     * stay readable on every screen (including light event/detail pages).
     */
    protected fun ensureSystemNavigationVisible() {
        WindowCompat.setDecorFitsSystemWindows(window, true)
        window.navigationBarColor = ContextCompat.getColor(this, R.color.system_nav_bar)
        window.statusBarColor = ContextCompat.getColor(this, R.color.brand_primary_dark)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.isAppearanceLightNavigationBars = false
        controller.isAppearanceLightStatusBars = false
        controller.show(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        @Suppress("DEPRECATION")
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        @Suppress("DEPRECATION")
        window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
    }

    protected fun restartAppForLocale() {
        val intent = Intent(this, LaunchActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
