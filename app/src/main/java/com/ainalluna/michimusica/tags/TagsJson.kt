package com.ainalluna.michimusica.tags

/**
 * Formato de `Michi Etiquetas/etiquetas.json`. Legible desde Windows, acotado y tolerante:
 * los códigos desconocidos se descartan al leer (vocabulario cerrado) y una versión futura no rompe la lectura.
 */
internal object TagsJson {
    const val FORMAT_VERSION = 1
    const val MAX_SONGS = 20_000
    const val MAX_SHOWS = 200
    const val MAX_LISTS = 100
    const val MAX_CODES = 12
    const val MAX_NAME = 512

    fun encode(state: TagsState): String {
        val root = linkedMapOf<String, Any?>(
            "version" to FORMAT_VERSION,
            "vocabulario" to TagVocabulary.VERSION,
            "actualizado" to state.updated,
            "canciones" to state.songs.values.sortedBy { tagKey(it.name) }.associate { it.name to entry(it) },
            "programas" to state.shows.values.sortedBy { it.name }.associate { it.name to entry(it) },
            "listas" to state.lists.map { list ->
                linkedMapOf("id" to list.id, "nombre" to list.name, "t" to list.created,
                    "filtro" to linkedMapOf("e" to TagVocabulary.sorted(list.filter.codes), "sin" to list.filter.untagged))
            },
        )
        return MiniJson.write(root)
    }

    private fun entry(entry: TagEntry) = linkedMapOf<String, Any?>(
        "e" to TagVocabulary.sorted(entry.codes),
        "o" to if (entry.origin == TagOrigin.AI) "ia" else "manual",
        "ok" to entry.confirmed,
        "t" to entry.updated,
    )

    fun decode(text: String): TagsState {
        val root = MiniJson.parse(text).asJsonObject() ?: throw IllegalArgumentException("El archivo de etiquetas no es un objeto JSON.")
        val version = root["version"].asJsonLong() ?: throw IllegalArgumentException("El archivo de etiquetas no indica versión.")
        require(version >= 1) { "Versión del archivo de etiquetas no válida." }
        val songs = entries(root["canciones"], TagKind.MUSIC, MAX_SONGS, keyed = ::tagKey)
        val shows = entries(root["programas"], TagKind.PODCAST, MAX_SHOWS, keyed = { it })
        val lists = root["listas"].asJsonArray().orEmpty().take(MAX_LISTS).mapNotNull { raw ->
            val obj = raw.asJsonObject() ?: return@mapNotNull null
            val id = obj["id"].asJsonString()?.take(64)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = obj["nombre"].asJsonString()?.take(120)?.trim()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val filter = obj["filtro"].asJsonObject()
            val codes = TagVocabulary.sorted(filter?.get("e").asJsonArray().orEmpty().mapNotNull { it.asJsonString() }.take(MAX_CODES)).toSet()
            val untagged = filter?.get("sin").asJsonBoolean() ?: false
            if (codes.isEmpty() && !untagged) null else DynamicList(id, name, TagFilter(codes, untagged), obj["t"].asJsonLong() ?: 0L)
        }.distinctBy { it.id }
        return TagsState(songs, shows, lists, root["actualizado"].asJsonLong() ?: 0L)
    }

    private fun entries(raw: Any?, kind: TagKind, max: Int, keyed: (String) -> String): Map<String, TagEntry> {
        val obj = raw.asJsonObject() ?: return emptyMap()
        val result = LinkedHashMap<String, TagEntry>()
        for ((name, value) in obj) {
            if (result.size >= max) break
            if (name.isBlank() || name.length > MAX_NAME) continue
            val item = value.asJsonObject() ?: continue
            val codes = TagVocabulary.sanitize(item["e"].asJsonArray().orEmpty().mapNotNull { it.asJsonString() }.take(MAX_CODES), kind)
            if (codes.isEmpty()) continue
            val entry = TagEntry(
                name = name,
                codes = codes,
                origin = if (item["o"].asJsonString() == "ia") TagOrigin.AI else TagOrigin.MANUAL,
                confirmed = item["ok"].asJsonBoolean() ?: true,
                updated = item["t"].asJsonLong() ?: 0L,
            )
            result[keyed(name)] = entry
        }
        return result
    }
}
