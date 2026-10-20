package com.ainalluna.michimusica.lists

import com.ainalluna.michimusica.security.readBoundedText

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * Carpeta `Michi Listas` dentro de la carpeta autorizada. Solo se escriben documentos `.md` creados por Michi;
 * las listas importadas desde otros sitios se leen pero no se modifican.
 */
internal object PlaylistStorage {
    const val DIRECTORY = "Michi Listas"
    const val MAX_CHARS = 300_000

    private fun folder(context: Context, rootUri: Uri, create: Boolean): DocumentFile? {
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: error("No puedo abrir la carpeta de música.")
        return root.findFile(DIRECTORY)?.takeIf { it.isDirectory } ?: if (create) root.createDirectory(DIRECTORY) ?: error("No puedo crear la carpeta $DIRECTORY.") else null
    }

    /** Documentos `.md` de la carpeta de listas, para saber cuáles son editables y qué nombres existen. */
    fun documents(context: Context, rootUri: Uri): List<DocumentFile> =
        folder(context, rootUri, create = false)?.listFiles().orEmpty().filter { it.isFile && it.name.orEmpty().endsWith(PlaylistDocument.EXTENSION, ignoreCase = true) }

    fun read(context: Context, uri: Uri): String =
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readBoundedText(MAX_CHARS) } ?: error("No puedo abrir esa lista.")

    /** Crea `<nombre>.md` con un nombre único y exacto, y devuelve su URI. */
    fun create(context: Context, rootUri: Uri, name: String, markdown: String): Pair<Uri, String> {
        val folder = folder(context, rootUri, create = true)!!
        val existing = folder.listFiles().mapNotNull { it.name }
        val unique = PlaylistDocument.uniqueName(name, existing)
        val fileName = unique + PlaylistDocument.EXTENSION
        val created = folder.createFile("text/markdown", fileName) ?: error("No puedo crear la lista en $DIRECTORY.")
        if (created.name != fileName && !(created.renameTo(fileName) && created.name == fileName)) {
            created.delete()
            val retry = folder.createFile("application/octet-stream", fileName) ?: error("No puedo crear la lista en $DIRECTORY.")
            if (retry.name != fileName && !(retry.renameTo(fileName) && retry.name == fileName)) { retry.delete(); error("Android cambió el nombre de la lista y no se pudo corregir.") }
            write(context, retry.uri, markdown)
            return retry.uri to unique
        }
        write(context, created.uri, markdown)
        return created.uri to unique
    }

    fun write(context: Context, uri: Uri, markdown: String) {
        require(markdown.length <= MAX_CHARS) { "La lista es demasiado larga." }
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { it.write(markdown) } ?: error("No puedo guardar la lista.")
    }

    /** Renombra el documento; devuelve la URI resultante (puede cambiar) o la misma si el proveedor no renombra. */
    fun rename(context: Context, rootUri: Uri, uri: Uri, name: String): Uri {
        val document = DocumentFile.fromSingleUri(context, uri) ?: return uri
        val existing = documents(context, rootUri).mapNotNull { it.name }.filterNot { it.equals(document.name, ignoreCase = true) }
        val fileName = PlaylistDocument.uniqueName(name, existing) + PlaylistDocument.EXTENSION
        if (document.name == fileName) return uri
        return if (document.renameTo(fileName)) document.uri else uri
    }
}
