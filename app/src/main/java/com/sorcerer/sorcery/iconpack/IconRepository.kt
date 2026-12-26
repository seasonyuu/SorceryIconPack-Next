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

sealed interface GridItem
data class SectionHeading(val title: String) : GridItem

data class Icon(
    val id: String, val name: String, val resource: Int,
    val components: List<String>, val aliases: List<String>, val category: String
) : GridItem {
    val categories = buildSet {
        if (category.isEmpty() || category in IconRepository.topicLabels) {
            val prefix = id.substringBefore('_', "")
            if (prefix in IconRepository.prefixLabels) add(prefix)
        }
        if (category.isNotEmpty()) add(category)
    }
    private val searchable = (listOf(id, name) + categories + aliases + components).joinToString("\n")
    fun matches(query: String) = searchable.contains(query.trim(), ignoreCase = true)
}

data class LaunchEntry(val name: String, val component: String) {
    fun requestText(version: String?): String = listOf(name, pkg, component, version ?: "-")
        .joinToString("\n") { "    " + it.replace(Regex("[\\r\\n]+"), " ") }

    val pkg get() = component.substringBefore('/')
}

class IconRepository(
    val icons: List<Icon>, val recent: Set<String>, launchEntries: List<LaunchEntry>,
    sectionOrder: Array<String>
) {
    val installed = launchEntries.distinctBy { it.component }

    // Use the same generated section markers and order as launcher pickers.
    private val sections: List<GridItem> by lazy {
        val byId = icons.associateBy { it.id }
        sectionOrder.map { entry ->
            if (entry.startsWith("**")) SectionHeading(entry.removeSurrounding("**"))
            else byId.getValue(entry)
        }
    }

    fun searchAll(query: String): List<Icon> {
        if (query.isBlank()) return emptyList()
        val text = query.trim()
        val installedMatches = installed.asSequence()
            .filter { it.name.contains(text, ignoreCase = true) }
            .mapNotNull { byComponent[it.component] }
        return (icons.asSequence().filter { it.matches(text) } + installedMatches).distinctBy { it.id }.toList()
    }

    val byComponent = icons.flatMap { icon -> icon.components.map { it to icon } }.toMap()
    // A present key with a null value means the package has multiple distinct icons.
    private val iconIdByPackage by lazy {
        buildMap<String, String?> {
            for ((component, icon) in byComponent) {
                val pkg = component.substringBefore('/')
                if (pkg !in this) put(pkg, icon.id)
                else if (get(pkg) != icon.id) put(pkg, null)
            }
        }
    }
    // Build on IconModel's IO dispatcher before the pager binds its first page.
    val installedEntriesByIcon: Map<String, List<LaunchEntry>> = buildMap<String, MutableList<LaunchEntry>> {
        for (entry in installed) {
            val id = byComponent[entry.component]?.id ?: iconIdByPackage[entry.pkg] ?: continue
            getOrPut(id) { mutableListOf() }.add(entry)
        }
        val order = compareBy<LaunchEntry>({ it.component !in byComponent }, { it.name.lowercase() }, { it.component })
        for (entries in values) if (entries.size > 1) entries.sortWith(order)
    }
    private val installedIcons = icons.filter { it.id in installedEntriesByIcon }
    private val recentIcons = icons.filter { it.id in recent }
    val tabKeys = run {
        val categories = icons.flatMapTo(sortedSetOf()) { it.categories }
        val first = if (recentIcons.isEmpty()) listOf("all", "installed", "new")
            else listOf("new", "installed", "all")
        first + categoryLabels.keys.filter { it in categories } + (categories - categoryLabels.keys - first)
    }

    // An app can already have artwork even when its launcher activity has changed.
    // Keep exact component matching for launcher support and mapping corrections.
    fun hasArtwork(app: LaunchEntry) = app.pkg in iconIdByPackage
    val requestable by lazy { installed.filter { it.component !in byComponent } }
    val missingArtwork by lazy { installed.filterNot(::hasArtwork) }

    fun gridItems(tab: String): List<GridItem> = when (tab) {
        "all" -> sections
        "installed" -> installedIcons
        "new" -> recentIcons
        "vivo", "coloros" -> icons.filter { tab in it.categories }.sortedBy {
            // Launcher day suffixes are unpadded, so lexical order puts 10 before 2.
            val prefix = "${tab}_calendar_"
            if (it.id.startsWith(prefix)) prefix + it.id.removePrefix(prefix).padStart(2, '0')
            else it.id
        }
        else -> icons.filter { tab in it.categories }
    }

    companion object {
        // Preserve the original IconFlag order for categories present in this pack.
        internal val prefixLabels = linkedMapOf(
            "ali" to R.string.tab_ali,
            "baidu" to R.string.tab_baidu,
            "netease" to R.string.tab_netease,
            "google" to R.string.tab_google,
            "microsoft" to R.string.tab_microsoft,
            "samsung" to R.string.tab_samsung,
            "sony" to R.string.tab_sony,
            "tencent" to R.string.tab_tencent,
            "xiaomi" to R.string.tab_xiaomi,
            "flyme" to R.string.tab_flyme,
            "oneplus" to R.string.tab_oneplus,
            "huawei" to R.string.tab_huawei,
            "vivo" to R.string.tab_vivo,
            "coloros" to R.string.tab_oppo,
            "game" to R.string.tab_game
        )

        internal val topicLabels = linkedMapOf(
            "ai" to R.string.tab_ai,
            "cars" to R.string.tab_cars
        )
        val categoryLabels = prefixLabels + topicLabels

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
                Icon(id, row.getString("name"), res, strings("components"), strings("aliases"),
                    row.optString("category", ""))
            }
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val pm = context.packageManager
            val installed = pm.queryIntentActivities(intent, 0).map {
                val a = it.activityInfo
                LaunchEntry(it.loadLabel(pm).toString(), "${a.packageName}/${a.name}")
            }.sortedBy { it.name.lowercase() }
            return IconRepository(icons, context.resources.getStringArray(R.array.icon_pack_new).toSet(),
                installed, context.resources.getStringArray(R.array.icon_pack))
        }
    }
}

class IconModel(app: Application) : AndroidViewModel(app) {
    private val result = MutableStateFlow<Result<IconRepository>?>(null)
    val catalog = result.asStateFlow()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            result.value = runCatching { IconRepository.load(app) }
        }
    }
}
