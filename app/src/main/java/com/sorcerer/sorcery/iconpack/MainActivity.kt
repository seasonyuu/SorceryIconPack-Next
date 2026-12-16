package com.sorcerer.sorcery.iconpack

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.appcompat.widget.PopupMenu
import androidx.core.os.LocaleListCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.sorcerer.sorcery.iconpack.databinding.ActivityMainBinding
import com.sorcerer.sorcery.iconpack.databinding.IconCellBinding
import kotlinx.coroutines.launch

const val PROJECT = "https://github.com/seasonyuu/SorceryIconPack-Next"

fun AppCompatActivity.openLink(url: String) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: android.content.ActivityNotFoundException) {
        Toast.makeText(this, R.string.no_browser, Toast.LENGTH_LONG).show()
    }
}

class MainActivity : AppCompatActivity() {
    private lateinit var ui: ActivityMainBinding
    private val model by lazy { ViewModelProvider(this)[IconModel::class.java] }
    private val prefs by lazy { getSharedPreferences("display", MODE_PRIVATE) }
    private val picker by lazy {
        intent.hasCategory("com.novalauncher.category.CUSTOM_ICON_PICKER") ||
            intent.action in setOf("org.adw.launcher.icons.ACTION_PICK_ICON",
                "com.phonemetra.turbo.launcher.icons.ACTION_PICK_ICON")
    }
    private val adapter = Icons()
    private fun dp(value: Int) = (resources.displayMetrics.density * value).toInt()

    override fun onCreate(state: Bundle?) {
        AppCompatDelegate.setDefaultNightMode(prefs.getInt("mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM))
        super.onCreate(state)
        ui = ActivityMainBinding.inflate(layoutInflater)
        setContentView(ui.root)
        ViewCompat.setOnApplyWindowInsetsListener(ui.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, 0, bars.right, bars.bottom)
            ui.header.setPadding(0, bars.top, 0, 0)
            insets
        }
        if (picker) ui.title.setText(R.string.picker)
        ui.applyPack.isVisible = !picker
        ui.applyPack.setOnClickListener { chooseLauncher() }
        ui.more.setOnClickListener { menu() }
        ui.grid.layoutManager = GridLayoutManager(this, (resources.configuration.screenWidthDp / 85).coerceAtLeast(3))
        ui.grid.adapter = adapter
        ui.search.doAfterTextChanged { refresh() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.catalog.collect { result ->
                    result?.onSuccess { catalog ->
                        if (ui.tabs.childCount == 0) tabs(catalog)
                        refresh()
                    }?.onFailure { ui.status.setText(R.string.failed) }
                }
            }
        }
    }

    private fun tabs(catalog: IconRepository) {
        val labels = linkedMapOf("all" to getString(R.string.all), "installed" to getString(R.string.installed),
            "new" to getString(R.string.recent))
        catalog.categories.forEach { labels[it] = it.replaceFirstChar(Char::uppercase) }
        labels.forEach { (key, label) ->
            val tab = TextView(this).apply {
                text = label
                tag = key
                gravity = Gravity.CENTER
                isFocusable = true
                setPadding(dp(17), 0, dp(17), 0)
                setBackgroundResource(R.drawable.chip)
                setOnClickListener { model.tab = key; refresh() }
            }
            ui.tabs.addView(tab, ViewGroup.LayoutParams.WRAP_CONTENT, dp(44))
        }
    }

    private fun refresh() {
        val catalog = model.catalog.value?.getOrNull() ?: return
        for (i in 0 until ui.tabs.childCount) {
            val tab = ui.tabs.getChildAt(i)
            tab.isSelected = tab.tag == model.tab
        }
        val list = catalog.search(ui.search.text.toString(), model.tab)
        ui.count.text = getString(R.string.count, list.size)
        ui.status.isVisible = list.isEmpty()
        ui.status.setText(R.string.no_match)
        if (list != adapter.items) {
            adapter.items = list
            adapter.notifyDataSetChanged()
            ui.grid.scrollToPosition(0)
        }
    }

    private fun select(icon: Icon) {
        if (picker) {
            val bitmap = BitmapFactory.decodeResource(resources, icon.resource)
            setResult(RESULT_OK, Intent().setData(Uri.parse("android.resource://$packageName/${icon.resource}"))
                .putExtra("icon", bitmap)
                .putExtra(Intent.EXTRA_SHORTCUT_ICON_RESOURCE, icon.resource))
            finish()
        } else {
            val packages = icon.components.map { it.substringBefore('/') }.distinct()
            val image = ImageView(this).apply {
                setImageResource(icon.resource)
                adjustViewBounds = true
                maxHeight = dp(160)
                setPadding(0, dp(16), 0, dp(16))
            }
            AlertDialog.Builder(this).setTitle(icon.name)
                .setMessage(icon.id + "\n" + packages.joinToString("\n").ifEmpty { getString(R.string.alternate) })
                .setView(image).setPositiveButton(R.string.close, null).show()
        }
    }

    private fun menu() {
        val popup = PopupMenu(this, ui.more)
        fun item(title: Int, action: () -> Unit) = popup.menu.add(title).setOnMenuItemClickListener { action(); true }
        if (!picker) item(R.string.request) { startActivity(Intent(this, IconRequestActivity::class.java)) }
        item(R.string.theme) {
            val modes = intArrayOf(-1, 1, 2)
            AlertDialog.Builder(this).setTitle(R.string.theme)
                .setSingleChoiceItems(arrayOf(getString(R.string.system), getString(R.string.light), getString(R.string.dark)),
                    modes.indexOf(prefs.getInt("mode", -1))) { dialog, i ->
                    dialog.dismiss()
                    prefs.edit().putInt("mode", modes[i]).apply()
                    AppCompatDelegate.setDefaultNightMode(modes[i])
                }.show()
        }
        item(R.string.language) {
            AlertDialog.Builder(this).setTitle(R.string.language)
                .setItems(arrayOf(getString(R.string.system), "English", "中文")) { _, i ->
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(listOf("", "en", "zh")[i]))
                }.show()
        }
        item(R.string.labels) {
            prefs.edit().putBoolean("labels", !prefs.getBoolean("labels", true)).apply()
            adapter.notifyDataSetChanged()
        }.apply { isCheckable = true; isChecked = prefs.getBoolean("labels", true) }
        item(R.string.feedback) { openLink("$PROJECT/issues/new/choose") }
        item(R.string.about) {
            AlertDialog.Builder(this).setTitle(getString(R.string.app_name) + " " + BuildConfig.VERSION_NAME)
                .setMessage(getString(R.string.help) + "\n\nSorcererXW · SeasonYuu · GPL v2")
                .setPositiveButton(R.string.source) { _, _ -> openLink(PROJECT) }
                .setNegativeButton(R.string.close, null).show()
        }
        popup.show()
    }

    private class Holder(val cell: IconCellBinding) : RecyclerView.ViewHolder(cell.root)
    private inner class Icons : RecyclerView.Adapter<Holder>() {
        var items = emptyList<Icon>()
        override fun getItemCount() = items.size
        override fun onCreateViewHolder(parent: ViewGroup, type: Int) =
            Holder(IconCellBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val icon = items[position]
            with(holder.cell) {
                image.setImageResource(icon.resource)
                label.isVisible = prefs.getBoolean("labels", true)
                label.text = icon.name
                root.contentDescription = icon.name
                root.setOnClickListener { select(icon) }
            }
        }
    }
}
