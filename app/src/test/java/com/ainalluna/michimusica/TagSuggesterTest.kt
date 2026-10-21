package com.ainalluna.michimusica

import com.ainalluna.michimusica.tags.*
import org.junit.Assert.*
import org.junit.Test

class TagSuggesterTest {
    @Test fun trackLinesAreCompactAndSanitised() {
        assertEquals("3|Luna de septiembre|Michi|Noches tranquilas", TagSuggester.trackLine(3, "Luna de septiembre", "Michi", "Noches tranquilas", "x.mp3"))
        assertEquals("1|Aire - Remastered||", TagSuggester.trackLine(1, "", "", "", "Aire - Remastered.mp3"))
        assertEquals("1|a b|c d|", TagSuggester.trackLine(1, "a|b", "c\nd", "\u0001", "x.mp3"))
        assertEquals(TagSuggester.MAX_FIELD, TagSuggester.clean("x".repeat(500)).length)
        assertEquals(listOf(40, 40, 40, 12), TagSuggester.batches((1..132).toList()).map { it.size })
        assertTrue(TagSuggester.batches(emptyList<Int>()).isEmpty())
        assertEquals(3900, TagSuggester.maxTokens(40))
        assertTrue(OpenAiChat.supportsTemperature("gpt-4.1-mini")); assertFalse(OpenAiChat.supportsTemperature("gpt-6-luna")); assertFalse(OpenAiChat.supportsTemperature("o3"))
    }

    @Test fun schemaAndPromptComeFromTheVocabulary() {
        val schema = TagSuggester.schema(TagKind.MUSIC)
        val json = MiniJson.write(schema)
        assertTrue(json.contains("\"additionalProperties\":false"))
        assertTrue(json.contains("\"required\":[\"n\",\"energy\",\"mood\",\"moments\",\"genre\"]"))
        assertTrue(json.contains("\"G12\",\"?\""))
        val prompt = TagSuggester.systemPrompt(TagKind.MUSIC)
        TagVocabulary.codes(TagKind.MUSIC).forEach { assertTrue(it, prompt.contains("$it ")) }
        assertTrue(TagSuggester.systemPrompt(TagKind.PODCAST).contains("T2 Misterio"))
        assertTrue(prompt.contains("Rellena siempre Energía, Ánimo y Género")) // la prueba real con nano dejó dimensiones vacías
        assertEquals("gpt-6-luna", ApiKeyStore.DEFAULT_MODEL)
        val body = OpenAiChat.body("gpt-4.1-nano", "s", "u", "n", schema, 100)
        assertTrue(body.contains("\"store\":false") && body.contains("\"temperature\":0") && body.contains("\"strict\":true"))
        val modern = OpenAiChat.body("gpt-6-luna", "s", "u", "n", schema, 100)
        assertFalse(modern.contains("temperature")); assertTrue(modern.contains("\"reasoning_effort\":\"low\""))
        assertFalse(body.contains("reasoning_effort"))
    }

    @Test fun parseValidatesEveryTrack() {
        val content = """{"tracks":[
            {"n":1,"energy":"E1","mood":"A3","moments":["M1","M1","M2"],"genre":"G9"},
            {"n":2,"energy":"?","mood":"?","moments":[],"genre":"?"},
            {"n":3,"energy":"E3","mood":"A6","moments":["M4"],"genre":"ZZ"},
            {"n":9,"energy":"E1","mood":"A1","moments":[],"genre":"G1"},
            {"n":1,"energy":"E3","mood":"A1","moments":[],"genre":"G1"},
            "basura"]}"""
        val parsed = TagSuggester.parse(content, 3, TagKind.MUSIC)
        assertEquals(setOf("E1", "A3", "M1", "M2", "G9"), parsed[1])
        assertFalse(parsed.containsKey(2)) // todo «?»: sin sugerencia
        assertEquals(setOf("E3", "A6", "M4"), parsed[3])
        assertFalse(parsed.containsKey(9))
        assertEquals(setOf("T2", "O1"), TagSuggester.parse("""{"tracks":[{"n":1,"topic":"T2","tone":"O1"}]}""", 1, TagKind.PODCAST)[1])
        assertThrows(IllegalArgumentException::class.java) { TagSuggester.parse("{\"pistas\":[]}", 1, TagKind.MUSIC) }
        assertThrows(IllegalArgumentException::class.java) { TagSuggester.parse("no es json", 1, TagKind.MUSIC) }
    }

