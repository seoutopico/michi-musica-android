package com.ainalluna.michimusica.library

import android.net.Uri

/**
 * Borrado con «Deshacer» (B-039, D-019). Al borrar, las pistas se esconden al momento y el archivo se borra
 * de verdad cuando la barra se cierra o al salir de la app. Mientras tanto se puede devolver todo a su sitio.
 */
internal data class PendingDeletion(
    val token: Int, val folder: Uri,
    /** Pistas retiradas de la biblioteca, con el puesto que ocupaban, en orden ascendente. */
    val removed: List<IndexedValue<Song>>,
    /** Puestos que ocupaban en la cola del reproductor, en orden ascendente. */
    val queue: List<IndexedValue<QueuedSong>>,
    val podcast: Boolean,
)

/** Lo necesario para devolver una pista a la cola con el mismo origen que tenía. */
internal data class QueuedSong(val song: Song, val sourceName: String?, val playlistUri: String?)

/** Un borrado que Android rechazó: las pistas ya están otra vez en la lista. */
internal data class DeletionFailure(val token: Int, val songs: List<Song>, val message: String)

/** Tiempo que la barra ofrece «Deshacer» antes de borrar el archivo. */
internal const val UNDO_DELETION_MILLIS = 7_000L

/** Elementos que cumplen [match], con el puesto que ocupan, en orden ascendente. */
internal fun <T> removedWithIndices(list: List<T>, match: (T) -> Boolean): List<IndexedValue<T>> =
    list.withIndex().filter { match(it.value) }

/** Devuelve cada elemento a su puesto. Si la lista ha encogido entretanto, lo deja al final. */
internal fun <T> restoreRemoved(list: MutableList<T>, removed: List<IndexedValue<T>>) {
    removed.sortedBy { it.index }.forEach { list.add(it.index.coerceIn(0, list.size), it.value) }
}

/** Texto de la barra con «Deshacer». Un episodio se puede volver a descargar; por eso se habla de la descarga. */
internal fun deletionMessage(count: Int, podcast: Boolean): String = when {
    podcast -> if (count == 1) "Descarga borrada" else "$count descargas borradas"
    else -> if (count == 1) "Canción borrada" else "$count canciones borradas"
}

/** Texto de la barra cuando Android no deja borrar. */
internal fun deletionFailureMessage(songs: List<Song>, reason: Throwable?): String {
    val what = if (songs.size == 1) "No se pudo borrar «${songs.first().title.ifBlank { songs.first().filename }}»." else "No se pudieron borrar ${songs.size} archivos."
    val why = if (reason is SecurityException) "Android ha retirado el permiso. Vuelve a elegir la carpeta en Ajustes."
        else reason?.message ?: "Inténtalo de nuevo."
    return "$what $why"
}

/**
 * Un episodio descargado cuenta como escuchado si llegó al final o si está marcado como escuchado en su programa.
 * Es lo que borra «Borrar escuchados» y lo que la fila enseña como «Escuchado».
 */
internal fun episodeHeard(durationMs: Long, position: Long, listened: Boolean): Boolean =
    listened || (durationMs > 0 && position >= durationMs)
