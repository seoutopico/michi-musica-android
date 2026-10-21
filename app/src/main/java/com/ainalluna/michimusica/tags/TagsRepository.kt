package com.ainalluna.michimusica.tags

import android.content.Context
import android.net.Uri
import android.util.AtomicFile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Estado de etiquetas en memoria con dos copias: privada (`files/tags-cache.json`, atómica, arranque inmediato)
 * y en la carpeta de música (`Michi Etiquetas/etiquetas.json`, viaja con los audios).
 * La copia privada se escribe siempre primero; un fallo al escribir en la carpeta se informa sin perder el estado.
 */
class TagsRepository private constructor(private val context: Context) {
    private val cache = AtomicFile(File(context.filesDir, "tags-cache.json"))
    private val mutable = MutableStateFlow(TagsState())
    val state = mutable.asStateFlow()
    val error = MutableStateFlow<String?>(null)
    /** Carpeta cuyas etiquetas están cargadas. `null` hasta la primera carga. */
    @Volatile var folder: Uri? = null; private set
    private val folderLock = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Carga para una carpeta: primero la copia privada, después la de la carpeta si existe y es más reciente. */
    suspend fun load(folderUri: Uri) = folderLock.withLock {
        withContext(Dispatchers.IO) {
            val cached = runCatching { readCache() }.getOrNull()
            if (folder != folderUri) {
                mutable.value = if (cached?.first == folderUri.toString()) cached.second else TagsState()
                folder = folderUri
            }
            val shared = runCatching { TagsStorage.load(context, folderUri)?.let(TagsJson::decode) }
            shared.onSuccess { fromFolder ->
                when {
                    fromFolder != null && fromFolder.updated >= mutable.value.updated -> { mutable.value = fromFolder; runCatching { writeCache(folderUri, fromFolder) } }
                    fromFolder == null && !mutable.value.isEmpty -> runCatching { TagsStorage.save(context, folderUri, TagsJson.encode(mutable.value)) } // restaurar desde la copia privada
                    fromFolder != null -> runCatching { TagsStorage.save(context, folderUri, TagsJson.encode(mutable.value)) } // la privada es más reciente: un guardado anterior no llegó a la carpeta
                }
                error.value = null
            }.onFailure {
                error.value = "No pude leer las etiquetas de la carpeta. Se usa la copia guardada en este dispositivo."
            }
        }
    }

    private fun readCache(): Pair<String, TagsState>? {
        if (!cache.baseFile.exists()) return null
        val text = cache.openRead().bufferedReader().use { it.readText() }
        val root = MiniJson.parse(text).asJsonObject() ?: return null
        val folder = root["carpeta"].asJsonString() ?: return null
        val payload = root["estado"].asJsonString() ?: return null
        return folder to TagsJson.decode(payload)
    }

    private fun writeCache(folderUri: Uri, value: TagsState) {
        val output = cache.startWrite()
        try {
            output.bufferedWriter().apply { write(MiniJson.write(mapOf("carpeta" to folderUri.toString(), "estado" to TagsJson.encode(value)))); flush() }
            cache.finishWrite(output)
        } catch (failure: Exception) { cache.failWrite(output); throw failure }
    }

    @Synchronized private fun update(transform: (TagsState) -> TagsState) {
        val target = folder ?: run { error.value = "Elige una carpeta de música antes de etiquetar."; return }
        val next = transform(mutable.value).copy(updated = System.currentTimeMillis())
        runCatching { writeCache(target, next) }
        mutable.value = next
        scope.launch {
            runCatching { TagsStorage.save(context, target, TagsJson.encode(next)) }
                .onSuccess { error.value = null }
                .onFailure { error.value = "Las etiquetas se guardaron en este dispositivo, pero no en la carpeta de música. Comprueba que Michi siga teniendo acceso." }
        }
    }

    fun dismissError() { error.value = null }

