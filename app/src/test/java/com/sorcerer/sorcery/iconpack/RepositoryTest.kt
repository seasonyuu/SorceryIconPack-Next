package com.sorcerer.sorcery.iconpack

import org.junit.Assert.*
import org.junit.Test

class RepositoryTest {
    private val tg = Icon("telegram_x", "Telegram X", 1, listOf("org.thunderdog.challegram/org.example.Main"), listOf("电报"), "chat")
    private val alt = Icon("blue", "Blue", 2, emptyList(), emptyList(), "")
    private val repo = IconRepository(listOf(tg, alt), setOf("blue"), listOf(LaunchEntry("Telegram", tg.components.single())),
        arrayOf("**B**", "blue", "**T**", "telegram_x"))

    @Test fun tabsFollowOriginalOrderWithExtraCategoriesLast() {
        val icons = listOf(tg, alt.copy(category = "game"), alt.copy(id = "other", category = "google"))
        val catalog = IconRepository(icons, setOf("blue"), emptyList(), emptyArray())
        assertEquals(listOf("new", "installed", "all", "google", "game", "chat"), catalog.tabKeys)
        assertEquals(listOf(icons[1]), catalog.gridItems(catalog.tabKeys.first()))
    }

    @Test fun topicsRequireExplicitMembershipAndKeepVendorTabs() {
        val keyboard = alt.copy(id = "ai_type_keyboard")
        val chat = alt.copy(id = "chatgpt", category = "ai")
        val deepSeek = alt.copy(id = "deepseek", category = "ai")
        val driving = alt.copy(id = "huawei_driving_mode", category = "cars")
        val icons = listOf(keyboard, chat, deepSeek, driving)
        val catalog = IconRepository(icons, emptySet(), emptyList(), icons.map { it.id }.toTypedArray())

        assertEquals(listOf("all", "installed", "new", "huawei", "ai", "cars"), catalog.tabKeys)
        assertEquals(listOf(chat, deepSeek), catalog.gridItems("ai"))
        assertEquals(listOf(driving), catalog.gridItems("cars"))
        assertEquals(listOf(driving), catalog.gridItems("huawei"))
        assertEquals(icons, catalog.gridItems("all"))
    }

    @Test fun vivoTabOrdersCalendarDaysAndOnlyInstallsTheBaseIcon() {
        val component = "com.bbk.calendar/com.bbk.calendar.MainActivity"
        val base = alt.copy(id = "vivo_calendar", components = listOf(component))
        val days = (1..31).map { alt.copy(id = "vivo_calendar_$it") }
        val icons = (days + base + alt).sortedBy { it.id }
        val catalog = IconRepository(icons, emptySet(), listOf(LaunchEntry("日历", component)), emptyArray())

        assertTrue("vivo" in catalog.tabKeys)
        assertEquals(listOf(base) + days, catalog.gridItems("vivo"))
        assertEquals(listOf(base), catalog.gridItems("installed"))
        assertEquals(listOf(base), catalog.searchAll("com.bbk.calendar"))
    }

    @Test fun oppoTabIncludesColorOsTopicsAndOrdersCalendarDays() {
        val scanner = alt.copy(id = "coloros_ai_scanner", category = "ai")
        val calendar = alt.copy(id = "coloros_calendar")
        val days = (1..31).map { alt.copy(id = "coloros_calendar_$it") }
        val settings = alt.copy(id = "settings", components = listOf("com.android.settings/com.oppo.settings.SettingsActivity"))
        val icons = (days + calendar + scanner + settings).sortedBy { it.id }
        val catalog = IconRepository(icons, emptySet(), emptyList(), emptyArray())

        assertEquals(listOf("all", "installed", "new", "coloros", "ai"), catalog.tabKeys)
        assertEquals(R.string.tab_oppo, IconRepository.categoryLabels["coloros"])
        assertEquals(listOf(scanner, calendar) + days, catalog.gridItems("coloros"))
        assertEquals(listOf(scanner), catalog.gridItems("ai"))
    }

    @Test fun emptyUpdateOpensAll() {
        val catalog = IconRepository(listOf(alt), emptySet(), emptyList(), arrayOf("blue"))
        assertEquals(listOf("all", "installed", "new"), catalog.tabKeys)
    }

    @Test fun sectionsFollowLauncherOrderOnlyForUnfilteredAllTab() {
        assertEquals(listOf(SectionHeading("B"), alt, SectionHeading("T"), tg), repo.gridItems("all"))
        assertTrue(repo.searchAll("  ").isEmpty())
        assertEquals(listOf(tg), repo.searchAll(" Telegram "))
    }

    @Test fun numericSectionKeepsOriginalStar() {
        val numeric = alt.copy(id = "a115", name = "A115")
        val catalog = IconRepository(listOf(numeric), emptySet(), emptyList(), arrayOf("*****", "a115"))
        assertEquals(listOf(SectionHeading("*"), numeric), catalog.gridItems("all"))
    }

    @Test fun offlineSearch() {
        for (query in listOf("TELEGRAM X", "电报", "telegram_x", "thunderdog", "org.example.Main")) {
            assertEquals(listOf(tg), repo.searchAll(query))
        }
        assertEquals(emptyList<Icon>(), repo.searchAll("missing"))
    }

