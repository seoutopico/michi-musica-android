package com.ainalluna.michimusica

import com.ainalluna.michimusica.youtube.matchingRecents
import com.ainalluna.michimusica.youtube.rememberedSearches
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentSearchesTest {
    @Test fun newestGoesFirstWithoutDuplicates() {
        assertEquals(listOf("isla bonita", "alegría"), rememberedSearches(listOf("alegría", "Isla Bonita"), "  isla   bonita "))
    }

    @Test fun keepsOnlyTheLimit() {
        val recents = (1..8).map { "búsqueda $it" }
        val result = rememberedSearches(recents, "nueva")
        assertEquals(8, result.size)
        assertEquals("nueva", result.first())
        assertEquals("búsqueda 7", result.last())
    }

    @Test fun blankQueryChangesNothing() {
        assertEquals(listOf("alegría"), rememberedSearches(listOf("alegría"), "   "))
    }

    @Test fun typingFiltersRecents() {
        val recents = listOf("isla bonita", "cirque du soleil", "La Isla mínima")
        assertEquals(recents, matchingRecents(recents, " "))
        assertEquals(listOf("isla bonita", "La Isla mínima"), matchingRecents(recents, "ISLA"))
    }
}
