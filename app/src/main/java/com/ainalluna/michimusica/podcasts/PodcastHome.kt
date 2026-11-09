package com.ainalluna.michimusica.podcasts

import android.Manifest
import android.os.Build
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.activity.compose.LocalActivity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.ainalluna.michimusica.R
import com.ainalluna.michimusica.formatTime
import com.ainalluna.michimusica.searchable
import com.ainalluna.michimusica.tags.TagChip
import com.ainalluna.michimusica.tags.TagDimension
import com.ainalluna.michimusica.tags.TagVocabulary
import com.ainalluna.michimusica.ui.HomeIcon
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.delay
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

enum class PodcastTab(val label: String) { FOLLOWING("Siguiendo"), NEWS("Novedades"), DOWNLOADED("Descargados") }

/**
 * Filtro de la lista única de episodios (MMA-054). «Sin escuchar» son los descargados que aún no se han escuchado, es decir,
 * lo que se puede oír ahora mismo (aclaración de Aina, 21 de octubre). «Descargados» no es un filtro: cambia a la lista de audios descargados.
 */
enum class PodcastFilter(val label: String) { NEW("Nuevos"), UNHEARD("Sin escuchar"), HEARD("Escuchados"), ALL("Todos") }

/** Episodios que muestra la lista única, de todos los programas o del seleccionado, por fecha descendente (MMA-054). */
internal fun podcastEntries(shows: List<PodcastShow>, filter: PodcastFilter, query: String, now: Long,
                            downloaded: (PodcastShow, PodcastEpisode) -> Boolean = { _, _ -> false }): List<Pair<PodcastShow, PodcastEpisode>> {
    val wanted = searchable(query)
    return shows.flatMap { s -> s.episodes.map { s to it } }
        .filter { (s, e) -> when (filter) {
            PodcastFilter.NEW -> e.isRecent(now) && e.id !in s.listened
            PodcastFilter.UNHEARD -> e.id !in s.listened && downloaded(s, e)
            PodcastFilter.HEARD -> e.id in s.listened
            PodcastFilter.ALL -> true
        } }
        .filter { (s, e) -> wanted.isBlank() || searchable("${s.title} ${e.title}").contains(wanted) }
        .sortedByDescending { it.second.published }
}

/** Texto para una lista vacía según el filtro; `null` cuando el vacío se debe a la búsqueda. */
internal fun podcastEmptyMessage(filter: PodcastFilter, query: String): Pair<String, String>? = if (query.isNotBlank()) null else when (filter) {
    PodcastFilter.NEW -> "No hay episodios nuevos en los últimos 3 días." to "Toca Todos para ver los anteriores."
    PodcastFilter.UNHEARD -> "No tienes episodios descargados pendientes de escuchar." to "Descarga alguno desde Todos o Nuevos."
    PodcastFilter.HEARD -> "Todavía no has marcado ningún episodio como escuchado." to "Hazlo desde el detalle de cada episodio."
    PodcastFilter.ALL -> "No hay episodios en este programa." to "Prueba a actualizar desde el menú."
}

@Stable
class PodcastNavigation {
    var tab by mutableStateOf(PodcastTab.FOLLOWING)
    /** Filtro de la lista única (MMA-054); el aviso de novedades abre con NEW. */
    var filter by mutableStateOf(PodcastFilter.ALL)
    var showUrl by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    /** Tema (código T) por el que se filtra Siguiendo; `null` = todos (MMA-046). */
    var topic by mutableStateOf<String?>(null)
    var add by mutableStateOf(false)
    var settings by mutableStateOf(false)
    var remove by mutableStateOf<PodcastShow?>(null)
    var detail by mutableStateOf<Pair<PodcastShow, PodcastEpisode>?>(null)
}

