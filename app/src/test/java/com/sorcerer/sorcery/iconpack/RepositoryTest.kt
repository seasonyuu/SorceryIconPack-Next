package com.sorcerer.sorcery.iconpack

import org.junit.Assert.*
import org.junit.Test

class RepositoryTest {
    private val tg = Icon("telegram_x", "Telegram X", 1, listOf("org.thunderdog.challegram/org.example.Main"), listOf("电报"), "chat")
    private val alt = Icon("blue", "Blue", 2, emptyList(), emptyList(), "")
    private val repo = IconRepository(listOf(tg, alt), setOf("blue"), listOf(LaunchEntry("Telegram", tg.components.single())))

    @Test fun offlineSearch() {
        for (query in listOf("TELEGRAM X", "电报", "telegram_x", "thunderdog", "org.example.Main")) {
            assertEquals(listOf(tg), repo.search(query, "all"))
        }
        assertEquals(emptyList<Icon>(), repo.search("missing", "all"))
    }

    @Test fun tabsAndMatching() {
        assertEquals(listOf(tg), repo.search("", "installed"))
        assertEquals(listOf(tg), repo.search("", "chat"))
        assertEquals(listOf(alt), repo.search("", "new"))
        assertEquals(tg, repo.byComponent[tg.components.single()])
    }
}
