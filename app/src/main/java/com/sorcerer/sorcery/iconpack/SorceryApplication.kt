package com.sorcerer.sorcery.iconpack

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate

class SorceryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // AppCompat must know the saved mode before the first Activity attaches its context.
        val mode = getSharedPreferences("display", MODE_PRIVATE)
            .getInt("mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        AppCompatDelegate.setDefaultNightMode(mode)
    }
}