@Composable
fun rememberPodcastNavigation(): PodcastNavigation {
    val activity = LocalActivity.current
    val fromNotice = activity?.intent?.getBooleanExtra("podcast_news", false) == true
    var tab by rememberSaveable { mutableStateOf(PodcastTab.FOLLOWING) }
    var filter by rememberSaveable { mutableStateOf(if (fromNotice) PodcastFilter.NEW else PodcastFilter.ALL) }
    var url by rememberSaveable { mutableStateOf<String?>(null) }
    val nav = remember { PodcastNavigation().apply { this.tab = tab; this.filter = filter; showUrl = url } }
    SideEffect { tab = nav.tab; filter = nav.filter; url = nav.showUrl }
    return nav
}

@Composable
fun PodcastHeader(nav: PodcastNavigation, state: PodcastState, refreshing: Boolean, ready: Boolean, error: String,
                  onRefresh: () -> Unit, onDismissError: () -> Unit, onSeen: (String?) -> Unit = {}, now: Long = System.currentTimeMillis(),
                  folder: Uri? = null) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.padding(horizontal = 8.dp)) {
        // Propuesta del 21 de octubre (MMA-054): los programas son portadas y las antiguas pestañas pasan a ser filtros de una sola lista.
        if (nav.showUrl == null) {
            var menu by remember { mutableStateOf(false) }
            val hasNews = state.shows.any { s -> s.episodes.any { it.isUnseenRecent(now) } }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Tus programas", Modifier.weight(1f).semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Box {
                    IconButton({ menu = true }, enabled = ready) { HomeIcon(R.drawable.ic_lyrics_more_vert, "Opciones de podcasts") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Actualizar") }, onClick = { menu = false; onRefresh() }, enabled = !refreshing && state.shows.isNotEmpty())
                        DropdownMenuItem(text = { Text("Marcar novedades como vistas") }, onClick = { menu = false; onSeen(null) }, enabled = hasNews)
                        DropdownMenuItem(text = { Text("Ajustes de podcasts") }, onClick = { menu = false; nav.settings = true })
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 4.dp, bottom = 10.dp)) {
                item(key = "add") {
                    Column(Modifier.width(72.dp).clickable(enabled = ready, role = Role.Button, onClick = { nav.add = true }), horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.size(72.dp).background(colors.surfaceContainerHigh, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                            HomeIcon(R.drawable.ic_lists_add, null, Modifier.size(30.dp), tint = colors.primary)
                        }
                        Text("Añadir", Modifier.padding(top = 5.dp), fontSize = 11.sp, color = colors.primary, textAlign = TextAlign.Center)
                    }
                }
                items(podcastsByLatest(state.shows, now), key = { it.url }) { show ->
                    PodcastTile(show, show.episodes.count { it.isUnseenRecent(now) }) { nav.showUrl = show.url; nav.query = "" }
                }
            }
            val newCount = state.shows.sumOf { s -> s.episodes.count { it.isRecent(now) && it.id !in s.listened } }
            // Descargados pendientes de escuchar, en la carpeta actual (Aina pidió el recuento también aquí).
            val pendingCount = state.shows.sumOf { s -> s.episodes.count { e -> e.id !in s.listened &&
                state.downloads.any { d -> d.showUrl == s.url && d.episodeId == e.id && d.status == "done" && (folder == null || d.folder == folder.toString()) } } }
            val inList = nav.tab != PodcastTab.DOWNLOADED
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                TagChip(PodcastFilter.ALL.label, inList && nav.filter == PodcastFilter.ALL, role = Role.Tab,
                    onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.ALL })
                TagChip(PodcastFilter.NEW.label, inList && nav.filter == PodcastFilter.NEW, count = newCount.takeIf { it > 0 }, role = Role.Tab,
                    onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.NEW })
                TagChip(PodcastFilter.UNHEARD.label, inList && nav.filter == PodcastFilter.UNHEARD, count = pendingCount.takeIf { it > 0 }, role = Role.Tab,
                    onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.UNHEARD })
                TagChip("Descargados", nav.tab == PodcastTab.DOWNLOADED, role = Role.Tab, onClick = { nav.tab = PodcastTab.DOWNLOADED; nav.query = "" })
            }
        }
        if (!ready || refreshing) {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(vertical = 6.dp))
            Text(if (!ready) "Leyendo tus podcasts…" else "Comprobando episodios…", color = colors.onSurfaceVariant,
                fontSize = 13.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        }
        if (error.isNotBlank()) {
            Text(error, color = colors.error, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            TextButton(onDismissError) { Text("Entendido") }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** Portada de un programa con el número de episodios nuevos (MMA-054). */
@Composable
private fun PodcastTile(show: PodcastShow, newCount: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.width(72.dp).clickable(role = Role.Button, onClickLabel = "Ver episodios de ${show.title}", onClick = onClick)
        .semantics { if (newCount > 0) stateDescription = "$newCount ${if (newCount == 1) "episodio nuevo" else "episodios nuevos"}" },
        horizontalAlignment = Alignment.CenterHorizontally) {
        Box {
            PodcastArtwork(show.image, Modifier.size(72.dp))
            if (newCount > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).background(colors.primary, CircleShape)
                .padding(horizontal = 7.dp, vertical = 2.dp)) {
                Text("$newCount", color = colors.onPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
        Text(show.title, Modifier.padding(top = 5.dp), fontSize = 11.sp, color = colors.onSurfaceVariant, maxLines = 1,
            overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
    }
}

private fun dateLabel(time: Long): String = if (time > 0) DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(time)) else "Fecha no indicada"

@Composable
fun rememberPodcastTime(state: PodcastState): Long {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    return produceState(System.currentTimeMillis(), state, lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                value = now
                val nextExpiry = state.shows.flatMap { it.episodes }.filter { it.isRecent(now) }
                    .minOfOrNull { PODCAST_NEWS_WINDOW_MS - (now - it.published) + 1 } ?: 60000L
                delay(nextExpiry.coerceIn(1, 60000))
            }
        }
    }.value
}

fun LazyListScope.podcastTransfers(state: PodcastState, progress: Map<String, Int>, folder: Uri,
                                  onRetry: (PodcastDownload) -> Unit, onCancel: (String) -> Unit) {
    val transfers = state.downloads.filter { it.folder == folder.toString() && it.status in listOf("queued", "downloading", "error") }
    items(transfers, key = { "transfer:${it.key}" }) { entry ->
        Column(Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
            Text(entry.title, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(entry.author, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            if (entry.status == "downloading") {
                val percent = progress[entry.key]
                if (percent != null && percent >= 0) LinearProgressIndicator(progress = { percent / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                else LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            if (entry.error.isNotBlank()) Text(entry.error, color = MaterialTheme.colorScheme.error, fontSize = 13.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (entry.status == "error") TextButton({ onRetry(entry) }) { Text("Reintentar") }
                else { Text(if (entry.status == "queued") "En cola" else "Descargando…", fontSize = 13.sp); TextButton({ onCancel(entry.key) }) { Text("Cancelar") } }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = .25f))
        }
    }
}

fun LazyListScope.podcastItems(nav: PodcastNavigation, state: PodcastState, progress: Map<String, Int>, folder: Uri,
                              onDownload: (PodcastShow, PodcastEpisode) -> Unit, onCancel: (String) -> Unit, onSeen: (String?) -> Unit,
                              now: Long = System.currentTimeMillis(),
                              showTags: (PodcastShow) -> Set<String> = { emptySet() }, onEditShowTags: ((PodcastShow) -> Unit)? = null,
                              onPlayDownloaded: ((String) -> Unit)? = null, playbackReady: Boolean = true) {
    val selected = state.shows.firstOrNull { it.url == nav.showUrl }
    val filter = if (nav.tab == PodcastTab.NEWS) PodcastFilter.NEW else nav.filter
    val isDownloaded: (PodcastShow, PodcastEpisode) -> Boolean = { s, e ->
        state.downloads.any { it.showUrl == s.url && it.episodeId == e.id && it.folder == folder.toString() && it.status == "done" }
    }
    // Etiquetas por programa (MMA-046): los episodios las heredan, así etiquetar un podcast cuesta lo mismo que una canción.
    val topicCounts = state.shows.flatMap { show -> showTags(show).filter { TagVocabulary.byCode(it)?.dimension == TagDimension.TOPIC } }.groupingBy { it }.eachCount()
    val activeTopic = nav.topic?.takeIf { it in topicCounts }
    fun tagLine(show: PodcastShow): String? = TagVocabulary.sorted(showTags(show)).takeIf { it.isNotEmpty() }?.joinToString(" · ") { TagVocabulary.label(it) }
    item(key = "podcast-title") {
        val colors = MaterialTheme.colorScheme
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (selected != null) {
                // Página de programa (MMA-054): cabecera breve, avisos plegados y menú ⋮ con las acciones del programa.
                var menu by remember(selected.url) { mutableStateOf(false) }
                var expanded by remember(selected.url) { mutableStateOf(false) }
                val listenedCount = selected.episodes.count { it.id in selected.listened }
                val newCount = selected.episodes.count { it.isRecent(now) && it.id !in selected.listened }
                val pendingCount = selected.episodes.count { it.id !in selected.listened && isDownloaded(selected, it) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ nav.showUrl = null; nav.query = "" }, contentPadding = PaddingValues(end = 12.dp)) {
                        HomeIcon(R.drawable.ic_lyrics_arrow_back, null); Text("Podcasts", Modifier.padding(start = 8.dp))
                    }
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton({ menu = true }) { HomeIcon(R.drawable.ic_lyrics_more_vert, "Opciones de ${selected.title}", tint = colors.onSurfaceVariant) }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            if (onEditShowTags != null) DropdownMenuItem(text = { Text("Etiquetas…") }, onClick = { menu = false; onEditShowTags(selected) })
                            val topic = showTags(selected).firstOrNull { TagVocabulary.byCode(it)?.dimension == TagDimension.TOPIC }
                            if (topic != null && (topicCounts[topic] ?: 0) > 1) DropdownMenuItem(text = { Text("Programas parecidos") }, onClick = { menu = false; nav.showUrl = null; nav.query = ""; nav.topic = topic })
                            if (selected.episodes.any { it.isUnseenRecent(now) }) DropdownMenuItem(text = { Text("Marcar novedades como vistas") }, onClick = { menu = false; onSeen(selected.url) })
                            DropdownMenuItem(text = { Text("Dejar de seguir", color = colors.error) }, onClick = { menu = false; nav.remove = selected })
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    PodcastArtwork(selected.image, Modifier.size(96.dp))
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(selected.title, Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 20.sp, lineHeight = 26.sp,
                            fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(selected.author.ifBlank { null },
                            if (YouTubePodcasts.isYouTube(selected.url)) "${selected.episodes.size} publicaciones" else "${selected.episodes.size} episodios",
                            listenedCount.takeIf { it > 0 }?.let { "$it ${if (it == 1) "escuchado" else "escuchados"}" }).joinToString(" · "),
                            Modifier.padding(top = 4.dp), color = colors.onSurfaceVariant, fontSize = 13.sp)
                    }
                }
                if (selected.error.isNotBlank()) Text(selected.error, color = colors.error, modifier = Modifier.padding(top = 8.dp))
                val notes = listOfNotNull(
                    "Comprobado el ${dateLabel(selected.checked)}.".takeIf { selected.checked > 0 },
                    "YouTube comparte los vídeos recientes del canal, sin Shorts ni clips verticales. Se descarga el audio del vídeo público, que puede ser un extracto del programa original.".takeIf { YouTubePodcasts.isYouTube(selected.url) },
                    "Michi consulta la descarga pública de iVoox y comprueba el audio antes de guardarlo. Algunos episodios pueden no estar disponibles completos.".takeIf { java.net.URI(selected.url).host.orEmpty().endsWith("ivoox.com") },
                )
                if (notes.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Bottom) {
                    Text(notes.joinToString(" "), Modifier.weight(1f), color = colors.onSurfaceVariant, fontSize = 13.sp,
                        maxLines = if (expanded) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis)
                    if (notes.size > 1 || notes.first().length > 60) TextButton({ expanded = !expanded }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(if (expanded) "menos" else "más") }
                }
                tagLine(selected)?.let { Text(it, color = colors.primary, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) }
                Row(Modifier.fillMaxWidth().padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TagChip(PodcastFilter.ALL.label, filter == PodcastFilter.ALL, role = Role.Tab, onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.ALL })
                    TagChip(PodcastFilter.NEW.label, filter == PodcastFilter.NEW, count = newCount.takeIf { it > 0 }, role = Role.Tab, onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.NEW })
                    TagChip(PodcastFilter.UNHEARD.label, filter == PodcastFilter.UNHEARD, count = pendingCount.takeIf { it > 0 }, role = Role.Tab, onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.UNHEARD })
                    TagChip(PodcastFilter.HEARD.label, filter == PodcastFilter.HEARD, count = listenedCount.takeIf { it > 0 }, role = Role.Tab, onClick = { nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.HEARD })
                }
            }
            if (state.shows.isNotEmpty()) TextField(nav.query, { nav.query = it }, Modifier.fillMaxWidth().padding(top = 10.dp),
                placeholder = { Text(if (selected != null) "Buscar en ${selected.title}" else "Buscar episodio", maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true,
                leadingIcon = { HomeIcon(R.drawable.ic_home_search, null) }, shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(focusedContainerColor = colors.surfaceContainerHigh,
                    unfocusedContainerColor = colors.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent),
                trailingIcon = if (nav.query.isNotEmpty()) { { IconButton({ nav.query = "" }) { HomeIcon(R.drawable.ic_home_close, "Borrar búsqueda") } } } else null)
            if (selected == null && topicCounts.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 6.dp).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Tema", color = colors.onSurfaceVariant, fontSize = 12.sp, modifier = Modifier.padding(end = 4.dp))
                TagVocabulary.sorted(topicCounts.keys).forEach { code ->
                    TagChip(TagVocabulary.label(code), activeTopic == code, count = if (activeTopic == code) null else topicCounts[code],
                        onClick = { nav.topic = if (activeTopic == code) null else code })
                }
            }
        }
    }
    if (state.shows.isEmpty()) item(key = "podcast-empty") {
        Column(Modifier.padding(horizontal = 8.dp, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Sigue tus podcasts favoritos", style = MaterialTheme.typography.titleLarge)
            Text("Escribe el nombre de un programa o pega su enlace. Seguirlo no descarga sus audios.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextButton({ nav.add = true }) { Text("Añadir podcast") }
        }
    }
    val shows = selected?.let { listOf(it) } ?: state.shows.filter { activeTopic == null || activeTopic in showTags(it) }
    val entries = podcastEntries(shows, filter, nav.query, now, isDownloaded)
    if (entries.isEmpty() && state.shows.isNotEmpty()) item(key = "podcast-none") {
        val message = podcastEmptyMessage(filter, nav.query)
        if (message != null) Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message.first)
            Text(message.second, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (filter != PodcastFilter.ALL) TextButton({ nav.filter = PodcastFilter.ALL }) { Text("Ver todos") }
        } else EmptyFilter { nav.query = ""; nav.topic = null }
    }
    items(entries, key = { "episode:${it.first.url}:${it.second.id}" }) { (show, episode) ->
        val download = state.downloads.firstOrNull { it.showUrl == show.url && it.episodeId == episode.id && it.folder == folder.toString() }
        PodcastEpisodeRow(show, episode.copy(isNew = episode.isUnseenRecent(now)), download, download?.let { progress[it.key] },
            listened = episode.id in show.listened, showName = selected == null,
            onDetails = { nav.detail = show to episode },
            onDownload = { onDownload(show, episode) }, onCancel = { download?.let { onCancel(it.key) } },
            onDownloaded = { download?.uri?.let { onPlayDownloaded?.invoke(it) } },
            playbackReady = playbackReady && onPlayDownloaded != null && !download?.uri.isNullOrBlank())
    }
}

