package com.ainalluna.michimusica.lists

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
import com.ainalluna.michimusica.R
import com.ainalluna.michimusica.library.Song
import com.ainalluna.michimusica.searchable
import com.ainalluna.michimusica.ui.HomeIcon
import com.ainalluna.michimusica.ui.SongArtwork

/**
 * Editor de una lista propia: nombre, canciones en orden con subir/bajar/quitar, y un buscador para añadir.
 * Las entradas que ya no están en la carpeta se conservan como «no disponible» para no perderlas al guardar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistEditorSheet(
    initialName: String, initialEntries: List<String>, library: List<Song>,
    saving: Boolean, error: String?,
    onSave: (String, List<String>) -> Unit, onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var name by remember { mutableStateOf(initialName) }
    var entries by remember { mutableStateOf(initialEntries) }
    var adding by remember { mutableStateOf(initialEntries.isEmpty()) }
    var query by remember { mutableStateOf("") }
    val byFilename = remember(library) { library.associateBy { it.filename.lowercase() } }
    val present = remember(entries) { entries.map { it.lowercase() }.toSet() }
    val wanted = searchable(query)
    val candidates = remember(library, wanted, present) {
        library.filter { it.filename.lowercase() !in present && (wanted.isBlank() || searchable("${it.title} ${it.artist} ${it.album} ${it.filename}").contains(wanted)) }.take(40)
    }
    ModalBottomSheet(onDismissRequest = { if (!saving) onDismiss() }, containerColor = colors.surface, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.92f).padding(horizontal = 24.dp).padding(bottom = 16.dp)) {
            Text(if (initialName.isBlank()) "Nueva lista" else "Editar lista", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 26.sp)
            OutlinedTextField(name, { name = it.take(PlaylistDocument.MAX_NAME) }, Modifier.fillMaxWidth().padding(top = 10.dp), singleLine = true, enabled = !saving,
                label = { Text("Nombre") }, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done))
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${entries.size} ${if (entries.size == 1) "canción" else "canciones"}", Modifier.weight(1f), color = colors.onSurfaceVariant, fontSize = 14.sp)
                TextButton({ adding = !adding }, enabled = !saving) {
                    HomeIcon(if (adding) R.drawable.ic_home_close else R.drawable.ic_lists_add, null)
                    Text(if (adding) "Cerrar buscador" else "Añadir canciones", Modifier.padding(start = 6.dp))
                }
            }
            if (adding) TextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true, enabled = !saving,
                placeholder = { Text("Buscar en tu música") }, leadingIcon = { HomeIcon(R.drawable.ic_home_search, null) }, shape = RoundedCornerShape(16.dp),
                trailingIcon = if (query.isNotEmpty()) { { IconButton({ query = "" }) { HomeIcon(R.drawable.ic_home_close, "Borrar búsqueda") } } } else null,
                colors = TextFieldDefaults.colors(focusedContainerColor = colors.surfaceContainerHigh, unfocusedContainerColor = colors.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent))
            LazyColumn(Modifier.weight(1f).padding(top = 6.dp)) {
                if (adding) {
                    if (candidates.isEmpty()) item { Text(if (library.isEmpty()) "Tu biblioteca está vacía." else "No hay más coincidencias.", Modifier.padding(vertical = 12.dp), color = colors.onSurfaceVariant) }
                    items(candidates, key = { "add:${it.id}" }) { song ->
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                            SongArtwork(song, Modifier.size(40.dp), 0)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(song.title, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(song.artist.ifBlank { song.filename }, fontSize = 13.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            TextButton({ entries = entries + song.filename }, enabled = !saving) { Text("Añadir") }
                        }
                    }
                    item { HorizontalDivider(Modifier.padding(vertical = 8.dp), color = colors.outline.copy(alpha = .3f)) }
                }
                if (entries.isEmpty()) item { Text("Aún no hay canciones. Usa Añadir canciones.", Modifier.padding(vertical = 12.dp), color = colors.onSurfaceVariant) }
                itemsIndexed(entries, key = { index, entry -> "$index:$entry" }) { index, entry ->
                    val song = byFilename[entry.lowercase()]
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${index + 1}", Modifier.width(28.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
                        Column(Modifier.weight(1f).padding(end = 4.dp)) {
                            Text(song?.title ?: entry, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(song?.artist?.ifBlank { song.filename } ?: "No disponible en la carpeta", fontSize = 13.sp,
                                color = if (song == null) colors.error else colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton({ entries = PlaylistDocument.move(entries, index, -1) }, enabled = !saving && index > 0) { Text("▲", fontSize = 14.sp) }
                        IconButton({ entries = PlaylistDocument.move(entries, index, +1) }, enabled = !saving && index < entries.lastIndex) { Text("▼", fontSize = 14.sp) }
                        IconButton({ entries = entries.filterIndexed { i, _ -> i != index } }, enabled = !saving) { HomeIcon(R.drawable.ic_home_close, "Quitar ${song?.title ?: entry}", tint = colors.onSurfaceVariant) }
                    }
                }
            }
            if (error != null) Text(error, Modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error, fontSize = 13.sp)
            if (saving) LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 6.dp))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onDismiss, enabled = !saving) { Text("Cancelar") }
                Button({ onSave(name, entries) }, enabled = !saving && entries.isNotEmpty() && name.isNotBlank()) { Text("Guardar") }
            }
        }
    }
}

/** Elegir a qué lista propia añadir una canción, o crear una nueva con ella. Las importadas no se modifican. */
@Composable
fun AddToListDialog(song: Song, lists: List<Pair<String, String>>, onPick: (String) -> Unit, onNew: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Añadir a lista") }, text = {
        Column {
            Text(song.title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (lists.isEmpty()) Text("Aún no tienes listas propias. Las listas importadas no se modifican; puedes crear una nueva con esta canción.",
                Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
            else LazyColumn(Modifier.heightIn(max = 320.dp).padding(top = 8.dp)) {
                items(lists, key = { it.first }) { (id, name) ->
                    TextButton({ onPick(id) }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(name, Modifier.fillMaxWidth(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }, confirmButton = { TextButton(onNew) { HomeIcon(R.drawable.ic_lists_add, null); Text("Nueva lista", Modifier.padding(start = 6.dp)) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancelar") } })
}
