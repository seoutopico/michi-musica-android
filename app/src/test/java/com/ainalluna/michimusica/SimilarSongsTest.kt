package com.ainalluna.michimusica

import com.ainalluna.michimusica.tags.SimilarSongs
import com.ainalluna.michimusica.tags.TagFilter
import com.ainalluna.michimusica.tags.TagSource
import org.junit.Assert.*
import org.junit.Test

class SimilarSongsTest {
    private val seed = setOf("E2", "A1", "M4", "M5", "G10")

    @Test fun scoreWeighsMoodAndEnergyMostThenGenreAndEachMoment() {
        assertEquals(2, SimilarSongs.score(seed, setOf("A1")))
        assertEquals(2, SimilarSongs.score(seed, setOf("E2")))
        assertEquals(1, SimilarSongs.score(seed, setOf("G10")))
        assertEquals(2, SimilarSongs.score(seed, setOf("M4", "M5")))
        assertEquals(7, SimilarSongs.score(seed, seed))
        assertEquals(0, SimilarSongs.score(seed, setOf("E1", "A2", "G1")))
        assertEquals(listOf("Alegre", "Fiesta"), SimilarSongs.shared(seed, setOf("A1", "M4", "G1")))
    }

    @Test fun similarAppliesThresholdOrderAndTieBreak() {
        val tags = mapOf(
            "seed" to seed,
            "fiesta" to setOf("E2", "A1", "M4", "G1"),    // 5 puntos
            "carrusel" to setOf("E2", "A1", "G10"),       // 5 puntos
            "camino" to setOf("E3", "A1", "M5", "G2"),    // 3 puntos
            "nana" to setOf("E1", "A3", "M1", "G9"),      // 0
            "casi" to setOf("E2", "G10"),                 // 3 puntos
            "lejos" to setOf("E2"),                       // 2 puntos: fuera
        )
        val tieBreak = mapOf("fiesta" to 1, "carrusel" to 0, "camino" to 5, "casi" to 2)
        val result = SimilarSongs.similar("seed", seed, tags.keys.toList(), { tags.getValue(it) }, tieBreak = { tieBreak[it] ?: 99 })
        assertEquals(listOf("carrusel", "fiesta", "casi", "camino"), result)
        assertTrue(SimilarSongs.similar("seed", emptySet(), tags.keys.toList(), { tags.getValue(it) }, tieBreak = { 0 }).isEmpty())
    }

    @Test fun seededOrderIsDeterministic() {
        val items = listOf("a", "b", "c", "d", "e")
        assertEquals(SimilarSongs.seededOrder("content://x", items), SimilarSongs.seededOrder("content://x", items))
        assertEquals(items.toSet(), SimilarSongs.seededOrder("content://x", items).keys)
    }

    @Test fun tagSourcesRoundTripAsStrings() {
        val filter = TagSource.Filter(TagFilter(setOf("M1", "E1")))
        assertEquals("michi://tags/filter?c=E1,M1&sin=0", filter.encode())
        assertEquals(filter, TagSource.parse(filter.encode()))
        val similar = TagSource.Similar("content://com.android.externalstorage.documents/tree/primary%3Amusica/document/primary%3Amusica%2FAlegria.mp3")
        assertEquals(similar, TagSource.parse(similar.encode()))
        assertEquals(TagSource.Dynamic("d-3f2a"), TagSource.parse("michi://tags/list?id=d-3f2a"))
        assertEquals(TagSource.Filter(TagFilter(untagged = true)), TagSource.parse("michi://tags/filter?c=&sin=1"))
        assertNull(TagSource.parse("michi://tags/filter?c=ZZ&sin=0"))
        assertNull(TagSource.parse("content://documents/tree/x"))
        assertNull(TagSource.parse("michi://tags/otro?id=1"))
        assertNull(TagSource.parse(null))
        assertFalse(TagSource.isTagSource("content://x"))
        assertTrue(TagSource.isTagSource("michi://tags/similar?id=x"))
    }
}
