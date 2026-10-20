package com.ainalluna.michimusica

import com.ainalluna.michimusica.tags.*
import org.junit.Assert.*
import org.junit.Test

class TagsJsonTest {
    private val state = TagsState(
        songs = mapOf(
            tagKey("No Doubt - It's My Life.mp3") to TagEntry("No Doubt - It's My Life.mp3", setOf("E3", "A1", "M3", "G2"), TagOrigin.AI, confirmed = false, updated = 10L),
            tagKey("Nana del gato.mp3") to TagEntry("Nana del gato.mp3", setOf("E1", "A3", "M1", "G9"), updated = 11L),
        ),
        shows = mapOf("https://example.org/feed.xml" to TagEntry("https://example.org/feed.xml", setOf("T2", "O2"), updated = 12L)),
        lists = listOf(DynamicList("d-1", "Para dormir", TagFilter(setOf("E1", "M1")), 13L)),
        updated = 14L,
    )

    @Test fun roundTripKeepsEverything() {
        val json = TagsJson.encode(state)
        assertTrue(json.contains("\"No Doubt - It's My Life.mp3\""))
        assertTrue(json.contains("\"version\":1"))
        val back = TagsJson.decode(json)
        assertEquals(state, back)
        assertFalse(back.songs.getValue(tagKey("no doubt - it's my life.mp3")).confirmed)
        assertEquals(TagOrigin.AI, back.songs.getValue(tagKey("No Doubt - It's My Life.mp3")).origin)
    }

    @Test fun decodeIsTolerantAndBounded() {
        val json = """{"version":7,"vocabulario":9,"actualizado":5,
            "canciones":{"a.mp3":{"e":["E1","E2","ZZ","T1"],"o":"ia","ok":true,"t":1},"vacia.mp3":{"e":["ZZ"]},"":{"e":["E1"]}},
            "programas":{"u":{"e":["T1","O1","E1"]}},
            "listas":[{"id":"x","nombre":"  ","filtro":{"e":["E1"]}},{"id":"y","nombre":"Y","filtro":{"e":["ZZ"],"sin":false}},{"id":"z","nombre":"Z","filtro":{"e":[],"sin":true}}],
            "futuro":{"ignorado":true}}"""
        val back = TagsJson.decode(json)
        assertEquals(setOf("E1"), back.songs.getValue("a.mp3").codes) // E2 descartado por dimensión única, ZZ y T1 por desconocido/otro tipo
        assertFalse(back.songs.containsKey("vacia.mp3"))
        assertEquals(1, back.songs.size)
        assertEquals(setOf("T1", "O1"), back.shows.getValue("u").codes)
        assertEquals(listOf("z"), back.lists.map { it.id })
        assertTrue(back.lists.single().filter.untagged)
        assertEquals(5L, back.updated)
    }

    @Test fun decodeRejectsWhatIsNotATagsFile() {
        assertThrows(IllegalArgumentException::class.java) { TagsJson.decode("[]") }
        assertThrows(IllegalArgumentException::class.java) { TagsJson.decode("{\"canciones\":{}}") }
        assertThrows(IllegalArgumentException::class.java) { TagsJson.decode("{\"version\":1,") }
    }

    @Test fun limitsAreEnforced() {
        val many = (1..(TagsJson.MAX_SONGS + 5)).joinToString(",") { "\"s$it.mp3\":{\"e\":[\"E1\"]}" }
        val back = TagsJson.decode("{\"version\":1,\"canciones\":{$many}}")
        assertEquals(TagsJson.MAX_SONGS, back.songs.size)
        val codes = (1..20).joinToString(",") { "\"M${it % 5 + 1}\"" }
        assertEquals(5, TagsJson.decode("{\"version\":1,\"canciones\":{\"a.mp3\":{\"e\":[$codes]}}}").songs.getValue("a.mp3").codes.size)
    }

    @Test fun miniJsonHandlesEscapesNumbersAndNesting() {
        val text = MiniJson.write(mapOf("t" to "línea\n\"comillas\" \\ \u0001", "n" to 3, "d" to 2.5, "b" to true, "z" to null, "l" to listOf(1, "a", mapOf("k" to listOf<Any>()))))
        val back = MiniJson.parse(text).asJsonObject()!!
        assertEquals("línea\n\"comillas\" \\ \u0001", back["t"])
        assertEquals(3L, back["n"].asJsonLong())
        assertEquals(2.5, back["d"])
        assertEquals(true, back["b"])
        assertNull(back["z"])
        assertEquals(listOf(1.0, "a", mapOf("k" to emptyList<Any>())), back["l"])
        assertEquals("é", MiniJson.parse("\"\\u00e9\""))
        assertThrows(IllegalArgumentException::class.java) { MiniJson.parse("{\"a\":1} x") }
        assertThrows(IllegalArgumentException::class.java) { MiniJson.parse("{\"a\":}") }
        assertThrows(IllegalArgumentException::class.java) { MiniJson.parse("[" .repeat(70) + "]".repeat(70)) }
    }
}
