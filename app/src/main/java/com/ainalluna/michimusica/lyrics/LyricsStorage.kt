package com.ainalluna.michimusica.lyrics

import com.ainalluna.michimusica.security.readBoundedText

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class StoredLyrics(val content: String, val synced: Boolean)

object LyricsStorage {
    private const val DIRECTORY = "Michi Letras"

    suspend fun load(context: Context, rootUri: Uri, audioFilename: String): StoredLyrics? = withContext(Dispatchers.IO) {
        val folder = DocumentFile.fromTreeUri(context, rootUri)?.findFile(DIRECTORY) ?: return@withContext null
        val stem = safeStem(audioFilename)
        listOf(true, false).firstNotNullOfOrNull { synced ->
            folder.findFile(lyricsFileName(stem, synced))?.uri?.let { uri -> read(context, uri)?.let { StoredLyrics(it, synced) } }
        } ?: recoverLegacySynced(context, folder, stem)
    }

    private fun read(context: Context, uri: Uri): String? {
        val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readBoundedText(300_000) }
        return content?.takeIf { it.length <= 300_000 }
    }

    /**
     * Letras sincronizadas guardadas por versiones anteriores con el nombre torcido («X.lrc.txt», «X.lrc (n).txt»).
     * Se recupera la más reciente renombrándola a «X.lrc»; solo si el renombrado funciona se retiran las copias
     * anteriores, que la persona ya había sustituido al volver a guardar.
     */
    private fun recoverLegacySynced(context: Context, folder: DocumentFile, stem: String): StoredLyrics? {
        val legacy = folder.listFiles().filter { it.isFile && isLegacySyncedLyricsName(stem, it.name.orEmpty()) }
            .sortedByDescending { it.lastModified() }
        val newest = legacy.firstOrNull() ?: return null
        val content = read(context, newest.uri) ?: return null
        if (newest.renameTo(lyricsFileName(stem, synced = true))) legacy.drop(1).forEach { it.delete() }
        return StoredLyrics(content, synced = true)
    }

    suspend fun save(context: Context, rootUri: Uri, audioFilename: String, content: String, synced: Boolean) =
        withContext(Dispatchers.IO) {
            require(content.isNotBlank() && content.length <= 300_000) { "La letra no es válida." }
            val root = DocumentFile.fromTreeUri(context, rootUri) ?: error("No puedo abrir la carpeta de música.")
            val folder = root.findFile(DIRECTORY) ?: root.createDirectory(DIRECTORY)
                ?: error("No puedo crear la carpeta Michi Letras.")
            val stem = safeStem(audioFilename)
            val name = lyricsFileName(stem, synced)
            val obsolete = lyricsFileName(stem, !synced)
            val target = folder.findFile(name)
                ?: folder.createFile(lyricsMimeType(synced), name)
                ?: error("No puedo crear el archivo de letra.")
            if (target.name != name && !target.renameTo(name)) {
                target.delete()
                error("Android cambió el nombre del archivo de letra y no se pudo corregir.")
            }
            context.contentResolver.openOutputStream(target.uri, "wt")?.bufferedWriter()?.use { it.write(content) }
                ?: error("No puedo guardar la letra.")
            folder.listFiles().filter { it.isFile && it.name != name && (it.name == obsolete || isLegacySyncedLyricsName(stem, it.name.orEmpty())) }
                .forEach { require(it.delete()) { "No se pudo retirar la versión anterior de la letra." } }
        }

    suspend fun remove(context: Context, rootUri: Uri, audioFilename: String) = withContext(Dispatchers.IO) {
        val root = DocumentFile.fromTreeUri(context, rootUri) ?: error("No puedo abrir la carpeta de música.")
        require(root.canRead()) { "No puedo leer la carpeta de música." }
        val folder = root.findFile(DIRECTORY) ?: return@withContext
        val stem = safeStem(audioFilename)
        folder.findFile(lyricsFileName(stem, synced = true))?.let { require(it.delete()) { "No se pudo quitar la letra sincronizada." } }
        folder.findFile(lyricsFileName(stem, synced = false))?.let { require(it.delete()) { "No se pudo quitar la letra." } }
        folder.listFiles().filter { it.isFile && isLegacySyncedLyricsName(stem, it.name.orEmpty()) }
            .forEach { require(it.delete()) { "No se pudo quitar una versión anterior de la letra." } }
        if (folder.listFiles().isEmpty()) folder.delete()
    }

    internal fun safeStem(filename: String): String = filename.substringBeforeLast('.', filename)
        .replace(Regex("""[\\/:*?\"<>|]"""), "_")
        .take(120)
        .ifBlank { "cancion" }
}
