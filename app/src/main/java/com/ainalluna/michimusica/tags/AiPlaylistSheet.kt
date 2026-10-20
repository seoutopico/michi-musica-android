package com.ainalluna.michimusica.tags

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ainalluna.michimusica.library.Song
import kotlinx.coroutines.CancellationException

/**
 * «Pedir a la IA» una lista: petición en lenguaje natural con ejemplos tocables, espera, y vista previa con casillas
 * antes de guardar. Nada se guarda sin pulsar Guardar lista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPlaylistSheet(
    controller: TagsAiController, catalog: List<Pair<Song, Set<String>>>,
    onSave: (String, List<Song>) -> Unit, onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var request by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<PlaylistSuggestion?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var name by remember { mutableStateOf("") }
    var excluded by remember { mutableStateOf(setOf<String>()) }
    val examples = listOf("Para una cena tranquila", "Fiesta de los 90", "Para concentrarme trabajando", "Empieza suave y acaba arriba")
    LaunchedEffect(submitted) {
        val text = submitted ?: return@LaunchedEffect
        error = null; result = null
        try {
            val suggestion = controller.suggestPlaylist(text, catalog)
            result = suggestion; name = suggestion.name; excluded = emptySet()
        } catch (cancel: CancellationException) { throw cancel }
        catch (failure: Exception) { error = (failure as? IllegalArgumentException)?.message ?: OpenAiChat.networkMessage(failure) }
        finally { submitted = null }
    }
    val loading = submitted != null
    ModalBottomSheet(onDismissRequest = { if (!loading) onDismiss() }, containerColor = colors.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.92f).padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text("Pedir a la IA", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 26.sp)
            Text("Describe la lista que quieres. La IA solo elige entre tus ${catalog.size} canciones; verás el resultado antes de guardarlo.",
                Modifier.padding(top = 6.dp), color = colors.onSurfaceVariant, fontSize = 14.sp)
            OutlinedTextField(request, { request = it.take(PlaylistSuggester.MAX_PROMPT) }, Modifier.fillMaxWidth().padding(top = 12.dp), enabled = !loading,
                label = { Text("¿Qué lista quieres?") }, maxLines = 3, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
            FlowRow(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                examples.forEach { example -> TagChip(example, selected = request == example, enabled = !loading, onClick = { request = example }) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (loading) { CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp); Text("Pensando la lista…", Modifier.padding(start = 10.dp).weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp) }
                else Spacer(Modifier.weight(1f))
                Button({ submitted = request }, enabled = !loading && request.isNotBlank() && catalog.isNotEmpty()) { Text(if (result == null) "Crear" else "Probar otra vez") }
            }
            error?.let { Text(it, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error, fontSize = 13.sp) }
            result?.let { suggestion ->
                OutlinedTextField(name, { name = it.take(80) }, Modifier.fillMaxWidth().padding(top = 12.dp), singleLine = true, label = { Text("Nombre de la lista") })
                if (suggestion.line.isNotBlank()) Text(suggestion.line, Modifier.padding(top = 6.dp), color = colors.onSurfaceVariant, fontSize = 13.sp)
                val kept = suggestion.songs.count { it.id !in excluded }
                Text("$kept ${if (kept == 1) "canción" else "canciones"} · desmarca las que no encajen", Modifier.padding(top = 8.dp), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                LazyColumn(Modifier.weight(1f).padding(top = 4.dp)) {
                    items(suggestion.songs, key = Song::id) { song ->
                        val checked = song.id !in excluded
                        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked, { excluded = if (checked) excluded + song.id else excluded - song.id })
                            Column(Modifier.weight(1f)) {
                                Text(song.title, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist.ifBlank { song.filename }, fontSize = 13.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            if (result == null) Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onDismiss, enabled = !loading) { Text("Cancelar") }
                result?.let { suggestion ->
                    Button({ onSave(name.ifBlank { suggestion.name }, suggestion.songs.filter { it.id !in excluded }) },
                        enabled = !loading && suggestion.songs.any { it.id !in excluded }) { Text("Guardar lista") }
                }
            }
        }
    }
}