    // ---- Canciones ----
    fun entryFor(filename: String): TagEntry? = mutable.value.songs[tagKey(filename)]
    fun codesFor(filename: String): Set<String> = entryFor(filename)?.codes.orEmpty()

    fun setSongTags(filename: String, codes: Set<String>, origin: TagOrigin = TagOrigin.MANUAL, confirmed: Boolean = true) = update { old ->
        val key = tagKey(filename)
        val kind = if (codes.any { TagVocabulary.kindOf(it) == TagKind.PODCAST }) TagKind.PODCAST else TagKind.MUSIC
        val clean = TagVocabulary.sanitize(codes, kind)
        if (clean.isEmpty()) old.copy(songs = old.songs - key)
        else old.copy(songs = old.songs + (key to TagEntry(filename, clean, origin, confirmed, System.currentTimeMillis())))
    }

    /** Varias canciones de una vez (lote de la IA): una sola escritura. */
    fun setManySongTags(entries: Map<String, Set<String>>, origin: TagOrigin, confirmed: Boolean) = update { old ->
        val now = System.currentTimeMillis()
        val songs = old.songs.toMutableMap()
        entries.forEach { (filename, codes) ->
            val clean = TagVocabulary.validMusic(codes)
            if (clean.isNotEmpty()) songs[tagKey(filename)] = TagEntry(filename, clean, origin, confirmed, now)
        }
        old.copy(songs = songs)
    }

    fun confirm(filename: String) = update { old ->
        val key = tagKey(filename)
        val entry = old.songs[key] ?: return@update old
        old.copy(songs = old.songs + (key to entry.copy(confirmed = true, updated = System.currentTimeMillis())))
    }

    fun confirmAll() = update { old -> old.copy(songs = old.songs.mapValues { if (it.value.confirmed) it.value else it.value.copy(confirmed = true) }) }

    fun pendingSuggestions(): List<TagEntry> = mutable.value.songs.values.filterNot { it.confirmed }

    /** Retira todas las sugerencias sin confirmar (canciones y programas); lo confirmado y lo manual no cambia. */
    fun discardSuggestions() = update { old ->
        old.copy(songs = old.songs.filterValues { it.confirmed }, shows = old.shows.filterValues { it.confirmed })
    }

    // ---- Programas ----
    fun showEntry(url: String): TagEntry? = mutable.value.shows[url]
    fun showCodes(url: String): Set<String> = showEntry(url)?.codes.orEmpty()

    fun setShowTags(url: String, codes: Set<String>, origin: TagOrigin = TagOrigin.MANUAL, confirmed: Boolean = true) = update { old ->
        val clean = TagVocabulary.validPodcast(codes)
        if (clean.isEmpty()) old.copy(shows = old.shows - url)
        else old.copy(shows = old.shows + (url to TagEntry(url, clean, origin, confirmed, System.currentTimeMillis())))
    }

    // ---- Listas dinámicas ----
    fun addList(name: String, filter: TagFilter): DynamicList? {
        if (filter.isEmpty || name.isBlank()) return null
        val list = DynamicList("d-" + UUID.randomUUID().toString().take(8), name.trim().take(120), filter, System.currentTimeMillis())
        update { old -> if (old.lists.size >= TagsJson.MAX_LISTS) old else old.copy(lists = old.lists + list) }
        return list
    }

    fun renameList(id: String, name: String) = update { old ->
        if (name.isBlank()) old else old.copy(lists = old.lists.map { if (it.id == id) it.copy(name = name.trim().take(120)) else it })
    }

    fun removeList(id: String) = update { old -> old.copy(lists = old.lists.filterNot { it.id == id }) }

    fun list(id: String): DynamicList? = mutable.value.lists.firstOrNull { it.id == id }

    companion object {
        @Volatile private var instance: TagsRepository? = null
        fun get(context: Context): TagsRepository = instance ?: synchronized(this) {
            instance ?: TagsRepository(context.applicationContext).also { instance = it }
        }
    }
}