    @Test fun installedNamesSupplementLocalResultsWithoutDuplicates() {
        val catalog = IconRepository(listOf(tg), emptySet(),
            listOf(LaunchEntry("聊天工具", tg.components.single())), arrayOf("**T**", "telegram_x"))
        assertEquals(listOf(tg), catalog.searchAll("聊天"))
        assertTrue(catalog.gridItems("new").isEmpty())
        assertEquals(listOf(tg), catalog.searchAll("电报"))
    }

    @Test fun requestableExcludesMappedComponentsButKeepsUnmatchedAliases() {
        val alias = LaunchEntry("Alternative", tg.components.single().substringBefore('/') + "/org.example.Alias")
        val catalog = IconRepository(listOf(tg), emptySet(), repo.installed + alias, arrayOf("telegram_x"))
        assertEquals(listOf(alias), catalog.requestable)
        assertEquals(2, catalog.installed.size)
        assertTrue(repo.requestable.isEmpty())
    }

    @Test fun missingArtworkFiltersByExactPackageAcrossTheWholeList() {
        val prefix = tg.components.single().substringBefore('/')
        val unknown = List(80) { LaunchEntry("Telegram", "$prefix.extra$it/org.example.Main") }
        val alias = LaunchEntry("New launcher", "$prefix/org.example.New")
        val entries = unknown.take(60) + alias + unknown.drop(60)
        val catalog = IconRepository(listOf(tg), emptySet(), entries, arrayOf("telegram_x"))

        assertEquals(unknown, catalog.missingArtwork)
        assertTrue(catalog.hasArtwork(alias))
        assertTrue(alias in catalog.requestable)
        assertEquals(listOf(tg), catalog.gridItems("installed"))
        assertTrue(catalog.searchAll(alias.name).isEmpty())
        assertNull(catalog.byComponent[alias.component])
        assertTrue(repo.missingArtwork.isEmpty())
    }

    @Test fun installedFallsBackOnceForMultipleComponentsSharingOneIcon() {
        val pkg = repo.installed.single().pkg
        val icon = tg.copy(components = tg.components + "$pkg/org.example.Old")
        val entries = listOf(LaunchEntry("New", "$pkg/org.example.New"), LaunchEntry("Alias", "$pkg/org.example.Alias"))
        val catalog = IconRepository(listOf(icon), emptySet(), entries, emptyArray())
        assertEquals(listOf(icon), catalog.gridItems("installed"))
        assertEquals(entries.reversed(), catalog.installedEntriesByIcon[tg.id])
        assertEquals(entries, catalog.requestable)
    }

    @Test fun installedGridUsesTheSnapshotBuiltDuringCatalogLoading() {
        val entries = repo.installed.toMutableList()
        val icons = mutableListOf(tg)
        val catalog = IconRepository(icons, emptySet(), entries, emptyArray())
        entries.clear()
        icons.clear()

        assertEquals(repo.installed, catalog.installedEntriesByIcon[tg.id])
        assertEquals(listOf(tg), catalog.gridItems("installed"))
    }

    @Test fun comparisonPrefersExactComponentsThenOrdersByNameAndComponent() {
        val main = repo.installed.single()
        val other = LaunchEntry("Beta", "other/other.Main")
        val first = LaunchEntry("Beta", "other/other.Alias")
        val fallback = LaunchEntry("Alpha", "other/other.New")
        val icon = tg.copy(components = tg.components + other.component + first.component)
        val catalog = IconRepository(listOf(icon), emptySet(),
            listOf(fallback, main, other, first, main, fallback), emptyArray())

        assertEquals(listOf(first, other, main, fallback), catalog.installedEntriesByIcon[tg.id])
        assertEquals(listOf(icon), catalog.gridItems("installed"))
        assertTrue(catalog.searchAll("Alpha").isEmpty())
    }

    @Test fun ambiguousPackageRequiresAnExactComponentEvenWithMultipleAliases() {
        val pkg = repo.installed.single().pkg
        val other = alt.copy(components = listOf("$pkg/org.example.Other", "$pkg/org.example.Old"))
        val alias = LaunchEntry("Alias", "$pkg/org.example.Alias")
        fun catalog(entries: List<LaunchEntry>) =
            IconRepository(listOf(tg, other), emptySet(), entries, emptyArray())

        val unmatched = catalog(listOf(alias))
        assertTrue(unmatched.gridItems("installed").isEmpty())
        assertTrue(unmatched.hasArtwork(alias))
        assertTrue(unmatched.installedEntriesByIcon.isEmpty())
        assertEquals(repo.installed, catalog(repo.installed + alias).installedEntriesByIcon[tg.id])
        assertEquals(listOf(tg), catalog(repo.installed + alias).gridItems("installed"))
    }

    @Test fun tabsAndMatching() {
        assertEquals(listOf(tg), repo.gridItems("installed"))
        assertEquals(listOf(tg), repo.gridItems("chat"))
        assertEquals(listOf(alt), repo.gridItems("new"))
        assertEquals(tg, repo.byComponent[tg.components.single()])
    }
}
