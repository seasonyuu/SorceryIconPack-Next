package com.sorcerer.sorcery.iconpack

import android.content.Intent
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

// Keep vendor-specific actions scoped to the launcher chosen by the user.
fun AppCompatActivity.chooseLauncher() {
    val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val homes = packageManager.queryIntentActivities(home, 0).associate {
        it.activityInfo.packageName to it.loadLabel(packageManager).toString()
    }.toMutableMap()
    for (row in resources.getStringArray(R.array.launchers)) {
        val (label, pkg) = row.split('|')
        if (packageManager.getLaunchIntentForPackage(pkg) != null) homes[pkg] = label
    }
    val items = homes.entries.toList()
    val dialog = AlertDialog.Builder(this).setTitle(R.string.apply_pack)
        .setNegativeButton(R.string.close, null)
    if (items.isEmpty()) dialog.setMessage(R.string.help)
    else dialog.setItems(items.map { it.value }.toTypedArray()) { _, i ->
        val pkg = items[i].key
        runCatching {
            val intent = when (pkg) {
                "com.teslacoilsw.launcher" -> Intent("com.teslacoilsw.launcher.APPLY_ICON_THEME")
                    .putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_TYPE", "GO")
                    .putExtra("com.teslacoilsw.launcher.extra.ICON_THEME_PACKAGE", packageName)
                "org.adw.launcher", "org.adwfreak.launcher" -> Intent("$pkg.SET_THEME")
                    .putExtra("$pkg.theme.NAME", packageName)
                "com.anddoes.launcher" -> Intent("$pkg.SET_THEME").putExtra("$pkg.THEME_PACKAGE_NAME", packageName)
                "com.actionlauncher.playstore" -> packageManager.getLaunchIntentForPackage(pkg)
                    ?.putExtra("apply_icon_pack", packageName)
                "com.dlto.atom.launcher" -> Intent("$pkg.intent.action.ACTION_VIEW_THEME_SETTINGS").putExtra("packageName", packageName)
                "com.tul.aviate" -> Intent("$pkg.SET_THEME").putExtra("THEME_PACKAGE", packageName)
                "com.powerpoint45.launcher" -> Intent("com.powerpoint45.action.APPLY_THEME").putExtra("icontheme", packageName)
                "com.kk.launcher" -> Intent("$pkg.APPLY_ICON_THEME").putExtra("$pkg.theme.EXTRA_PKG", packageName)
                    .putExtra("$pkg.theme.EXTRA_NAME", getString(R.string.app_name))
                "ginlemon.flowerfree", "ginlemon.flowerpro" -> Intent("ginlemon.smartlauncher.setGSLTHEME")
                    .putExtra("package", packageName)
                "com.mobint.hololauncher" -> Intent(Intent.ACTION_MAIN).setClassName(pkg, "$pkg.Settings")
                "com.gau.go.launcherex", "com.gtp.nextlauncher", "home.solo.launcher.free" -> {
                    val broadcast = if (pkg.startsWith("home.solo")) Intent("$pkg.APPLY_THEME")
                        .putExtra("EXTRA_PACKAGENAME", packageName).putExtra("EXTRA_THEMENAME", getString(R.string.app_name))
                    else Intent("com.gau.go.launcherex.MyThemes.mythemeaction").putExtra("type", 1).putExtra("pkgname", packageName)
                    sendBroadcast(broadcast.setPackage(pkg))
                    packageManager.getLaunchIntentForPackage(pkg)
                }
                else -> Intent("android.intent.action.APPLICATION_PREFERENCES")
            }
            startActivity(requireNotNull(intent).setPackage(pkg))
        }.onFailure { Toast.makeText(this, R.string.help, Toast.LENGTH_LONG).show() }
    }
    dialog.show()
}
