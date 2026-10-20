package com.ainalluna.michimusica.tags

/**
 * Reglas puras del filtro por etiquetas. Dentro de una dimensión los chips suman (OR);
 * entre dimensiones acotan (AND). La hoja de filtro muestra recuentos en vivo calculados aquí.
 */
object TagFilterRules {
    fun matches(filter: TagFilter, codes: Set<String>): Boolean {
        if (filter.untagged) return codes.isEmpty()
        if (filter.codes.isEmpty()) return true
        val wanted = filter.codes.groupBy { TagVocabulary.byCode(it)?.dimension }
        return wanted.all { (dimension, options) -> dimension != null && options.any { it in codes } }
    }

    fun <T> apply(filter: TagFilter, items: List<T>, tagsOf: (T) -> Set<String>): List<T> =
        if (filter.isEmpty) items else items.filter { matches(filter, tagsOf(it)) }

    /**
     * Cuántos elementos quedarían al tocar cada etiqueta partiendo del filtro actual.
     * Tocar una etiqueta ya seleccionada la quita; tocar otra de una dimensión única la sustituye.
     */
    fun <T> counts(items: List<T>, tagsOf: (T) -> Set<String>, current: TagFilter, kind: TagKind): Map<String, Int> {
        val tagged = items.map(tagsOf)
        return TagVocabulary.codes(kind).associateWith { code ->
            val next = TagFilter(TagVocabulary.toggle(current.codes, code), untagged = false)
            tagged.count { matches(next, it) }
        }
    }

    fun <T> untaggedCount(items: List<T>, tagsOf: (T) -> Set<String>): Int = items.count { tagsOf(it).isEmpty() }

    /** Etiquetas más usadas, en orden de frecuencia y luego del vocabulario. Vacío si no hay nada etiquetado. */
    fun <T> topCodes(items: List<T>, tagsOf: (T) -> Set<String>, kind: TagKind, limit: Int = 8): List<String> {
        val frequency = HashMap<String, Int>()
        items.forEach { item -> tagsOf(item).forEach { code -> if (TagVocabulary.kindOf(code) == kind) frequency[code] = (frequency[code] ?: 0) + 1 } }
        val order = TagVocabulary.codes(kind).withIndex().associate { it.value to it.index }
        return frequency.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { order[it.key] ?: Int.MAX_VALUE })
            .take(limit).map { it.key }
    }

    /** «Tranquila y Para dormir», «Alegre o Festiva», «Sin etiquetar». */
    fun describe(filter: TagFilter): String {
        if (filter.untagged) return "Sin etiquetar"
        val groups = TagVocabulary.sorted(filter.codes).groupBy { TagVocabulary.byCode(it)?.dimension }
        return groups.values.joinToString(" y ") { codes -> codes.joinToString(" o ") { TagVocabulary.headerLabel(it) } }
    }

    /** Línea secundaria de la cabecera: «9 de 110 · Tranquila y Para dormir». */
    fun headline(filter: TagFilter, matched: Int, total: Int): String =
        if (filter.isEmpty) "$total ${if (total == 1) "canción" else "canciones"}" else "$matched de $total · ${describe(filter)}"
}
