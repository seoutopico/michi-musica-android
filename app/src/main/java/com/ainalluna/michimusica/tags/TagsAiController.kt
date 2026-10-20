package com.ainalluna.michimusica.tags

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import com.ainalluna.michimusica.library.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Resultado de «Pedir a la IA»: nombre, descripción y canciones ya resueltas contra la biblioteca. */
data class PlaylistSuggestion(val name: String, val line: String, val songs: List<Song>)

/**
 * Orquesta las llamadas a la IA desde la interfaz: clave, modelo, etiquetado en lote (cancelable, guarda tras cada lote
 * como sugerencia sin confirmar), sugerencia para una canción o un programa, y listas por petición.
 * Nunca trabaja en segundo plano: si la actividad muere, se detiene y lo guardado hasta entonces permanece.
 */
@Stable
class TagsAiController internal constructor(context: Context, private val tags: TagsRepository, private val scope: CoroutineScope) {
    private val keys = ApiKeyStore(context)
    var hasKey by mutableStateOf(keys.hasKey()); private set
    var maskedKey by mutableStateOf(keys.load()?.let(ApiKeyStore::masked) ?: ""); private set
    var model by mutableStateOf(keys.model); private set
    var keyError by mutableStateOf<String?>(null); private set

    var running by mutableStateOf(false); private set
    var progress by mutableStateOf(""); private set
    var batchError by mutableStateOf<String?>(null); private set
    var lastBatchSummary by mutableStateOf<String?>(null); private set

    /** Nombre de archivo o URL de programa cuya sugerencia individual está en curso. */
    var suggestingFor by mutableStateOf<String?>(null); private set
    var suggestError by mutableStateOf<String?>(null); private set

    private var job: Job? = null
    private val unrecognised = mutableSetOf<String>()

    fun saveKey(raw: String): Boolean {
        return try {
            keys.save(raw); hasKey = true; maskedKey = ApiKeyStore.masked(raw.trim()); keyError = null; true
        } catch (failure: IllegalArgumentException) { keyError = failure.message; false }
    }

    fun clearKey() { cancel(); keys.clear(); hasKey = false; maskedKey = ""; keyError = null; batchError = null; suggestError = null }

    fun saveModel(raw: String): Boolean {
        if (!ApiKeyStore.validModel(raw)) { keyError = "El nombre del modelo solo puede llevar letras, números, puntos y guiones."; return false }
        keys.model = raw.trim(); model = keys.model; keyError = null; return true
    }

    fun resetModel() { keys.model = ""; model = keys.model }

    fun dismissErrors() { batchError = null; suggestError = null; keyError = null; lastBatchSummary = null }

    private fun key(): String = keys.load() ?: throw IllegalArgumentException("No se pudo leer la clave guardada. Vuelve a introducirla en Ajustes › Etiquetas e IA.")

    /** Canciones sin etiqueta que aún no se han intentado en esta sesión. */
    fun pendingFor(songs: List<Song>, tagsOf: (Song) -> Set<String>): List<Song> = songs.filter { tagsOf(it).isEmpty() && it.filename !in unrecognised }

    /** Etiqueta en lotes de [TagSuggester.BATCH]; cada lote se guarda al llegar como sugerencia sin confirmar. */
    fun tagNew(songs: List<Song>) {
        if (running || songs.isEmpty()) return
        running = true; batchError = null; lastBatchSummary = null
        val batches = TagSuggester.batches(songs)
        job = scope.launch {
            var done = 0; var tagged = 0
            try {
                val apiKey = key()
                batches.forEachIndexed { index, batch ->
                    progress = "Lote ${index + 1} de ${batches.size} · $done de ${songs.size} canciones"
                    val lines = batch.mapIndexed { i, song -> TagSuggester.trackLine(i + 1, song.title, song.artist, song.album, song.filename) }
                    val content = OpenAiChat.complete(apiKey, model, TagSuggester.systemPrompt(TagKind.MUSIC), lines.joinToString("\n"),
                        TagSuggester.schemaName(TagKind.MUSIC), TagSuggester.schema(TagKind.MUSIC), TagSuggester.maxTokens(batch.size))
                    val parsed = TagSuggester.parse(content, batch.size, TagKind.MUSIC)
                    val entries = parsed.mapKeys { (n, _) -> batch[n - 1].filename }
                    batch.forEachIndexed { i, song -> if (!parsed.containsKey(i + 1)) unrecognised.add(song.filename) }
                    if (entries.isNotEmpty()) tags.setManySongTags(entries, TagOrigin.AI, confirmed = false)
                    done += batch.size; tagged += entries.size
                }
                lastBatchSummary = "Sugerencias para $tagged de ${songs.size} canciones. Revísalas antes de darlas por buenas." +
                    if (tagged < songs.size) " ${songs.size - tagged} no se reconocieron: puedes etiquetarlas a mano." else ""
            } catch (cancel: CancellationException) {
                lastBatchSummary = if (tagged > 0) "Cancelado. Se guardaron sugerencias para $tagged canciones." else "Cancelado."
                throw cancel
            } catch (failure: Exception) {
                batchError = (failure as? IllegalArgumentException)?.message ?: OpenAiChat.networkMessage(failure)
                if (tagged > 0) lastBatchSummary = "Se guardaron sugerencias para $tagged canciones antes del error."
            } finally { running = false; progress = "" }
        }
    }

