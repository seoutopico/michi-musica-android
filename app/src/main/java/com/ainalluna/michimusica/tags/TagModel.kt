package com.ainalluna.michimusica.tags

import java.text.Normalizer

/** Quién puso la etiqueta. Una sugerencia de IA sin confirmar se muestra con borde discontinuo. */
enum class TagOrigin { MANUAL, AI }

/** Etiquetas de un audio o programa. `name` es el nombre de archivo o la URL del programa tal como se vio. */
data class TagEntry(
    val name: String,
    val codes: Set<String>,
    val origin: TagOrigin = TagOrigin.MANUAL,
    val confirmed: Boolean = true,
    val updated: Long = 0L,
)

/** Filtro: OR dentro de una dimensión, AND entre dimensiones. `untagged` muestra lo que no tiene ninguna etiqueta. */
data class TagFilter(val codes: Set<String> = emptySet(), val untagged: Boolean = false) {
    val isEmpty: Boolean get() = codes.isEmpty() && !untagged
}

/** Lista dinámica: una combinación de etiquetas con nombre. Sus canciones se calculan al abrirla. */
data class DynamicList(val id: String, val name: String, val filter: TagFilter, val created: Long = 0L)

/** Todo lo que guarda `Michi Etiquetas/etiquetas.json`. Las claves de `songs` y `shows` pasan por [tagKey]. */
data class TagsState(
    val songs: Map<String, TagEntry> = emptyMap(),
    val shows: Map<String, TagEntry> = emptyMap(),
    val lists: List<DynamicList> = emptyList(),
    val updated: Long = 0L,
) {
    val isEmpty: Boolean get() = songs.isEmpty() && shows.isEmpty() && lists.isEmpty()
}

/** Misma comparación que las listas Markdown: Unicode NFC y minúsculas, para que el archivo sobreviva a renombrados de mayúsculas. */
fun tagKey(name: String): String = Normalizer.normalize(name, Normalizer.Form.NFC).lowercase().trim()
