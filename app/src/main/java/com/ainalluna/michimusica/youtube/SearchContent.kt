package com.ainalluna.michimusica.youtube

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ainalluna.michimusica.R
import com.ainalluna.michimusica.podcasts.EpisodeAction
import com.ainalluna.michimusica.podcasts.EpisodeActionButton
import com.ainalluna.michimusica.ui.HomeCat
import com.ainalluna.michimusica.ui.HomeIcon
import kotlinx.coroutines.launch

/**
 * Buscar (B-037, D-018): el campo va fijo arriba y nunca dentro de la lista; debajo, las búsquedas recientes
 * o los resultados en filas compactas. La pantalla real y las previews comparten esta composición.
 */
@Composable
fun SearchContent(state: SearchUiState, hasFolder: Boolean, onQuery: (String) -> Unit,
                  onSearch: () -> Unit, onPreview: (YouTubeResult) -> Unit,
                  onDownload: (YouTubeResult) -> Unit, onChooseFolder: () -> Unit,
                  videoPlayer: (@Composable () -> Unit)? = null,
                  onPlayDownloaded: (YouTubeResult) -> Unit = {}, playbackReady: Boolean = true,
                  onRecent: (String) -> Unit = {}, onForgetRecent: (String) -> Unit = {}, onClearRecents: () -> Unit = {}) {
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val saving = state.downloadingId != null
    // Mientras se guarda un audio la búsqueda está bloqueada (B-038): se explica en vez de no responder.
    var waitNotice by remember { mutableStateOf(false) }
    LaunchedEffect(saving) { if (!saving) waitNotice = false }
    LaunchedEffect(state.submitted, state.searching) { list.scrollToItem(0) }
    val submit = { focus.clearFocus(); if (saving) waitNotice = true else onSearch() }
    val showRecents = !state.searching && state.searchError == null && (state.submitted == null || (state.query.isBlank() && !saving))
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 2.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            // Mismo sitio y mismo gesto que en Biblioteca: el gato lleva arriba. Con texto muy aumentado deja su sitio al campo.
            if (LocalDensity.current.fontScale <= 1.15f) Box(Modifier.size(48.dp).clip(CircleShape)
                .clickable(role = Role.Button, onClickLabel = "Volver arriba", onClick = { scope.launch { list.animateScrollToItem(0) } })
                .semantics { contentDescription = "Michi Música" }, contentAlignment = Alignment.Center) {
                HomeCat(Modifier.size(26.dp))
            } else Spacer(Modifier.width(8.dp))
            SearchField(state.query, onQuery, submit, Modifier.weight(1f))
        }
        if (waitNotice && saving) Text("Se está guardando un audio. Podrás buscar cuando termine.",
            Modifier.padding(start = 24.dp, end = 24.dp, bottom = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp, lineHeight = 18.sp, color = colors.primary)
        Box(Modifier.fillMaxWidth().height(2.dp)) { if (state.searching) LinearProgressIndicator(Modifier.fillMaxSize()) }
        videoPlayer?.invoke()
        LazyColumn(Modifier.fillMaxWidth().weight(1f), state = list, contentPadding = PaddingValues(bottom = 16.dp)) {
            if (!hasFolder) item(key = "folder") {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Elige dónde guardar tu música", Modifier.weight(1f), fontSize = 14.sp, color = colors.onSurfaceVariant)
                    TextButton(onChooseFolder) { Text("Elegir carpeta") }
                }
            }
            when {
                state.searching -> item(key = "loading") {
                    Text("Buscando en YouTube…", Modifier.padding(horizontal = 16.dp, vertical = 18.dp).semantics { liveRegion = LiveRegionMode.Polite },
                        fontSize = 15.sp, color = colors.onSurfaceVariant)
                }
                state.searchError != null -> item(key = "error") {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text("No se pudo buscar", color = colors.error, fontWeight = FontWeight.Medium, fontSize = 18.sp)
                        Text(state.searchError, Modifier.padding(top = 6.dp), fontSize = 14.sp, lineHeight = 20.sp, color = colors.onSurfaceVariant)
                        TextButton(submit, enabled = !state.busy && state.query.isNotBlank(), contentPadding = PaddingValues(horizontal = 0.dp)) { Text("Volver a intentar") }
                    }
                }
                showRecents -> {
                    val recents = matchingRecents(state.recents, state.query)
                    if (state.recents.isEmpty()) item(key = "welcome") {
                        Column(Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 64.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            HomeCat(Modifier.size(56.dp).alpha(.7f))
                            Text("Busca una canción o pega un enlace de YouTube.", Modifier.padding(top = 14.dp), fontSize = 15.sp, lineHeight = 22.sp,
                                color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
                        }
                    } else {
                        if (recents.isNotEmpty()) item(key = "recents-heading") {
                            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Recientes", Modifier.weight(1f).semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                TextButton(onClearRecents) { Text("Borrar") }
                            }
                        }
                        items(recents, key = { "recent:$it" }) { query ->
                            Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).clickable(role = Role.Button, onClickLabel = "Buscar", onClick = { focus.clearFocus(); onRecent(query) })
                                .padding(start = 18.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                HomeIcon(R.drawable.ic_search_history, null, Modifier.size(22.dp), tint = colors.onSurfaceVariant)
                                Text(query, Modifier.weight(1f).padding(horizontal = 16.dp), fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                IconButton({ onForgetRecent(query) }) { HomeIcon(R.drawable.ic_home_close, "Quitar $query de recientes", Modifier.size(20.dp), tint = colors.onSurfaceVariant) }
                            }
                        }
                        item(key = "recents-tip") {
                            Text("También puedes pegar el enlace de un vídeo.", Modifier.padding(horizontal = 18.dp, vertical = 14.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
                        }
                    }
                }
                state.results.isEmpty() -> item(key = "empty") {
                    Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp).semantics { liveRegion = LiveRegionMode.Polite }) {
                        Text("Sin resultados", fontWeight = FontWeight.Medium, fontSize = 18.sp)
                        Text("Prueba con el título y el artista, o pega el enlace de un vídeo.", Modifier.padding(top = 6.dp), fontSize = 14.sp, lineHeight = 20.sp, color = colors.onSurfaceVariant)
                    }
                }
                else -> items(state.results, key = YouTubeResult::id) { result ->
                    SearchResultRow(result, state, hasFolder, { focus.clearFocus(); onPreview(result) }, { focus.clearFocus(); onDownload(result) },
                        { focus.clearFocus(); onPlayDownloaded(result) }, playbackReady)
                }
            }
        }
    }
}

