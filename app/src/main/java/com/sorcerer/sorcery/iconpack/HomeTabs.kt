package com.sorcerer.sorcery.iconpack

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import org.json.JSONArray

internal fun Context.tabTitle(key: String): String = when (key) {
    "new" -> getString(R.string.recent)
    "installed" -> getString(R.string.installed)
    "all" -> getString(R.string.all)
    else -> IconRepository.categoryLabels[key]?.let { getString(it) }
        ?: key.replace('_', ' ').replaceFirstChar(Char::uppercase)
}

internal data class HomeTabs(val order: List<String>, val hidden: Set<String> = emptySet()) {
    val visible = order.filterNot { it in hidden }

    fun selectedIndex(key: String?) = visible.indexOf(key).coerceAtLeast(0)

    fun toggle(key: String): HomeTabs {
        if (key in hidden) return copy(hidden = hidden - key)
        if (visible.size == 1) return this
        return copy(hidden = hidden + key)
    }

    fun move(from: Int, to: Int) = copy(order = order.toMutableList().apply { add(to, removeAt(from)) })

    fun save(prefs: SharedPreferences) = prefs.edit {
        putString(ORDER, JSONArray(order).toString())
        putStringSet(HIDDEN, hidden)
    }

    companion object {
        private const val ORDER = "tabOrder"
        private const val HIDDEN = "hiddenTabs"

        fun reset(prefs: SharedPreferences) = prefs.edit { remove(ORDER); remove(HIDDEN) }

        fun read(prefs: SharedPreferences, defaults: List<String>): HomeTabs {
            val raw = prefs.getString(ORDER, null) ?: return HomeTabs(defaults)
            val saved = runCatching {
                val array = JSONArray(raw)
                List(array.length()) { array.getString(it) }
            }.getOrElse { return HomeTabs(defaults) }
            return reconcile(defaults, saved, prefs.getStringSet(HIDDEN, null).orEmpty())
        }

        fun reconcile(defaults: List<String>, saved: List<String>, hidden: Set<String>): HomeTabs {
            val order = (saved.intersect(defaults) + defaults).toList()
            val tabs = HomeTabs(order, hidden.intersect(defaults))
            return if (tabs.visible.isEmpty()) HomeTabs(defaults) else tabs
        }
    }
}
