package com.ainalluna.michimusica

import com.ainalluna.michimusica.lists.PlaylistDocument
import org.junit.Assert.*
import org.junit.Test

class PlaylistDocumentTest {
    private val library = listOf("Luna de septiembre.mp3", "100% real.mp3", "Me+You (live).mp3", "Canción #1 | B.flac", "Grave`s.ogg", "Aire - Remastered.mp3")

    @Test fun renderedDocumentRoundTripsThroughTheImporterInOrder() {
        val wanted = listOf("Canción #1 | B.flac", "100% real.mp3", "Me+You (live).mp3", "Grave`s.ogg", "Luna de septiembre.mp3")
        val markdown = PlaylistDocument.render("Mi lista", wanted)
        assertTrue(markdown.startsWith("# Mi lista\n\n- `"))
        val entries = PlaylistDocument.entries(markdown, library)
        assertEquals("Mi lista", entries.title)
        assertEquals(wanted, entries.filenames)
        assertTrue(entries.missing.isEmpty())
    }

    @Test fun missingEntriesArePreservedAfterTheAvailableOnes() {
        val markdown = PlaylistDocument.render("L", listOf("Ya no está.mp3", "Aire - Remastered.mp3"))
        val entries = PlaylistDocument.entries(markdown, library)
        assertEquals(listOf("Aire - Remastered.mp3"), entries.filenames)
        assertEquals(listOf("Ya no está.mp3"), entries.missing)
        assertEquals(listOf("Aire - Remastered.mp3", "Ya no está.mp3"), entries.all)
    }

    @Test fun namesAreSafeAndUnique() {
        assertEquals("Para dormir_ noche", PlaylistDocument.safeListName("  Para dormir: noche  "))
        assertEquals("Lista", PlaylistDocument.safeListName("   "))
        assertEquals(80, PlaylistDocument.safeListName("x".repeat(200)).length)
        assertEquals("Fiesta", PlaylistDocument.uniqueName("Fiesta", listOf("Noche.md")))
        assertEquals("Fiesta (2)", PlaylistDocument.uniqueName("Fiesta", listOf("fiesta.md")))
        assertEquals("Fiesta (3)", PlaylistDocument.uniqueName("Fiesta", listOf("Fiesta.md", "Fiesta (2).md")))
        assertTrue(PlaylistDocument.uniqueName("y".repeat(80), listOf("y".repeat(80) + ".md")).length <= 80)
    }

    @Test fun moveKeepsBoundsAndOrder() {
        assertEquals(listOf("b", "a", "c"), PlaylistDocument.move(listOf("a", "b", "c"), 1, -1))
        assertEquals(listOf("a", "c", "b"), PlaylistDocument.move(listOf("a", "b", "c"), 1, +1))
        assertEquals(listOf("a", "b", "c"), PlaylistDocument.move(listOf("a", "b", "c"), 0, -1))
        assertEquals(listOf("a", "b", "c"), PlaylistDocument.move(listOf("a", "b", "c"), 2, +1))
    }
}
