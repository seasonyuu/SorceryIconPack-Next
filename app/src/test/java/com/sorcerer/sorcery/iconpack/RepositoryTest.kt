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
        assertTrue(catalog.gridItems("installed").isEmpty())
        assertTrue(repo.missingArtwork.isEmpty())
    }

    @Test fun tabsAndMatching() {
        assertEquals(listOf(tg), repo.gridItems("installed"))
        assertEquals(listOf(tg), repo.gridItems("chat"))
        assertEquals(listOf(alt), repo.gridItems("new"))
        assertEquals(tg, repo.byComponent[tg.components.single()])
    }
}
