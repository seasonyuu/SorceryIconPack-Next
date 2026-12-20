package com.sorcerer.sorcery.iconpack

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test

class EntryIconLoaderTest {
    @Test fun loadingKeepsTheFinalCaptionWhileSharedElementsTravel() {
        val loading = originalCaption(loading = true, hasIcon = false)
        assertEquals(R.string.app_original, loading)
        assertEquals(loading, originalCaption(loading = false, hasIcon = true))
        assertEquals(R.string.original_unavailable, originalCaption(loading = false, hasIcon = false))
    }

    @Test fun switchingClearsOldArtworkAndIgnoresLateResults() = runBlocking {
        val slow = CompletableDeferred<String>()
        val states = mutableListOf<Pair<Boolean, String?>>()
        val loader = EntryIconLoader<String>(this, { entry ->
            when (entry.name) {
                "Slow" -> withContext(NonCancellable) { slow.await() }
                "Missing" -> null
                else -> entry.name
            }
        }) { loading, icon -> states.add(loading to icon) }

        loader.select(LaunchEntry("First", "a/Main"))
        yield()
        loader.select(LaunchEntry("Slow", "b/Main"))
        yield()
        loader.select(LaunchEntry("Missing", "c/Main"))
        yield()
        loader.select(LaunchEntry("Last", "d/Main"))
        yield()
        slow.complete("Slow")
        yield()
        assertEquals(listOf(
            true to null, false to "First", true to null,
            true to null, false to null, true to null, false to "Last"
        ), states)
    }
}
