package com.sorcerer.sorcery.iconpack

import android.app.Application
import android.app.UiModeManager
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate

class SorceryApplication : Application() {
    private val display by lazy { getSharedPreferences("display", MODE_PRIVATE) }

    val appearance: Int
        get() = display.getInt("mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT < 31) {
            // AppCompat needs the saved mode before the first Activity attaches.
            AppCompatDelegate.setDefaultNightMode(appearance)
        } else if (display.contains("mode") && !display.getBoolean("platformNightModeSet", false)) {
            // Migrate existing installs once. The system draws future splash screens before onCreate.
            changeAppearance(appearance)
        }
    }

    fun changeAppearance(mode: Int) {
        val settings = display.edit().putInt("mode", mode)
        if (Build.VERSION.SDK_INT >= 31) {
            // Let AppCompat inherit the per-app configuration instead of recreating activities twice.
            getSystemService(UiModeManager::class.java).setApplicationNightMode(platformNightMode(mode))
            settings.putBoolean("platformNightModeSet", true)
        } else {
            AppCompatDelegate.setDefaultNightMode(mode)
        }
        settings.apply()
    }
}

internal fun platformNightMode(mode: Int) = when (mode) {
    AppCompatDelegate.MODE_NIGHT_YES -> UiModeManager.MODE_NIGHT_YES
    AppCompatDelegate.MODE_NIGHT_NO -> UiModeManager.MODE_NIGHT_NO
    else -> UiModeManager.MODE_NIGHT_AUTO
}