@Composable
private fun EmptyFilter(clear: () -> Unit) {
    Column(Modifier.padding(8.dp)) { Text("No hay coincidencias."); TextButton(clear) { Text("Borrar búsqueda") } }
}

@Composable
private fun PodcastEpisodeRow(show: PodcastShow, episode: PodcastEpisode, download: PodcastDownload?, progress: Int?,
                              onDetails: () -> Unit, onDownload: () -> Unit, onCancel: () -> Unit, onDownloaded: () -> Unit,
                              listened: Boolean = false, showName: Boolean = true, playbackReady: Boolean = true) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp)) {
        Row(Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Detalles de ${episode.title}", onClick = onDetails), verticalAlignment = Alignment.CenterVertically) {
            PodcastArtwork(episode.image.ifBlank { show.image }, Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                if (showName) Text(show.title, fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(episode.title, fontSize = 15.sp, lineHeight = 21.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = if (showName) 3.dp else 0.dp),
                    color = if (listened) colors.onSurfaceVariant else colors.onSurface)
            }
        }
        // Escuchado se muestra en la línea de datos, con el mismo peso que Nuevo; el título pasa a color secundario (MMA-047).
        Text(listOfNotNull(if (listened) "Escuchado" else if (episode.isNew) "Nuevo" else null, dateLabel(episode.published), if (episode.duration > 0) formatTime(episode.duration) else null).joinToString(" · "),
            fontSize = 12.sp, color = if (episode.isNew && !listened) colors.primary else colors.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        if (download?.status == "downloading") {
            if (progress != null && progress >= 0) LinearProgressIndicator(progress = { progress / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp))
            else LinearProgressIndicator(Modifier.fillMaxWidth().padding(top = 10.dp))
        }
        if (download?.status == "music") Text("Guardado en Música", fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        if (download?.error?.isNotBlank() == true) Text(download.error, fontSize = 13.sp, color = colors.error, modifier = Modifier.padding(top = 8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            when (download?.status) {
                "done", "music" -> TextButton(onDownloaded, enabled = playbackReady) { HomeIcon(R.drawable.ic_home_play_arrow, null); Text("Reproducir", Modifier.padding(start = 8.dp)) }
                "unavailable" -> TextButton(onDownload) { Text("Reintentar") }
                "queued", "downloading" -> {
                    Text(if (download.status == "queued") "En cola" else if (progress != null && progress >= 0) "$progress %" else "Descargando…", fontSize = 13.sp, color = colors.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterVertically))
                    TextButton(onCancel) { Text("Cancelar") }
                }
                else -> TextButton(onDownload) { HomeIcon(R.drawable.ic_search_download, null); Text(if (download?.status == "error") "Reintentar" else "Descargar", Modifier.padding(start = 8.dp)) }
            }
        }
        HorizontalDivider(color = colors.outline.copy(alpha = .25f))
    }
}

@Composable
fun PodcastDialogs(nav: PodcastNavigation, controller: PodcastController, state: PodcastState, folder: Uri) {
    BackHandler(nav.showUrl != null) { nav.showUrl = null; nav.query = "" }
    var url by rememberSaveable { mutableStateOf("") }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        controller.settings(state.automatic, granted)
    }
    // Añadir podcast por nombre o por enlace normal (MMA-047): el directorio público de Apple devuelve el RSS sin cuenta ni clave.
    val followed = { nav.add = false; url = ""; nav.tab = PodcastTab.FOLLOWING; nav.showUrl = null; nav.query = ""; controller.clearResults() }
    val closeAdd = { if (!controller.adding) { nav.add = false; controller.clearAddError(); controller.clearResults() } }
    val submit = { if (url.isNotBlank() && !controller.adding) controller.lookup(url, followed) }
    if (nav.add) AlertDialog(onDismissRequest = closeAdd,
        title = { Text("Añadir podcast") }, text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Escribe el nombre del programa o pega su enlace (iVoox, Apple Podcasts, RSS o canal de YouTube). Seguirlo no descarga sus audios. Solo contenido gratuito; sin cuentas ni pagos.")
                OutlinedTextField(url, { url = it; controller.clearAddError() }, label = { Text("Nombre del programa o enlace") },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text, autoCorrectEnabled = false, imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submit() }),
                    enabled = !controller.adding, maxLines = 4, isError = controller.addError.isNotBlank())
                if (controller.adding) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (controller.addError.isNotBlank()) Text(controller.addError, color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                if (controller.results.isNotEmpty()) {
                    Text("Programas encontrados para «${controller.searchedFor}». Toca uno para seguirlo.", fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    controller.results.forEach { match ->
                        val already = state.shows.any { it.url.equals(match.feedUrl, ignoreCase = true) }
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
                            .clickable(enabled = !already && !controller.adding, role = Role.Button, onClickLabel = "Seguir ${match.title}") { controller.follow(match.feedUrl, followed) }
                            .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            PodcastArtwork(match.image, Modifier.size(48.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(match.title, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                val detail = listOfNotNull(match.author.ifBlank { null }, match.episodes.takeIf { it > 0 }?.let { if (it == 1) "1 episodio" else "$it episodios" })
                                if (detail.isNotEmpty()) Text(detail.joinToString(" · "), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Text(if (already) "Siguiendo" else "Seguir", fontSize = 14.sp,
                                color = if (already) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }, confirmButton = { TextButton({ submit() }, enabled = url.isNotBlank() && !controller.adding) {
            Text(if (controller.adding) "Comprobando…" else if (PodcastDirectory.looksLikeLink(url)) "Seguir" else "Buscar") } },
        dismissButton = { TextButton(closeAdd, enabled = !controller.adding) { Text("Cancelar") } })
    nav.remove?.let { show -> AlertDialog(onDismissRequest = { nav.remove = null }, title = { Text("Dejar de seguir") },
        text = { Text("Dejarás de recibir novedades de ${show.title}. Los episodios descargados y sus posiciones se conservan.") },
        confirmButton = { TextButton({ controller.unfollow(show.url); nav.remove = null; nav.showUrl = null }) { Text("Dejar de seguir") } },
        dismissButton = { TextButton({ nav.remove = null }) { Text("Cancelar") } }) }
    nav.detail?.let { (show, episode) -> AlertDialog(onDismissRequest = { nav.detail = null }, title = { Text(episode.title) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(show.title, color = MaterialTheme.colorScheme.primary)
            Text(dateLabel(episode.published), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(episode.description.ifBlank { "Este episodio no tiene descripción." })
        } }, confirmButton = { TextButton({ nav.detail = null }) { Text("Cerrar") } },
        dismissButton = {
            val listened = state.shows.firstOrNull { it.url == show.url }?.listened?.contains(episode.id) == true
            TextButton({ controller.listened(show, episode, !listened); nav.detail = null }) { Text(if (listened) "No escuchado" else "Marcar escuchado") }
        }) }
    if (nav.settings) AlertDialog(onDismissRequest = { nav.settings = false }, title = { Text("Ajustes de podcasts") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Comprobar novedades automáticamente", Modifier.weight(1f))
                Switch(state.automatic, { controller.settings(it, if (it) state.notifications else false) }, modifier = Modifier.semantics { contentDescription = "Comprobar novedades automáticamente" })
            }
            Text("Cada 6 horas aproximadamente, cuando Android permita la conexión. Puedes actualizar manualmente cuando quieras.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Avisar de episodios nuevos", Modifier.weight(1f))
                Switch(state.notifications && NotificationManagerCompat.from(controller.context).areNotificationsEnabled(), { enabled ->
                    if (enabled && Build.VERSION.SDK_INT >= 33) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    else controller.settings(state.automatic, enabled)
                }, enabled = state.automatic, modifier = Modifier.semantics { contentDescription = "Avisar de episodios nuevos" })
            }
            Text("Las descargas son siempre manuales. Los programas y el progreso se guardan en este dispositivo.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }, confirmButton = { TextButton({ nav.settings = false }) { Text("Listo") } })
}
