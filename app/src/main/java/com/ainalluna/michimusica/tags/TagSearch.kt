package com.ainalluna.michimusica.tags

import java.text.Normalizer

/** El campo «Buscar en tu música» también reconoce nombres de etiqueta y los ofrece como chip. */
object TagSearch {
    const val MIN_QUERY = 2

    private fun plain(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().trim()

    /** Etiquetas cuyo nombre contiene la consulta (sin acentos ni mayúsculas), en orden del vocabulario. */
    fun matchTagLabels(query: String, kind: TagKind = TagKind.MUSIC): List<TagDef> {
        val wanted = plain(query)
        if (wanted.length < MIN_QUERY) return emptyList()
        return TagVocabulary.all.filter { it.dimension.kind == kind && (plain(it.label).contains(wanted) || plain(it.headerLabel).contains(wanted)) }
    }

    /** Texto buscable de las etiquetas de una canción, para que escribir «relajante» también encuentre por etiqueta. */
    fun searchableLabels(codes: Set<String>): String = codes.joinToString(" ") { TagVocabulary.label(it) }
}
