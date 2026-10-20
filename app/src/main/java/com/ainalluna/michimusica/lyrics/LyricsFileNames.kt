package com.ainalluna.michimusica.lyrics

/** Nombre de archivo con el que se guarda la letra de un audio dentro de «Michi Letras». */
internal fun lyricsFileName(stem: String, synced: Boolean): String = if (synced) "$stem.lrc" else "$stem.txt"

/**
 * Tipo MIME declarado al crear el archivo. Declarar «X.lrc» como texto plano hacía que el proveedor de
 * almacenamiento de Android añadiera «.txt» (y «(n)» en guardados posteriores), de modo que la letra se
 * escribía pero nunca se volvía a encontrar (MMA-045). El tipo genérico obliga a respetar el nombre pedido.
 */
internal fun lyricsMimeType(synced: Boolean): String = if (synced) "application/octet-stream" else "text/plain"

/** Nombres que produjo el fallo anterior para una letra sincronizada: «X.lrc.txt» o «X.lrc (n).txt». */
internal fun isLegacySyncedLyricsName(stem: String, name: String): Boolean =
    name == "$stem.lrc.txt" || Regex("""^${Regex.escape(stem)}\.lrc \(\d+\)\.txt$""").matches(name)
