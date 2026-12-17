package com.sorcerer.sorcery.iconpack

import android.app.Dialog
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDialogFragment
import com.sorcerer.sorcery.iconpack.databinding.DialogAboutBinding

class AboutDialog : AppCompatDialogFragment() {
    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        val ui = DialogAboutBinding.inflate(layoutInflater)
        val count = resources.getStringArray(R.array.icon_pack).count { !it.startsWith("**") }
        ui.version.text = resources.getQuantityString(R.plurals.about_version, count, BuildConfig.VERSION_NAME, count)
        val host = requireActivity() as AppCompatActivity
        ui.nextProject.setOnClickListener { host.openLink(PROJECT) }
        ui.author.setOnClickListener { host.openLink("https://github.com/sorcererxw") }
        ui.originalProject.setOnClickListener { host.openLink("https://github.com/sorcererxw/SorceryIconPack") }
        return AlertDialog.Builder(host)
            .setView(ui.root)
            .setPositiveButton(R.string.close, null)
            .create()
    }
}
