package com.ainalluna.michimusica.tags

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Fuente de reproducción basada en etiquetas, codificada como `michi://tags/...` para viajar por el mismo
 * camino que las listas Markdown (`playlist_uri` en preferencias y en los metadatos de la cola).
 * Solo cadenas: así se prueba sin Android y la actividad convierte a `Uri` en el borde.
 */
sealed interface TagSource {
    data class Filter(val filter: TagFilter) : TagSource
    data class Similar(val songId: String) : TagSource
    data class Dynamic(val listId: String) : TagSource

    fun encode(): String = when (this) {
        is Filter -> "$PREFIX/filter?c=${TagVocabulary.sorted(filter.codes).joinToString(",")}&sin=${if (filter.untagged) 1 else 0}"
        is Similar -> "$PREFIX/similar?id=${URLEncoder.encode(songId, "UTF-8")}"
        is Dynamic -> "$PREFIX/list?id=${URLEncoder.encode(listId, "UTF-8")}"
    }

    companion object {
        const val SCHEME = "michi"
        const val PREFIX = "$SCHEME://tags"

        fun isTagSource(raw: String?): Boolean = raw != null && raw.startsWith("$PREFIX/")

        fun parse(raw: String?): TagSource? {
            if (raw == null || !isTagSource(raw) || raw.length > 4_096) return null
            val rest = raw.removePrefix("$PREFIX/")
            val path = rest.substringBefore('?')
            val params = rest.substringAfter('?', "").split('&').filter { it.contains('=') }
                .associate { it.substringBefore('=') to runCatching { URLDecoder.decode(it.substringAfter('='), "UTF-8") }.getOrDefault("") }
            return when (path) {
                "filter" -> {
                    val codes = params["c"].orEmpty().split(',').filter { it.isNotBlank() }
                    val filter = TagFilter(TagVocabulary.sorted(codes).toSet(), params["sin"] == "1")
                    if (filter.isEmpty) null else Filter(filter)
                }
                "similar" -> params["id"]?.takeIf { it.isNotBlank() }?.let(::Similar)
                "list" -> params["id"]?.takeIf { it.isNotBlank() }?.let(::Dynamic)
                else -> null
            }
        }
    }
}
