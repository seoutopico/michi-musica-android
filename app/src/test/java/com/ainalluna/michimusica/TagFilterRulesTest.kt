package com.ainalluna.michimusica

import com.ainalluna.michimusica.tags.TagFilter
import com.ainalluna.michimusica.tags.TagFilterRules
import com.ainalluna.michimusica.tags.TagKind
import com.ainalluna.michimusica.tags.TagSearch
import org.junit.Assert.*
import org.junit.Test

class TagFilterRulesTest {
    private val library = mapOf(
        "nana" to setOf("E1", "A3", "M1", "G9"),
        "lluvia" to setOf("E1", "A2", "M1", "G7"),
        "fiesta" to setOf("E3", "A6", "M4", "G4"),
        "camino" to setOf("E2", "A1", "M5", "G1"),
        "sin" to emptySet(),
    )
    private val items = library.keys.toList()
    private fun tags(item: String) = library.getValue(item)

    @Test fun orInsideADimensionAndBetweenDimensions() {
        assertEquals(listOf("nana", "lluvia"), TagFilterRules.apply(TagFilter(setOf("E1")), items, ::tags))
        assertEquals(listOf("nana", "lluvia", "camino"), TagFilterRules.apply(TagFilter(setOf("E1", "E2")), items, ::tags)) // OR en Energía
        assertEquals(listOf("nana"), TagFilterRules.apply(TagFilter(setOf("E1", "A3")), items, ::tags)) // AND entre dimensiones
        assertEquals(listOf("nana", "lluvia"), TagFilterRules.apply(TagFilter(setOf("E1", "M1")), items, ::tags))
        assertTrue(TagFilterRules.apply(TagFilter(setOf("E1", "M4")), items, ::tags).isEmpty())
        assertEquals(items, TagFilterRules.apply(TagFilter(), items, ::tags))
        assertEquals(listOf("sin"), TagFilterRules.apply(TagFilter(untagged = true), items, ::tags))
        assertFalse(TagFilterRules.matches(TagFilter(setOf("ZZ")), setOf("E1"))) // un código desconocido nunca coincide
    }

    @Test fun liveCountsDescribeWhatHappensWhenTappingEachChip() {
        val counts = TagFilterRules.counts(items, ::tags, TagFilter(setOf("E1")), TagKind.MUSIC)
        assertEquals(5, counts["E1"]) // tocar la seleccionada la quita: vuelve a verse todo
        assertEquals(1, counts["E3"]) // sustituye E1 por E3
        assertEquals(1, counts["A3"]) // E1 y A3
        assertEquals(0, counts["M4"]) // E1 y Fiesta: nada
        assertEquals(2, TagFilterRules.counts(items, ::tags, TagFilter(), TagKind.MUSIC)["M1"])
        assertEquals(1, TagFilterRules.untaggedCount(items, ::tags))
    }

    @Test fun topCodesOrderByFrequencyThenVocabulary() {
        assertEquals(listOf("E1", "M1", "E2", "E3"), TagFilterRules.topCodes(items, ::tags, TagKind.MUSIC, limit = 4)) // 2, 2 y luego empate a 1 en orden del vocabulario
        assertTrue(TagFilterRules.topCodes(listOf("sin"), ::tags, TagKind.MUSIC).isEmpty())
    }

    @Test fun headlinesReadNaturally() {
        assertEquals("Tranquila y Para dormir", TagFilterRules.describe(TagFilter(setOf("M1", "E1"))))
        assertEquals("Alegre o Festiva", TagFilterRules.describe(TagFilter(setOf("A6", "A1"))))
        assertEquals("Sin etiquetar", TagFilterRules.describe(TagFilter(untagged = true)))
        assertEquals("9 de 110 · Tranquila y Para dormir", TagFilterRules.headline(TagFilter(setOf("E1", "M1")), 9, 110))
        assertEquals("1 canción", TagFilterRules.headline(TagFilter(), 1, 1))
        assertEquals("110 canciones", TagFilterRules.headline(TagFilter(), 110, 110))
    }

    @Test fun searchRecognisesTagNamesWithoutAccents() {
        assertEquals(listOf("E1"), TagSearch.matchTagLabels("tranqui").map { it.code })
        assertEquals(listOf("A2"), TagSearch.matchTagLabels("MELANCOLICA").map { it.code })
        assertEquals(listOf("M1"), TagSearch.matchTagLabels("para dormir").map { it.code })
        assertTrue(TagSearch.matchTagLabels("t").isEmpty())
        assertTrue(TagSearch.matchTagLabels("misterio").isEmpty()) // Tema es de podcasts
        assertEquals(listOf("T2"), TagSearch.matchTagLabels("misterio", TagKind.PODCAST).map { it.code })
        assertEquals("Tranquila Relajante", TagSearch.searchableLabels(setOf("E1", "A3")))
    }
}
