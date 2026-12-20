package com.sorcerer.sorcery.iconpack

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class HomeTabsTest {
    private val defaults = listOf("new", "installed", "all", "ai")
    private val tabs = HomeTabs(defaults)

    @Test fun hidingAndRestoringKeepsTheMovedPosition() {
        val changed = tabs.move(1, 0).toggle("new")
        assertEquals(listOf("installed", "all", "ai"), changed.visible)
        assertEquals(listOf("installed", "new", "all", "ai"), changed.toggle("new").visible)
        assertEquals(listOf("installed", "all", "ai", "new"), changed.move(1, 3).toggle("new").visible)
    }

    @Test fun evenSpecialTabsCanBeHiddenExceptTheLastVisibleTab() {
        val one = tabs.toggle("new").toggle("all").toggle("ai")
        assertEquals(listOf("installed"), one.visible)
        assertSame(one, one.toggle("installed"))
        assertEquals(listOf("all"), one.toggle("all").toggle("installed").visible)
    }

    @Test fun preserveSelectionByIdOrUseFirstVisible() {
        val changed = tabs.move(2, 1).toggle("new")
        assertEquals(1, changed.selectedIndex("installed"))
        assertEquals(0, changed.selectedIndex("new"))
        assertEquals(0, changed.selectedIndex(null))
        assertEquals("all", changed.visible.first())
    }

    @Test fun upgradeDropsObsoleteAndDuplicateIdsAndAppendsNewOnes() {
        val merged = HomeTabs.reconcile(defaults + "cars",
            listOf("installed", "old", "new", "installed", "all"), setOf("old", "new"))
        assertEquals(listOf("installed", "new", "all", "ai", "cars"), merged.order)
        assertEquals(listOf("installed", "all", "ai", "cars"), merged.visible)
        assertEquals(setOf("new"), merged.hidden)
    }

    @Test fun removingOnlyVisibleCategoryRestoresDefaults() {
        assertEquals(tabs, HomeTabs.reconcile(defaults, listOf("old") + defaults.reversed(), defaults.toSet()))
    }
}
