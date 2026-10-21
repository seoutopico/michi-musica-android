package com.ainalluna.michimusica.tags

/**
 * «Pedir a la IA» una lista: se envía el catálogo compacto («n|título|artista|códigos») y la petición en texto;
 * la respuesta son números del catálogo, de modo que el modelo no puede inventar canciones.
 */
object PlaylistSuggester {
    const val MAX_CATALOG = 1_500
    const val MAX_PROMPT = 500
    const val MAX_TOKENS = 2_500
    const val MIN_TRACKS = 1
    const val MAX_TRACKS = 60
    const val SCHEMA_NAME = "michi_playlist_v1"
    const val DEFAULT_NAME = "Lista de la IA"

    data class Parsed(val name: String, val line: String, val tracks: List<Int>)

    fun catalogLine(index: Int, title: String, artist: String, filename: String, codes: Set<String>): String =
        "$index|${TagSuggester.clean(title).ifBlank { TagSuggester.clean(filename.substringBeforeLast('.')) }}|${TagSuggester.clean(artist)}|${TagVocabulary.sorted(codes).joinToString(" ")}"

    fun systemPrompt(): String =
        "Creas listas de reproducción a partir del catálogo de la persona. Cada línea del catálogo es n|título|artista|códigos de etiqueta " +
        "(E energía 1 tranquila-3 alta; A ánimo: A1 Alegre, A2 Melancólica, A3 Relajante, A4 Intensa, A5 Romántica, A6 Festiva; " +
        "M momento: M1 Dormir, M2 Concentrarse, M3 Moverse, M4 Fiesta, M5 Viaje; G género: G1 Pop, G2 Rock, G3 Indie, G4 Electrónica, G5 Urbano, G6 Latina, G7 Clásica, G8 Jazz y soul, G9 Folk y cantautor, G10 Banda sonora, G11 Infantil, G12 Otros). " +
        "Elige solo números del catálogo que encajen con la petición, entre 5 y 40 si es posible, en el orden en que conviene escucharlas. " +
        "Devuelve también un nombre corto (máximo 40 caracteres) y una línea que describa la lista. Si nada encaja, devuelve tracks vacío."

    fun userPrompt(request: String, catalog: List<String>): String =
        "Petición: ${TagSuggester.clean(request).take(MAX_PROMPT)}\n\nCatálogo:\n${catalog.joinToString("\n")}"

    fun schema(): Map<String, Any?> = mapOf(
        "type" to "object", "additionalProperties" to false, "required" to listOf("name", "line", "tracks"),
        "properties" to mapOf(
            "name" to mapOf("type" to "string"),
            "line" to mapOf("type" to "string"),
            "tracks" to mapOf("type" to "array", "items" to mapOf("type" to "integer")),
        ),
    )

    /** Números válidos, únicos y en orden; nombre acotado con valor por defecto. Lanza si no tiene la forma esperada o no hay pistas. */
    fun parse(content: String, catalogSize: Int): Parsed {
        val root = runCatching { MiniJson.parse(content).asJsonObject() }.getOrNull() ?: throw IllegalArgumentException("La IA devolvió un formato inesperado.")
        val tracks = root["tracks"].asJsonArray().orEmpty().mapNotNull { it.asJsonLong()?.toInt() }.filter { it in 1..catalogSize }.distinct().take(MAX_TRACKS)
        if (tracks.size < MIN_TRACKS) throw IllegalArgumentException("La IA no encontró canciones que encajen. Prueba a describirlo de otra forma o etiqueta más canciones.")
        val name = TagSuggester.clean(root["name"].asJsonString().orEmpty()).take(60).ifBlank { DEFAULT_NAME }
        val line = TagSuggester.clean(root["line"].asJsonString().orEmpty()).take(160)
        return Parsed(name, line, tracks)
    }
}
