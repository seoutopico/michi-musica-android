package com.ainalluna.michimusica.lists

import com.ainalluna.michimusica.library.MarkdownPlaylist

/**
 * Listas escritas por Michi en `Michi Listas/<nombre>.md`, con el mismo formato que ya importa [MarkdownPlaylist]:
 * un título y una viñeta por canción con el nombre de archivo. Así una lista hecha en la app se abre también en Windows.
 */
object PlaylistDocument {
    const val MAX_NAME = 80
    const val EXTENSION = ".md"

    fun render(title: String, filenames: List<String>): String = buildString {
        append("# ").append(title.trim().ifBlank { "Lista" }).append("\n\n")
        filenames.forEach { append("- `").append(encodeEntry(it)).append("`\n") }
    }

    /** El importador descodifica cada entrada como URL; se protegen los dos caracteres que cambiarían el nombre. */
    private fun encodeEntry(filename: String): String = filename.replace("%", "%25").replace("+", "%2B").replace("`", "%60")

    /** Entradas de un documento, en orden: las resueltas contra la biblioteca y después las que ya no están. */
    fun entries(markdown: String, libraryFilenames: List<String>): PlaylistEntries {
        val result = MarkdownPlaylist.resolveFilenames(markdown, libraryFilenames)
        return PlaylistEntries(result.title, result.filenames, result.missing)
    }

    /** Nombre de archivo seguro para la lista, sin extensión: sin caracteres prohibidos, espacios compactados y acotado. */
    fun safeListName(name: String): String = name.trim()
        .replace(Regex("""[\\/:*?"<>|]"""), "_")
        .replace(Regex("\\s+"), " ")
        .take(MAX_NAME).trim()
        .ifBlank { "Lista" }

    /** «Nombre», «Nombre (2)», «Nombre (3)»… hasta no chocar con los existentes (sin distinguir mayúsculas). */
    fun uniqueName(base: String, existing: Collection<String>): String {
        val taken = existing.map { it.removeSuffix(EXTENSION).lowercase() }.toSet()
        val clean = safeListName(base)
        if (clean.lowercase() !in taken) return clean
        var n = 2
        while (true) {
            val suffix = " ($n)"
            val candidate = clean.take(MAX_NAME - suffix.length).trimEnd() + suffix
            if (candidate.lowercase() !in taken) return candidate
            n++
        }
    }

    /** Mueve un elemento una posición; fuera de rango devuelve la lista igual. */
    fun <T> move(items: List<T>, from: Int, delta: Int): List<T> {
        val to = from + delta
        if (from !in items.indices || to !in items.indices) return items
        return items.toMutableList().apply { add(to, removeAt(from)) }
    }
}

data class PlaylistEntries(val title: String, val filenames: List<String>, val missing: List<String>) {
    val all: List<String> get() = filenames + missing
}
