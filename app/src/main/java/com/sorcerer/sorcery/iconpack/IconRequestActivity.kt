package com.sorcerer.sorcery.iconpack

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.sorcerer.sorcery.iconpack.databinding.ActivityRequestBinding
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IconRequestActivity : AppCompatActivity() {
    private lateinit var ui: ActivityRequestBinding
    private val selected = mutableSetOf<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ui = ActivityRequestBinding.inflate(layoutInflater)
        setContentView(ui.root)
        val padding = ui.root.paddingTop
        ViewCompat.setOnApplyWindowInsetsListener(ui.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            view.setPadding(padding + bars.left, padding + bars.top, padding + bars.right, padding + bars.bottom)
            insets
        }
        selected.addAll(savedInstanceState?.getStringArrayList("selected").orEmpty())
        val model = ViewModelProvider(this)[IconModel::class.java]
        lifecycleScope.launch {
            model.catalog.filterNotNull().first()
                .onSuccess { catalog -> show(catalog.installed.filter { it.component !in catalog.byComponent }) }
                .onFailure { ui.hint.setText(R.string.failed) }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList("selected", ArrayList(selected))
    }

    private fun show(entries: List<LaunchEntry>) {
        ui.hint.setText(if (entries.isEmpty()) R.string.covered else R.string.request_hint)
        ui.apps.adapter = ArrayAdapter(this, android.R.layout.simple_list_item_multiple_choice,
            entries.map { "${it.name}  ·  ${it.pkg}" })
        selected.retainAll(entries.map { it.component }.toSet())
        entries.forEachIndexed { i, app -> ui.apps.setItemChecked(i, app.component in selected) }
        ui.preview.isEnabled = selected.isNotEmpty()
        ui.apps.setOnItemClickListener { _, _, i, _ ->
            if (ui.apps.isItemChecked(i)) selected.add(entries[i].component) else selected.remove(entries[i].component)
            ui.preview.isEnabled = selected.isNotEmpty()
        }
        ui.preview.setOnClickListener {
            val text = entries.filter { it.component in selected }.joinToString("\n\n") { app ->
                val version = runCatching { packageManager.getPackageInfo(app.pkg, 0).versionName }.getOrNull()
                app.requestText(version)
            }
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
}
