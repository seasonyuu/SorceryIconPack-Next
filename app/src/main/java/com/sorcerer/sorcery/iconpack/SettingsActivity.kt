package com.sorcerer.sorcery.iconpack

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.sorcerer.sorcery.iconpack.databinding.ActivitySettingsBinding

class SettingsActivity : AppCompatActivity() {
    private var choice: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val ui = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(ui.root)
        WindowCompat.getInsetsController(window, ui.root).isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(ui.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            ui.statusBar.updateLayoutParams { height = bars.top }
            ui.toolbar.setPadding(bars.left, 0, bars.right, 0)
            ui.body.setPadding(bars.left, 0, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        ui.toolbar.setNavigationOnClickListener { finish() }

        val app = application as SorceryApplication
        val modes = listOf(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES)
        val appearances = arrayOf(getString(R.string.system), getString(R.string.light), getString(R.string.dark))
        ui.appearanceValue.text = appearances[modes.indexOf(app.appearance).coerceAtLeast(0)]
        ui.appearance.setOnClickListener {
            choose(R.string.theme, appearances, modes.indexOf(app.appearance)) { index ->
                ui.appearanceValue.text = appearances[index]
                app.changeAppearance(modes[index])
            }
        }

        val tags = listOf("", "en", "zh")
        val languages = arrayOf(getString(R.string.system), "English", "中文")
        fun languageIndex() = tags.indexOf(AppCompatDelegate.getApplicationLocales()[0]?.language.orEmpty())
        ui.languageValue.text = languages[languageIndex().coerceAtLeast(0)]
        ui.language.setOnClickListener {
            choose(R.string.language, languages, languageIndex()) { index ->
                ui.languageValue.text = languages[index]
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tags[index]))
            }
        }

        ui.categories.setOnClickListener {
            startActivity(Intent(this, HomeTabsActivity::class.java).apply {
                putStringArrayListExtra("tabKeys", this@SettingsActivity.intent.getStringArrayListExtra("tabKeys"))
            })
        }

        val prefs = getSharedPreferences("display", MODE_PRIVATE)
        ui.labels.isChecked = prefs.getBoolean("labels", true)
        ui.labels.setOnCheckedChangeListener { _, checked ->
            prefs.edit { putBoolean("labels", checked) }
        }
    }

    private fun choose(title: Int, options: Array<String>, selected: Int, apply: (Int) -> Unit) {
        choice = AlertDialog.Builder(this).setTitle(title)
            .setSingleChoiceItems(options, selected) { dialog, index ->
                dialog.dismiss()
                if (index != selected) apply(index)
            }.show()
    }

    override fun onDestroy() {
        choice?.dismiss()
        super.onDestroy()
    }
}