    fun cancel() { job?.cancel(); job = null }

    /** Sugerencia para una sola canción (música o podcast ya descargado). Se guarda sin confirmar y la hoja la muestra discontinua. */
    fun suggestSong(song: Song, kind: TagKind) {
        if (suggestingFor != null) return
        suggestingFor = song.filename; suggestError = null
        scope.launch {
            try {
                val line = TagSuggester.trackLine(1, song.title, song.artist, song.album, song.filename)
                val content = OpenAiChat.complete(key(), model, TagSuggester.systemPrompt(kind), line, TagSuggester.schemaName(kind), TagSuggester.schema(kind), TagSuggester.maxTokens(1))
                val codes = TagSuggester.parse(content, 1, kind)[1].orEmpty()
                if (codes.isEmpty()) suggestError = "La IA no reconoce esta canción. Puedes etiquetarla a mano."
                else tags.setSongTags(song.filename, codes, TagOrigin.AI, confirmed = false)
            } catch (cancel: CancellationException) { throw cancel }
            catch (failure: Exception) { suggestError = (failure as? IllegalArgumentException)?.message ?: OpenAiChat.networkMessage(failure) }
            finally { suggestingFor = null }
        }
    }

    fun suggestShow(url: String, title: String, author: String, description: String) {
        if (suggestingFor != null) return
        suggestingFor = url; suggestError = null
        scope.launch {
            try {
                val line = TagSuggester.showLine(1, title, author, description)
                val content = OpenAiChat.complete(key(), model, TagSuggester.systemPrompt(TagKind.PODCAST), line, TagSuggester.schemaName(TagKind.PODCAST), TagSuggester.schema(TagKind.PODCAST), TagSuggester.maxTokens(1))
                val codes = TagSuggester.parse(content, 1, TagKind.PODCAST)[1].orEmpty()
                if (codes.isEmpty()) suggestError = "La IA no reconoce este programa. Puedes etiquetarlo a mano."
                else tags.setShowTags(url, codes, TagOrigin.AI, confirmed = false)
            } catch (cancel: CancellationException) { throw cancel }
            catch (failure: Exception) { suggestError = (failure as? IllegalArgumentException)?.message ?: OpenAiChat.networkMessage(failure) }
            finally { suggestingFor = null }
        }
    }

    /** Lista por petición. Lanza [IllegalArgumentException] con mensaje para la persona. */
    suspend fun suggestPlaylist(request: String, catalog: List<Pair<Song, Set<String>>>): PlaylistSuggestion {
        require(request.isNotBlank()) { "Escribe qué lista quieres." }
        require(catalog.isNotEmpty()) { "Tu biblioteca está vacía." }
        // Si hay más canciones que el límite, se envían primero las etiquetadas: son las que mejor puede elegir el modelo.
        val limited = catalog.sortedByDescending { it.second.size }.take(PlaylistSuggester.MAX_CATALOG)
        val lines = limited.mapIndexed { i, (song, codes) -> PlaylistSuggester.catalogLine(i + 1, song.title, song.artist, song.filename, codes) }
        val content = OpenAiChat.complete(key(), model, PlaylistSuggester.systemPrompt(), PlaylistSuggester.userPrompt(request, lines),
            PlaylistSuggester.SCHEMA_NAME, PlaylistSuggester.schema(), PlaylistSuggester.MAX_TOKENS)
        val parsed = PlaylistSuggester.parse(content, limited.size)
        return PlaylistSuggestion(parsed.name, parsed.line, parsed.tracks.map { limited[it - 1].first })
    }
}

@Composable
fun rememberTagsAiController(tags: TagsRepository): TagsAiController {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    return remember { TagsAiController(context, tags, scope) }
}
