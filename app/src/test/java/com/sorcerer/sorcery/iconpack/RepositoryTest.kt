package com.sorcerer.sorcery.iconpack

import org.junit.Assert.*
import org.junit.Test

class RepositoryTest {
    private val tg = Icon("telegram_x", "Telegram X", 1, listOf("org.thunderdog.challegram/org.example.Main"), listOf("电报"), "chat")
    private val alt = Icon("blue", "Blue", 2, emptyList(), emptyList(), "")
    private val repo = IconRepository(listOf(tg, alt), setOf("blue"), listOf(LaunchEntry("Telegram", tg.components.single())),
        arrayOf("**B**", "blue", "**T**", "telegram_x"))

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

    @Test fun tabsAndMatching() {
        assertEquals(listOf(tg), repo.gridItems("installed"))
        assertEquals(listOf(tg), repo.gridItems("chat"))
        assertEquals(listOf(alt), repo.gridItems("new"))
        assertEquals(tg, repo.byComponent[tg.components.single()])
    }
}
