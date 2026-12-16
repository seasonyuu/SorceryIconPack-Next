package com.sorcerer.sorcery.iconpack

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONArray

data class Icon(
    val id: String, val name: String, val resource: Int,
    val components: List<String>, val aliases: List<String>, val category: String
) {
    private val searchable = (listOf(id, name, category) + aliases + components).joinToString("\n")
    fun matches(query: String) = searchable.contains(query.trim(), ignoreCase = true)
}

data class LaunchEntry(val name: String, val component: String) {
    fun requestText(version: String?): String = listOf(name, pkg, component, version ?: "-")
        .joinToString("\n") { "    " + it.replace(Regex("[\\r\\n]+"), " ") }

    val pkg get() = component.substringBefore('/')
}

class IconRepository(val icons: List<Icon>, val recent: Set<String>, val installed: List<LaunchEntry>) {
    val byComponent = icons.flatMap { icon -> icon.components.map { it to icon } }.toMap()
    private val installedIds = installed.mapNotNull { byComponent[it.component]?.id }.toSet()
    val categories = icons.map { it.category }.filter(String::isNotEmpty).distinct().sorted()

    fun search(query: String, tab: String) = icons.filter {
        it.matches(query) && when (tab) {
            "all" -> true
            "installed" -> it.id in installedIds
            "new" -> it.id in recent
            else -> it.category == tab
        }
    }

    companion object {
        private val groups = setOf("ali", "baidu", "netease", "google", "microsoft", "samsung",
            "sony", "tencent", "xiaomi", "flyme", "oneplus", "huawei", "game")

        fun load(context: Context): IconRepository {
            val rows = JSONArray(context.assets.open("icons.json").bufferedReader().use { it.readText() })
            val icons = List(rows.length()) { n ->
                val row = rows.getJSONObject(n)
                val id = row.getString("id")
                fun strings(key: String): List<String> {
                    val list = row.optJSONArray(key) ?: return emptyList()
                    return List(list.length()) { list.getString(it) }
                }
                val res = context.resources.getIdentifier(id, "drawable", context.packageName)
                check(res != 0) { "Missing drawable $id" }
                val group = groups.firstOrNull { id.startsWith(it + "_") }.orEmpty()
                Icon(id, row.getString("name"), res, strings("components"), strings("aliases"),
                    row.optString("category", group))
            }
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val pm = context.packageManager
            val installed = pm.queryIntentActivities(intent, 0).map {
                val a = it.activityInfo
                LaunchEntry(it.loadLabel(pm).toString(), "${a.packageName}/${a.name}")
            }.distinctBy { it.component }.sortedBy { it.name.lowercase() }
            return IconRepository(icons, context.resources.getStringArray(R.array.icon_pack_new).toSet(), installed)
        }
    }
}

class IconModel(app: Application) : AndroidViewModel(app) {
    private val result = MutableStateFlow<Result<IconRepository>?>(null)
    val catalog = result.asStateFlow()
    var tab = "all"

    init {
        viewModelScope.launch(Dispatchers.IO) {
            result.value = runCatching { IconRepository.load(app) }
        }
    }
}