/** Campo de una línea con forma de píldora. Dice dónde busca y se lanza con la tecla Buscar del teclado: no hay botón aparte. */
@Composable
private fun SearchField(query: String, onQuery: (String) -> Unit, onSubmit: () -> Unit, modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    BasicTextField(query, onQuery, modifier.semantics { contentDescription = "Buscar en YouTube" }, singleLine = true,
        textStyle = TextStyle(color = colors.onSurface, fontSize = 16.sp), cursorBrush = SolidColor(colors.primary),
        // Sin autocorrección: el teclado insertaba espacios dentro de los enlaces escritos a mano (MMA-052).
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search, autoCorrectEnabled = false), keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
        decorationBox = { field ->
            Row(Modifier.heightIn(min = 48.dp).background(colors.surfaceContainerHigh, RoundedCornerShape(50)).padding(start = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                HomeIcon(R.drawable.ic_home_search, null, tint = colors.onSurfaceVariant)
                Box(Modifier.weight(1f).padding(horizontal = 10.dp), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) Text("Buscar en YouTube", fontSize = 16.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    field()
                }
                if (query.isNotEmpty()) IconButton({ onQuery("") }) { HomeIcon(R.drawable.ic_home_close, "Borrar búsqueda", tint = colors.onSurfaceVariant) }
                // Logo de YouTube sin texto, con sus colores propios (sin tinte del tema). Petición de Aina, 20 de octubre.
                else HomeIcon(R.drawable.ic_search_youtube, "YouTube", Modifier.padding(end = 14.dp).size(28.dp), tint = Color.Unspecified)
            }
        })
}

/**
 * Fila de resultado de 72 dp: tocarla abre el vídeo y el botón redondo guarda el MP3 o lo reproduce si ya está guardado.
 * El estado ocupa la línea del canal para que la fila no crezca; solo un error añade una línea.
 */
@Composable
private fun SearchResultRow(result: YouTubeResult, state: SearchUiState, hasFolder: Boolean, onPreview: () -> Unit, onDownload: () -> Unit,
                            onPlayDownloaded: () -> Unit, playbackReady: Boolean) {
    val colors = MaterialTheme.colorScheme
    val active = state.previewId == result.id
    val downloading = state.downloadingId == result.id
    val saved = result.id in state.savedIds
    val error = state.rowError?.takeIf { it.first == result.id }?.second
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).clickable(enabled = !state.busy && !active, role = Role.Button, onClickLabel = "Ver vídeo", onClick = onPreview)
        .padding(start = 16.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(96.dp).height(54.dp)) {
            SearchThumbnail(result, Modifier.fillMaxSize())
            if (result.durationSeconds > 0) Text(youtubeTime(result.durationSeconds),
                Modifier.align(Alignment.BottomEnd).padding(4.dp).background(Color.Black.copy(alpha = .8f), RoundedCornerShape(4.dp)).padding(horizontal = 4.dp, vertical = 1.dp),
                fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
            Text(result.title, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                color = if (active) colors.primary else colors.onSurface)
            Text(when {
                downloading -> if (state.progress < 100) "Guardando · ${state.progress} %" else "Preparando el MP3…"
                active -> "Viendo ahora · ${result.channel}"
                saved -> "En tu biblioteca · ${result.channel}"
                else -> result.channel
            }, Modifier.padding(top = 2.dp).semantics { if (downloading || saved) liveRegion = LiveRegionMode.Polite }, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = if (downloading || active) colors.primary else colors.onSurfaceVariant)
            if (error != null) Text(error, Modifier.padding(top = 2.dp).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 12.sp, lineHeight = 16.sp, color = colors.error)
        }
        when {
            // Guardar no se puede cancelar: el aro enseña el avance y no es un botón.
            downloading -> Box(Modifier.size(56.dp).clearAndSetSemantics { contentDescription = "Guardando ${result.title}" }, contentAlignment = Alignment.Center) {
                if (state.progress < 100) {
                    CircularProgressIndicator(progress = { state.progress / 100f }, modifier = Modifier.size(40.dp), strokeWidth = 2.dp, trackColor = colors.outline.copy(alpha = .4f))
                    Text("${state.progress}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.primary)
                } else CircularProgressIndicator(Modifier.size(40.dp), strokeWidth = 2.dp)
            }
            saved -> EpisodeActionButton(EpisodeAction.PLAY, null, hasFolder && playbackReady, "Reproducir ${result.title}", onPlayDownloaded)
            else -> EpisodeActionButton(if (error != null) EpisodeAction.RETRY else EpisodeAction.DOWNLOAD, null, hasFolder && !state.busy, "Guardar MP3 de ${result.title}", onDownload)
        }
    }
}

private fun youtubeTime(seconds: Long) = "%d:%02d".format(seconds / 60, seconds % 60)
