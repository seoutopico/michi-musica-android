package com.ainalluna.michimusica

import com.ainalluna.michimusica.tags.TagDimension
import com.ainalluna.michimusica.tags.TagKind
import com.ainalluna.michimusica.tags.TagVocabulary
import org.junit.Assert.*
import org.junit.Test

class TagVocabularyTest {
    @Test fun vocabularyHasUniqueStableCodes() {
        assertEquals(39, TagVocabulary.all.size)
        assertEquals(TagVocabulary.all.size, TagVocabulary.all.map { it.code }.toSet().size)
        assertEquals("Tranquila", TagVocabulary.label("E1"))
        assertEquals("Para dormir", TagVocabulary.headerLabel("M1"))
        assertEquals("Dormir", TagVocabulary.label("M1"))
        assertEquals("ZZ", TagVocabulary.label("ZZ")) // un código desconocido no rompe la interfaz
        assertEquals(listOf(TagDimension.ENERGY, TagDimension.MOOD, TagDimension.MOMENT, TagDimension.GENRE), TagVocabulary.dimensions(TagKind.MUSIC))
        assertEquals(listOf(TagDimension.TOPIC, TagDimension.TONE), TagVocabulary.dimensions(TagKind.PODCAST))
        assertEquals(12, TagVocabulary.of(TagDimension.GENRE).size)
    }

    @Test fun sanitizeDropsUnknownCodesAndSecondValuesOfSingleDimensions() {
        assertEquals(setOf("E1", "A3", "M1", "M2", "G9"), TagVocabulary.validMusic(listOf("M2", "E1", "A3", "E3", "M1", "G9", "X9", "T1", "")))
        assertEquals(setOf("T2", "O1"), TagVocabulary.validPodcast(listOf("T2", "O1", "O3", "E1")))
        assertTrue(TagVocabulary.validMusic(emptyList()).isEmpty())
        assertEquals(listOf("E1", "A1", "M1", "G1"), TagVocabulary.sorted(setOf("G1", "M1", "A1", "E1", "nope")))
    }

    @Test fun toggleReplacesWithinSingleDimensionsAndAlternatesMoments() {
        assertEquals(setOf("E2"), TagVocabulary.toggle(setOf("E1"), "E2"))
        assertEquals(emptySet<String>(), TagVocabulary.toggle(setOf("E1"), "E1"))
        assertEquals(setOf("M1", "M3"), TagVocabulary.toggle(setOf("M1"), "M3"))
        assertEquals(setOf("M1"), TagVocabulary.toggle(setOf("M1", "M3"), "M3"))
        assertEquals(setOf("E1"), TagVocabulary.toggle(setOf("E1"), "desconocido"))
    }
}
