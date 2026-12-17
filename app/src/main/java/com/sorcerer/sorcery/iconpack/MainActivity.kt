package com.sorcerer.sorcery.iconpack

import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Rect
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.activity.addCallback
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.os.LocaleListCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.drawerlayout.widget.DrawerLayout
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.google.android.material.tabs.TabLayoutMediator
import com.sorcerer.sorcery.iconpack.databinding.ActivityHomeBinding
import com.sorcerer.sorcery.iconpack.databinding.ActivityMainBinding
import com.sorcerer.sorcery.iconpack.databinding.DialogSettingsBinding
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
    private fun icons() = Icons({ prefs.getBoolean("labels", true) }, ::select)
    private val results = icons()
    private var pages: CatalogPages? = null
    private var gridPadding = Rect()
    private lateinit var search: SearchPanel
    private fun dp(value: Int) = (resources.displayMetrics.density * value).toInt()

    override fun onCreate(state: Bundle?) {
        installSplashScreen()
        super.onCreate(state)
        enableEdgeToEdge()
        val home = ActivityHomeBinding.inflate(layoutInflater)
        ui = home.content
        setContentView(home.root)
        val onSearchProgress = setupEdgeToEdge(home)
        setupNavigation(home)
        val columns = (resources.configuration.screenWidthDp / 85).coerceAtLeast(3)
        ui.search.results.layoutManager = GridLayoutManager(this, columns)
        ui.search.results.adapter = results
        val back = onBackPressedDispatcher.addCallback(this, enabled = false) { search.show(false) }
        search = SearchPanel(ui, WindowCompat.getInsetsController(window, home.root),
            onModeChanged = { open ->
                back.isEnabled = open
                if (open) pages?.stopScrolling()
                if (!picker) home.root.setDrawerLockMode(
                    if (open) DrawerLayout.LOCK_MODE_LOCKED_CLOSED else DrawerLayout.LOCK_MODE_UNLOCKED
                )
            },
            onProgress = onSearchProgress,
            onQuery = ::refreshSearch
        )
        if (state?.getBoolean("searchActive") == true) search.show(true, animate = false)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                model.catalog.collect { result ->
                    result?.onSuccess { catalog ->
                        if (pages == null) setupTabs(catalog, columns)
                        refreshSearch()
                    }?.onFailure {
                        ui.status.setText(R.string.failed)
                        refreshSearch()
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("searchActive", search.active)
        super.onSaveInstanceState(outState)
    }

    private fun refreshSearch() {
        val query = ui.search.query.text.toString()
        val catalog = model.catalog.value
        val matches = catalog?.getOrNull()?.searchAll(query).orEmpty()
        ui.search.message.isVisible = query.isNotBlank() && matches.isEmpty()
        ui.search.message.setText(when {
            catalog == null -> R.string.loading
            catalog.isFailure -> R.string.failed
            else -> R.string.no_match
        })
        if (matches != results.items) {
            results.items = matches
            results.notifyDataSetChanged()
            ui.search.results.scrollToPosition(0)
            if (matches.isNotEmpty()) {
                ui.search.results.alpha = 0f
                ui.search.results.animate().alpha(1f).setDuration(160).start()
            }
        }
    }

    private fun setupEdgeToEdge(home: ActivityHomeBinding): (Float) -> Unit {
        val controller = WindowCompat.getInsetsController(window, home.root)
        val status = ContextCompat.getColor(this, R.color.status_bar)
        val searchStatus = ContextCompat.getColor(this, R.color.search_status_bar)
        val artwork = home.navigation.getHeaderView(0)
        controller.isAppearanceLightStatusBars = false
        ViewCompat.setOnApplyWindowInsetsListener(home.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val bottom = maxOf(bars.bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom)
            if (ui.statusBar.layoutParams.height != bars.top) ui.statusBar.updateLayoutParams { height = bars.top }
            ui.header.setPadding(bars.left, 0, bars.right, 0)
            ui.search.controls.setPadding(bars.left, 0, bars.right, 0)
            ui.tabStrip.setPadding(bars.left, 0, bars.right, 0)
            // Draw behind the gesture handle, but not behind navigation buttons.
            val buttons = insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom
            // The grid moves with the app bar, so reserve fixed controls outside it.
            val fixedBottom = if (buttons > 0 || bottom > bars.bottom) bottom else 0
            ui.root.setPadding(0, 0, 0, fixedBottom)
            gridPadding = Rect(dp(8) + bars.left, 0, dp(8) + bars.right, bottom - fixedBottom)
            pages?.setPadding(gridPadding)
            ui.search.body.setPadding(bars.left, 0, bars.right, bottom - fixedBottom)
            home.navigation.setPadding(bars.left, 0, bars.right, bars.bottom)
            artwork.minimumHeight = bars.top + dp(80)
            WindowInsetsCompat.CONSUMED
        }
        // The toolbar and pinned tabs share the same status bar. Only search changes it.
        return { progress ->
            ui.statusBar.setBackgroundColor(ColorUtils.blendARGB(status, searchStatus, progress))
        }
    }

    private fun setupTabs(catalog: IconRepository, columns: Int) {
        val labels = linkedMapOf("all" to getString(R.string.all), "installed" to getString(R.string.installed),
            "new" to getString(R.string.recent))
        catalog.categories.forEach { key ->
            labels[key] = IconRepository.categoryLabels[key]?.let { getString(it) }
                ?: key.replace('_', ' ').replaceFirstChar(Char::uppercase)
        }
        val keys = labels.keys.toList()
        ui.status.isVisible = false
        pages = CatalogPages(keys, catalog, columns, ::icons).also { it.setPadding(gridPadding) }
        ui.pager.adapter = pages
        TabLayoutMediator(ui.tabStrip, ui.pager) { tab, position ->
            tab.text = labels.getValue(keys[position])
        }.attach()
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

    private fun setupNavigation(home: ActivityHomeBinding) {
        val drawer = home.root
        val navigation = home.navigation
        ui.more.isVisible = picker
        if (picker) {
            drawer.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            ui.title.setText(R.string.picker)
            ui.openMenu.setImageResource(R.drawable.nav_close)
            ui.openMenu.contentDescription = getString(R.string.close)
            ui.openMenu.setOnClickListener { finish() }
            ui.more.setOnClickListener { settings() }
            return
        }

        drawer.setDrawerTitle(GravityCompat.START, getString(R.string.app_name))
        ui.openMenu.setOnClickListener { drawer.openDrawer(navigation) }
        val back = onBackPressedDispatcher.addCallback(this, enabled = false) {
            drawer.closeDrawer(navigation)
        }
        drawer.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
            override fun onDrawerOpened(drawerView: View) {
                back.isEnabled = true
                WindowCompat.getInsetsController(window, drawer).hide(WindowInsetsCompat.Type.ime())
            }

            override fun onDrawerClosed(drawerView: View) {
                back.isEnabled = false
            }
        })
        navigation.setNavigationItemSelectedListener { item ->
            drawer.closeDrawer(navigation)
            when (item.itemId) {
                R.id.nav_apply -> chooseLauncher()
                R.id.nav_request -> startActivity(Intent(this, IconRequestActivity::class.java))
                R.id.nav_settings -> settings()
                R.id.nav_help -> AlertDialog.Builder(this).setTitle(R.string.help_title)
                    .setMessage(listOf(R.string.help, R.string.help_picker, R.string.help_request)
                        .joinToString("\n\n") { getString(it) })
                    .setPositiveButton(R.string.close, null).show()
                R.id.nav_feedback -> openLink("$PROJECT/issues/new/choose")
                R.id.nav_about -> AlertDialog.Builder(this).setTitle(getString(R.string.app_name))
                    .setMessage("${BuildConfig.VERSION_NAME}\nSorcererXW · SeasonYuu · GPL v2")
                    .setPositiveButton(R.string.source) { _, _ -> openLink(PROJECT) }
                    .setNegativeButton(R.string.close, null).show()
            }
            true
        }
    }

    private fun settings() {
        val options = DialogSettingsBinding.inflate(layoutInflater)
        options.labels.isChecked = prefs.getBoolean("labels", true)
        options.labels.setOnCheckedChangeListener { _, checked ->
            prefs.edit().putBoolean("labels", checked).apply()
            pages?.refreshLabels()
            results.notifyItemRangeChanged(0, results.itemCount)
        }
        val settings = AlertDialog.Builder(this).setTitle(R.string.settings).setView(options.root)
            .setPositiveButton(R.string.close, null).show()
        options.appearance.setOnClickListener { appearance(settings) }
        options.language.setOnClickListener { language(settings) }
    }

    private fun appearance(settings: AlertDialog) {
        val modes = intArrayOf(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES)
        AlertDialog.Builder(this).setTitle(R.string.theme)
            .setSingleChoiceItems(arrayOf(getString(R.string.system), getString(R.string.light), getString(R.string.dark)),
                modes.indexOf(AppCompatDelegate.getDefaultNightMode())) { dialog, i ->
                dialog.dismiss()
                settings.dismiss()
                prefs.edit().putInt("mode", modes[i]).apply()
                AppCompatDelegate.setDefaultNightMode(modes[i])
            }.show()
    }

    private fun language(settings: AlertDialog) {
        AlertDialog.Builder(this).setTitle(R.string.language)
            .setItems(arrayOf(getString(R.string.system), "English", "中文")) { dialog, i ->
                dialog.dismiss()
                settings.dismiss()
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(listOf("", "en", "zh")[i]))
            }.show()
    }
}