    @Test fun responseExtractionExplainsProblems() {
        assertEquals("{\"tracks\":[]}", OpenAiChat.extract("""{"choices":[{"finish_reason":"stop","message":{"role":"assistant","content":"{\"tracks\":[]}"}}]}"""))
        assertEquals("La respuesta de la IA llegó incompleta. Prueba con menos canciones.",
            assertThrows(IllegalArgumentException::class.java) { OpenAiChat.extract("""{"choices":[{"finish_reason":"length","message":{"content":"{"}}]}""") }.message)
        assertEquals("La IA ha rechazado la petición.",
            assertThrows(IllegalArgumentException::class.java) { OpenAiChat.extract("""{"choices":[{"message":{"refusal":"no","content":null}}]}""") }.message)
        assertThrows(IllegalArgumentException::class.java) { OpenAiChat.extract("""{"choices":[]}""") }
        assertThrows(IllegalArgumentException::class.java) { OpenAiChat.extract("<html>") }
    }

    @Test fun errorMessagesNeverLeakTheKeyOrTheBody() {
        val key = "sk-proj-SECRETO123456789012345"
        listOf(400, 401, 403, 404, 429, 500, 503, 418).forEach { code ->
            val text = OpenAiChat.message(code, "gpt-4.1-nano")
            assertFalse(text.contains(key)); assertTrue(text.isNotBlank())
        }
        assertTrue(OpenAiChat.message(401, "m").contains("clave"))
        assertTrue(OpenAiChat.message(404, "modelo-x").contains("modelo-x"))
        assertEquals("No hay conexión a internet.", OpenAiChat.networkMessage(java.net.UnknownHostException("api.openai.com")))
        assertEquals("La IA tarda demasiado en responder. Inténtalo de nuevo.", OpenAiChat.networkMessage(java.net.SocketTimeoutException()))
    }

    @Test fun apiKeyShapeIsChecked() {
        assertNotNull(ApiKeyStore.validate(" sk-proj-abcDEF123_456-789012345678 "))
        assertNull(ApiKeyStore.validate("abc"))
        assertNull(ApiKeyStore.validate("sk-con espacios 1234567890123456"))
        assertNull(ApiKeyStore.validate("pk-abcdefghijklmnopqrstuvwxyz"))
        assertEquals("sk-…5678", ApiKeyStore.masked("sk-proj-abcdefghijklmnop12345678"))
    }

    @Test fun playlistSuggestionsResolveOnlyCatalogNumbers() {
        assertEquals("4|Luna|Michi|E1 A3 M1", PlaylistSuggester.catalogLine(4, "Luna", "Michi", "x.mp3", setOf("M1", "E1", "A3")))
        val parsed = PlaylistSuggester.parse("""{"name":"  Noche serena ","line":"Para bajar el ritmo","tracks":[3,1,3,99,0,2]}""", 10)
        assertEquals("Noche serena", parsed.name)
        assertEquals(listOf(3, 1, 2), parsed.tracks)
        assertEquals(PlaylistSuggester.DEFAULT_NAME, PlaylistSuggester.parse("""{"name":"","line":"","tracks":[1]}""", 1).name)
        assertThrows(IllegalArgumentException::class.java) { PlaylistSuggester.parse("""{"name":"x","line":"","tracks":[]}""", 5) }
        assertThrows(IllegalArgumentException::class.java) { PlaylistSuggester.parse("""{"name":"x","line":"","tracks":[7]}""", 5) }
        assertTrue(PlaylistSuggester.userPrompt("x".repeat(900), listOf("1|a|b|")).length < 700)
    }
}
