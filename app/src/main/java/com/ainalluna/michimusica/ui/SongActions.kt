package com.ainalluna.michimusica.ui

/** Etiquetas de las acciones de una pista, compartidas por Biblioteca y Ahora suena para que se llamen igual en toda la app. */
/** Un episodio se puede volver a descargar: lo que se borra es su descarga (B-039). */
internal fun deleteActionLabel(podcast: Boolean): String = if (podcast) "Borrar descarga" else "Borrar canción"

internal fun classifyActionLabel(podcast: Boolean): String = if (podcast) "Marcar como música" else "Marcar como podcast"

internal const val TAGS_ACTION_LABEL = "Etiquetas…"
internal const val SIMILAR_ACTION_LABEL = "Parecidas a esta"
internal const val ADD_TO_LIST_ACTION_LABEL = "Añadir a lista…"

/**
 * Orden del menú (MMA-046): primero lo que organiza (Etiquetas, Parecidas, Añadir a lista), después la acción
 * reversible de clasificación y la destructiva siempre la última. Vacío si no hay acciones disponibles.
 */
internal fun songActionLabels(
    podcast: Boolean, canClassify: Boolean, canDelete: Boolean,
    canTags: Boolean = false, canSimilar: Boolean = false, canAddToList: Boolean = false,
): List<String> = buildList {
    if (canTags) add(TAGS_ACTION_LABEL)
    if (canSimilar) add(SIMILAR_ACTION_LABEL)
    if (canAddToList) add(ADD_TO_LIST_ACTION_LABEL)
    if (canClassify) add(classifyActionLabel(podcast))
    if (canDelete) add(deleteActionLabel(podcast))
}

/** Ahora suena se cierra solo cuando la pista que mostraba deja de existir (por ejemplo, borrada desde su menú). */
internal fun closeNowPlayingAfterSongVanished(hadSong: Boolean, hasSong: Boolean): Boolean = hadSong && !hasSong
