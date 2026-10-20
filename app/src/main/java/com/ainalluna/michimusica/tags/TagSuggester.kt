package com.ainalluna.michimusica.tags

/**
 * Sugerencias de etiquetas con el vocabulario cerrado. Entrada mínima por pista («n|título|artista|álbum»),
 * salida en códigos validada contra el vocabulario; «?» cuando el modelo no está seguro, que se traduce en dejar vacía esa dimensión.
 * Todo lo que hay aquí es puro y se prueba sin red; la llamada vive en [OpenAiChat].
 */
object TagSuggester {
    const val BATCH = 40
    const val MAX_FIELD = 120
    const val MAX_TOKENS_PER_TRACK = 40
    private const val UNKNOWN = "?"

    fun clean(value: String): String = value.replace(Regex("[\\p{Cntrl}|]+"), " ").replace(Regex("\\s+"), " ").trim().take(MAX_FIELD)

    /** «3|Luna de septiembre|Michi|Noches tranquilas». Si no hay título, el nombre de archivo sin extensión. */
    fun trackLine(index: Int, title: String, artist: String, album: String, filename: String): String {
        val shownTitle = clean(title).ifBlank { clean(filename.substringBeforeLast('.')) }
        return "$index|$shownTitle|${clean(artist)}|${clean(album)}"
    }

    fun showLine(index: Int, title: String, author: String, description: String): String =
        "$index|${clean(title)}|${clean(author)}|${clean(description).take(200)}"

    fun <T> batches(items: List<T>, size: Int = BATCH): List<List<T>> = if (items.isEmpty()) emptyList() else items.chunked(size)

    fun maxTokens(count: Int): Int = (count * MAX_TOKENS_PER_TRACK + 200).coerceAtMost(4_000)

    /** Instrucciones generadas desde el vocabulario, para que prompt y esquema nunca diverjan. */
    fun systemPrompt(kind: TagKind): String = buildString {
        if (kind == TagKind.MUSIC) append("Eres un clasificador musical. Cada línea es una pista: n|título|artista|álbum. Devuelve para cada pista códigos del vocabulario cerrado. ")
        else append("Eres un clasificador de podcasts. Cada línea es un programa: n|título|autor|descripción. Devuelve para cada programa códigos del vocabulario cerrado. ")
        TagVocabulary.dimensions(kind).forEach { dimension ->
            append(dimension.label).append(if (dimension.single) ": " else " (varios, puede quedar vacío): ")
            append(TagVocabulary.of(dimension).joinToString(", ") { "${it.code} ${it.label}" }).append(". ")
        }
        append("Si no reconoces la pista con seguridad, responde \"?\" en esa dimensión. No inventes.")
    }

    private fun field(dimension: TagDimension) = when (dimension) {
        TagDimension.ENERGY -> "energy"; TagDimension.MOOD -> "mood"; TagDimension.MOMENT -> "moments"; TagDimension.GENRE -> "genre"
        TagDimension.TOPIC -> "topic"; TagDimension.TONE -> "tone"
    }

    fun schemaName(kind: TagKind) = if (kind == TagKind.MUSIC) "michi_music_tags_v${TagVocabulary.VERSION}" else "michi_podcast_tags_v${TagVocabulary.VERSION}"

    /** Esquema estricto: todas las propiedades obligatorias, sin propiedades extra; opcionales modelados con «?» o lista vacía. */
    fun schema(kind: TagKind): Map<String, Any?> {
        val properties = linkedMapOf<String, Any?>("n" to mapOf("type" to "integer"))
        TagVocabulary.dimensions(kind).forEach { dimension ->
            val codes = TagVocabulary.of(dimension).map { it.code }
            properties[field(dimension)] = if (dimension.single) mapOf("type" to "string", "enum" to codes + UNKNOWN)
            else mapOf("type" to "array", "items" to mapOf("type" to "string", "enum" to codes))
        }
        val item = mapOf("type" to "object", "additionalProperties" to false, "required" to properties.keys.toList(), "properties" to properties)
        return mapOf("type" to "object", "additionalProperties" to false, "required" to listOf("tracks"),
            "properties" to mapOf("tracks" to mapOf("type" to "array", "items" to item)))
    }

    /**
     * Códigos válidos por número de pista (1..expected). Pistas fuera de rango, duplicadas o sin ningún código válido se omiten.
     * Lanza [IllegalArgumentException] si el contenido no tiene la forma esperada.
     */
    fun parse(content: String, expected: Int, kind: TagKind): Map<Int, Set<String>> {
        val root = runCatching { MiniJson.parse(content).asJsonObject() }.getOrNull() ?: throw IllegalArgumentException("La IA devolvió un formato inesperado.")
        val tracks = root["tracks"].asJsonArray() ?: throw IllegalArgumentException("La IA no devolvió la lista de pistas.")
        val result = LinkedHashMap<Int, Set<String>>()
        tracks.forEach { raw ->
            val item = raw.asJsonObject() ?: return@forEach
            val n = item["n"].asJsonLong()?.toInt() ?: return@forEach
            if (n !in 1..expected || result.containsKey(n)) return@forEach
            val codes = mutableListOf<String>()
            TagVocabulary.dimensions(kind).forEach { dimension ->
                val value = item[field(dimension)]
                if (dimension.single) value.asJsonString()?.takeIf { it != UNKNOWN }?.let(codes::add)
                else value.asJsonArray().orEmpty().mapNotNull { it.asJsonString() }.forEach(codes::add)
            }
            val clean = TagVocabulary.sanitize(codes, kind)
            if (clean.isNotEmpty()) result[n] = clean
        }
        return result
    }
}
