package com.sorcerer.sorcery.iconpack

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.RecyclerView
import com.sorcerer.sorcery.iconpack.databinding.ActivityRequestBinding
import com.sorcerer.sorcery.iconpack.databinding.RequestItemBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IconRequestActivity : AppCompatActivity() {
    private lateinit var ui: ActivityRequestBinding
    private val selected = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ui = ActivityRequestBinding.inflate(layoutInflater)
        setContentView(ui.root)
        WindowCompat.getInsetsController(window, ui.root).isAppearanceLightStatusBars = false
        if (savedInstanceState == null && intent.action == Intent.ACTION_VIEW) showTreeIntro(ui.root)
        ViewCompat.setOnApplyWindowInsetsListener(ui.root) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            ui.statusBar.updateLayoutParams { height = bars.top }
            ui.toolbar.setPadding(bars.left, 0, bars.right, 0)
            ui.body.setPadding(bars.left, 0, bars.right, bars.bottom)
            WindowInsetsCompat.CONSUMED
        }
        ui.toolbar.overflowIcon = AppCompatResources.getDrawable(this, R.drawable.ic_more)
        ui.toolbar.setNavigationOnClickListener { finish() }
        ViewCompat.setTooltipText(ui.toolbar, getString(R.string.request_hint))
        val menuItem = ui.toolbar.menu.findItem(R.id.unmatchedOnly)
        menuItem.isChecked = savedInstanceState?.getBoolean("unmatchedOnly", true) ?: true
        ui.toolbar.setOnMenuItemClickListener {
            menuItem.isChecked = !menuItem.isChecked
            (ui.apps.adapter as? Apps)?.filter(menuItem.isChecked)
            true
        }
        selected.addAll(savedInstanceState?.getStringArrayList("selected").orEmpty())
        val model = ViewModelProvider(this)[IconModel::class.java]
        lifecycleScope.launch {
            model.catalog.filterNotNull().first()
                .onSuccess { catalog ->
                    ui.apps.adapter = Apps(catalog).apply { filter(menuItem.isChecked) }
                    ui.preview.setOnClickListener { preview(catalog.requestable) }
                    ViewCompat.setTooltipText(ui.preview, getString(R.string.preview))
                }
                .onFailure { ui.hint.setText(R.string.failed) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean("unmatchedOnly", ui.toolbar.menu.findItem(R.id.unmatchedOnly).isChecked)
        outState.putStringArrayList("selected", ArrayList(selected))
    }

    private fun updatePreview() {
        if (selected.isEmpty()) ui.preview.hide() else ui.preview.show()
        // Leave room to scroll the final checkbox above the floating button.
        val space = if (selected.isEmpty()) 0 else (88 * resources.displayMetrics.density).toInt()
        ui.apps.setPadding(0, 0, 0, space)
    }

    private class Row(val ui: RequestItemBinding) : RecyclerView.ViewHolder(ui.root) {
        var loadIcon: Job? = null
    }

    private inner class Apps(val catalog: IconRepository) : RecyclerView.Adapter<Row>() {
        private var entries = emptyList<LaunchEntry>()

        fun filter(unmatchedOnly: Boolean) {
            entries = if (unmatchedOnly) catalog.missingArtwork else catalog.installed
            // Never include a hidden launcher alias in the preview.
            val eligible = if (unmatchedOnly) catalog.missingArtwork else catalog.requestable
            selected.retainAll(eligible.mapTo(hashSetOf()) { it.component })
            updatePreview()
            ui.hint.isVisible = entries.isEmpty()
            ui.hint.setText(R.string.covered)
            notifyDataSetChanged()
        }

        override fun getItemCount() = entries.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
            Row(RequestItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

        override fun onViewRecycled(holder: Row) {
            holder.loadIcon?.cancel()
        }

        override fun onBindViewHolder(holder: Row, position: Int) = with(holder.ui) {
            val app = entries[position]
            val supported = app.component in catalog.byComponent
            label.text = app.name
            detail.text = when {
                supported -> getString(R.string.supported_app)
                catalog.hasArtwork(app) -> getString(R.string.unmapped_entry)
                else -> app.pkg
            }
            check.contentDescription = "${app.name}, ${detail.text}"
            check.isEnabled = !supported
            check.isChecked = app.component in selected
            check.setOnClickListener {
                if (check.isChecked) selected.add(app.component) else selected.remove(app.component)
                updatePreview()
            }
            root.isEnabled = !supported
            root.setOnClickListener { check.performClick() }
            holder.loadIcon?.cancel()
            icon.setImageDrawable(null)
            holder.loadIcon = lifecycleScope.launch {
                val drawable = withContext(Dispatchers.IO) {
                    try {
                        val component = ComponentName.unflattenFromString(app.component)
                        component?.let { packageManager.getActivityIcon(it) } ?: packageManager.defaultActivityIcon
                    } catch (_: PackageManager.NameNotFoundException) {
                        packageManager.defaultActivityIcon
                    }
                }
                icon.setImageDrawable(drawable)
            }
        }
    }

    private fun preview(entries: List<LaunchEntry>) {
        val chosen = entries.filter { it.component in selected }
        lifecycleScope.launch {
            val text = withContext(Dispatchers.IO) {
                chosen.joinToString("\n\n") { app ->
                    val version = runCatching { packageManager.getPackageInfo(app.pkg, 0).versionName }.getOrNull()
                    app.requestText(version)
                }
            }
            showPreview(text)
        }
    }

    private fun showPreview(text: String) {
        val dialog = AlertDialog.Builder(this).setTitle(R.string.request)
            .setMessage(getString(R.string.request_review) + "\n\n" + text)
            .setNeutralButton(R.string.copy, null)
            .setNegativeButton(R.string.close, null)
            .setPositiveButton(R.string.open_issue) { _, _ ->
                openLink("$PROJECT/issues/new?template=icon-request.md")
            }.show()
        dialog.getButton(AlertDialog.BUTTON_NEUTRAL).setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.request), text))
            Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }
}
