package com.ainalluna.michimusica.tags

import com.ainalluna.michimusica.security.readBoundedText

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile

/**
 * `Michi Etiquetas/etiquetas.json` dentro de la carpeta autorizada, como `Michi Letras`.
 * Escritura en dos pasos: temporal verificado y renombrado; si el proveedor no renombra, escritura directa.
 * Nunca toca los audios ni sus metadatos.
 */
internal object TagsStorage {
    const val DIRECTORY = "Michi Etiquetas"
    const val FILE = "etiquetas.json"
    private const val TEMP = "etiquetas.nuevo.json"
    const val MAX_CHARS = 2_000_000

    /** Texto del archivo o `null` si aún no existe. Lanza si la carpeta no se puede leer. */
    fun load(context: Context, rootUri: Uri): String? {
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: error("No puedo abrir la carpeta de música.")
        val folder = root.findFile(DIRECTORY)?.takeIf { it.isDirectory } ?: return null
        val file = folder.findFile(FILE)?.takeIf { it.isFile }
            ?: folder.findFile(TEMP)?.takeIf { it.isFile }?.also { it.renameTo(FILE) } // escritura interrumpida: recuperar el temporal
            ?: return null
        return read(context, file.uri)
    }

    private fun read(context: Context, uri: Uri): String? =
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readBoundedText(MAX_CHARS) }

    fun save(context: Context, rootUri: Uri, json: String) {
        require(json.isNotBlank() && json.length <= MAX_CHARS) { "El archivo de etiquetas no es válido." }
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: error("No puedo abrir la carpeta de música.")
        val folder = root.findFile(DIRECTORY)?.takeIf { it.isDirectory } ?: root.createDirectory(DIRECTORY)
            ?: error("No puedo crear la carpeta $DIRECTORY.")
        folder.findFile(TEMP)?.delete()
        val temp = createNamed(folder, TEMP)
        write(context, temp.uri, json)
        val check = read(context, temp.uri)
        if (check != json) { temp.delete(); error("La copia de etiquetas no se escribió completa.") }
        val current = folder.findFile(FILE)
        current?.delete()
        if (!temp.renameTo(FILE) || folder.findFile(FILE) == null) {
            // Algunos proveedores no renombran: escribir directamente el definitivo y retirar el temporal.
            val target = folder.findFile(FILE) ?: createNamed(folder, FILE)
            write(context, target.uri, json)
            temp.delete()
        }
    }

    /** Crea el archivo y garantiza su nombre exacto; Android puede añadir una extensión según el tipo (MMA-045). */
    private fun createNamed(folder: DocumentFile, name: String): DocumentFile {
        val created = folder.createFile("application/json", name) ?: error("No puedo crear $name en $DIRECTORY.")
        if (created.name == name) return created
        if (created.renameTo(name) && created.name == name) return created
        created.delete()
        val retry = folder.createFile("application/octet-stream", name) ?: error("No puedo crear $name en $DIRECTORY.")
        if (retry.name != name && !(retry.renameTo(name) && retry.name == name)) { retry.delete(); error("Android cambió el nombre de $name y no se pudo corregir.") }
        return retry
    }

    private fun write(context: Context, uri: Uri, json: String) {
        context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use { it.write(json) }
            ?: error("No puedo escribir el archivo de etiquetas.")
    }
}
