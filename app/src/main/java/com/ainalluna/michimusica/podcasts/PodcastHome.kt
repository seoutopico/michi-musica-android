package com.ainalluna.michimusica.podcasts

import android.Manifest
import android.os.Build
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.draw.clip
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

/** Lo que la lista necesita saber del reproductor para pintar el botón y el progreso de cada episodio (B-033). */
class EpisodePlayback(
    val currentUri: String? = null, val playing: Boolean = false, val position: Long = 0,
    val savedPosition: (String) -> Long = { 0L }, val onPause: () -> Unit = {},
)

/** Minuto por el que va un episodio descargado: el del reproductor si es el actual, o el guardado. */
private fun episodePosition(download: PodcastDownload?, playback: EpisodePlayback): Long {
    val uri = download?.uri?.takeIf { it.isNotBlank() && download.status in listOf("done", "music") } ?: return 0
    return if (uri == playback.currentUri) playback.position else playback.savedPosition(uri)
}

@Stable
class PodcastNavigation {
    var tab by mutableStateOf(PodcastTab.FOLLOWING)
    /** Filtro de la lista única (MMA-054); el aviso de novedades abre con NEW. */
    var filter by mutableStateOf(PodcastFilter.ALL)
    var showUrl by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    /** Campo de búsqueda abierto desde el icono de la cabecera (B-034). */
    var search by mutableStateOf(false)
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
        if (nav.tab == PodcastTab.DOWNLOADED) TextButton({ nav.tab = PodcastTab.FOLLOWING }, contentPadding = PaddingValues(end = 12.dp)) {
            HomeIcon(R.drawable.ic_lyrics_arrow_back, null); Text("Podcasts", Modifier.padding(start = 8.dp))
        } else if (nav.showUrl == null) {
            var menu by remember { mutableStateOf(false) }
            val hasNews = state.shows.any { s -> s.episodes.any { it.isUnseenRecent(now) } }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Tus programas", Modifier.weight(1f).semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Box {
                    IconButton({ menu = true }, enabled = ready) { HomeIcon(R.drawable.ic_lyrics_more_vert, "Opciones de podcasts") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Actualizar") }, onClick = { menu = false; onRefresh() }, enabled = !refreshing && state.shows.isNotEmpty())
                        DropdownMenuItem(text = { Text("Marcar novedades como vistas") }, onClick = { menu = false; onSeen(null) }, enabled = hasNews)
                        DropdownMenuItem(text = { Text("Descargados") }, onClick = { menu = false; nav.search = false; nav.query = ""; nav.tab = PodcastTab.DOWNLOADED })
                        DropdownMenuItem(text = { Text("Ajustes de podcasts") }, onClick = { menu = false; nav.settings = true })
                    }
                }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(top = 6.dp, bottom = 4.dp, end = 8.dp)) {
                item(key = "add") {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(8.dp)).background(colors.surfaceContainerHigh)
                        .clickable(enabled = ready, role = Role.Button, onClick = { nav.add = true }).semantics { contentDescription = "Añadir podcast" },
                        contentAlignment = Alignment.Center) {
                        HomeIcon(R.drawable.ic_lists_add, null, Modifier.size(26.dp), tint = colors.primary)
                    }
                }
                items(podcastsByLatest(state.shows, now), key = { it.url }) { show ->
                    PodcastTile(show, show.episodes.count { it.isUnseenRecent(now) }) { nav.showUrl = show.url; nav.query = "" }
                }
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

/** Barra fija de la página de un programa: «Podcasts» para volver, el nombre del programa cuando su portada sale de la vista (tocarlo lleva arriba) y el menú ⋮ (B-036, D-017). */
@Composable
fun PodcastShowBar(nav: PodcastNavigation, state: PodcastState, titleVisible: Boolean, onTop: () -> Unit, onSeen: (String?) -> Unit,
                   now: Long = System.currentTimeMillis(), showTags: (PodcastShow) -> Set<String> = { emptySet() }, onEditShowTags: ((PodcastShow) -> Unit)? = null) {
    val selected = state.shows.firstOrNull { it.url == nav.showUrl }
    val colors = MaterialTheme.colorScheme
    var menu by remember(selected?.url) { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 12.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        TextButton({ nav.showUrl = null; nav.query = "" }, contentPadding = PaddingValues(start = 4.dp, end = 12.dp)) {
            HomeIcon(R.drawable.ic_lyrics_arrow_back, null); Text("Podcasts", Modifier.padding(start = 8.dp))
        }
        Box(Modifier.weight(1f).heightIn(min = 48.dp).then(if (titleVisible) Modifier.clickable(role = Role.Button, onClickLabel = "Volver arriba", onClick = onTop) else Modifier), contentAlignment = Alignment.Center) {
            androidx.compose.animation.AnimatedVisibility(titleVisible && selected != null, enter = androidx.compose.animation.fadeIn(), exit = androidx.compose.animation.fadeOut()) {
                Text(selected?.title.orEmpty(), Modifier.padding(horizontal = 8.dp), fontFamily = FontFamily.Serif, fontSize = 16.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (selected != null) Box {
            IconButton({ menu = true }) { HomeIcon(R.drawable.ic_lyrics_more_vert, "Opciones de ${selected.title}", tint = colors.onSurfaceVariant) }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                if (onEditShowTags != null) DropdownMenuItem(text = { Text("Etiquetas…") }, onClick = { menu = false; onEditShowTags(selected) })
                val topic = showTags(selected).firstOrNull { TagVocabulary.byCode(it)?.dimension == TagDimension.TOPIC }
                val sameTopic = if (topic == null) 0 else state.shows.count { topic in showTags(it) }
                if (topic != null && sameTopic > 1) DropdownMenuItem(text = { Text("Programas parecidos") }, onClick = { menu = false; nav.showUrl = null; nav.query = ""; nav.topic = topic })
                if (selected.episodes.any { it.isUnseenRecent(now) }) DropdownMenuItem(text = { Text("Marcar novedades como vistas") }, onClick = { menu = false; onSeen(selected.url) })
                DropdownMenuItem(text = { Text("Dejar de seguir", color = colors.error) }, onClick = { menu = false; nav.remove = selected })
            }
        }
    }
}

/** Portada pequeña de un programa con el número de episodios nuevos (MMA-054, B-034). El nombre lo lee el lector de pantalla. */
@Composable
private fun PodcastTile(show: PodcastShow, newCount: Int, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.clickable(role = Role.Button, onClickLabel = "Ver episodios de ${show.title}", onClick = onClick)
        .semantics { contentDescription = show.title; if (newCount > 0) stateDescription = "$newCount ${if (newCount == 1) "episodio nuevo" else "episodios nuevos"}" }) {
        PodcastArtwork(show.image, Modifier.size(56.dp))
        if (newCount > 0) Box(Modifier.align(Alignment.TopEnd).offset(x = 5.dp, y = (-5).dp).background(colors.primary, CircleShape)
            .padding(horizontal = 6.dp, vertical = 1.dp)) {
            Text("$newCount", color = colors.onPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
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
                              onPlayDownloaded: ((String) -> Unit)? = null, playbackReady: Boolean = true,
                              playback: EpisodePlayback = EpisodePlayback(),
                              onDeleteDownloaded: ((String) -> Unit)? = null) {
    val selected = state.shows.firstOrNull { it.url == nav.showUrl }
    // En la portada no hay filtros: o se busca en todos los episodios o se ven los dos apartados (D-014).
    val searching = selected == null && (nav.search || nav.query.isNotBlank())
    val filter = if (selected == null) PodcastFilter.ALL else if (nav.tab == PodcastTab.NEWS) PodcastFilter.NEW else nav.filter
    val isDownloaded: (PodcastShow, PodcastEpisode) -> Boolean = { s, e ->
        state.downloads.any { it.showUrl == s.url && it.episodeId == e.id && it.folder == folder.toString() && it.status == "done" }
    }
    // Etiquetas por programa (MMA-046): los episodios las heredan, así etiquetar un podcast cuesta lo mismo que una canción.
    val topicCounts = state.shows.flatMap { show -> showTags(show).filter { TagVocabulary.byCode(it)?.dimension == TagDimension.TOPIC } }.groupingBy { it }.eachCount()
    val activeTopic = nav.topic?.takeIf { it in topicCounts }
    fun tagLine(show: PodcastShow): String? = TagVocabulary.sorted(showTags(show)).takeIf { it.isNotEmpty() }?.joinToString(" · ") { TagVocabulary.label(it) }
    if (selected != null || searching) item(key = "podcast-title") {
        val colors = MaterialTheme.colorScheme
        Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (selected != null) {
                // Página de programa (MMA-054): cabecera breve y avisos plegados. «Podcasts» y el menú ⋮ viven en la barra fija `PodcastShowBar` (B-036).
                var expanded by remember(selected.url) { mutableStateOf(false) }
                val listenedCount = selected.episodes.count { it.id in selected.listened }
                val newCount = selected.episodes.count { it.isRecent(now) && it.id !in selected.listened }
                val pendingCount = selected.episodes.count { it.id !in selected.listened && isDownloaded(selected, it) }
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
            if (state.shows.isNotEmpty()) TextField(nav.query, { nav.query = it }, Modifier.fillMaxWidth().padding(top = if (selected != null) 10.dp else 2.dp),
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
    val row: @Composable (PodcastShow, PodcastEpisode, Boolean) -> Unit = { show, episode, showName ->
        EpisodeEntry(nav, state, progress, folder, show, episode, now, showName, onDownload, onCancel, onPlayDownloaded, playbackReady, playback, onDeleteDownloaded)
    }
    if (selected == null && !searching) {
        if (state.shows.isEmpty()) return
        val queue = listenQueue(state.shows, state.downloads, folder.toString()) { uri -> if (uri == playback.currentUri) playback.position else playback.savedPosition(uri) }
        val news = newsEpisodes(state.shows, queue, now)
        item(key = "queue-title") { SectionHeading("Para escuchar", queue.size) }
        if (queue.isEmpty()) item(key = "queue-empty") { SectionHint("Aquí salen los episodios que descargues.") }
        items(queue, key = { "episode:${it.show.url}:${it.episode.id}" }) { row(it.show, it.episode, true) }
        item(key = "news-title") { SectionHeading("Novedades", news.size) }
        if (news.isEmpty()) item(key = "news-empty") { SectionHint("No hay episodios nuevos de los últimos tres días. Toca un programa para ver todos los suyos.") }
        items(news, key = { "episode:${it.first.url}:${it.second.id}" }) { row(it.first, it.second, true) }
        return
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
    items(entries, key = { "episode:${it.first.url}:${it.second.id}" }) { (show, episode) -> row(show, episode, selected == null) }
}

/** Una fila de episodio con su botón ya resuelto según la descarga y lo que suena. */
@Composable
private fun EpisodeEntry(nav: PodcastNavigation, state: PodcastState, progress: Map<String, Int>, folder: Uri, show: PodcastShow, episode: PodcastEpisode,
                         now: Long, showName: Boolean, onDownload: (PodcastShow, PodcastEpisode) -> Unit, onCancel: (String) -> Unit,
                         onPlayDownloaded: ((String) -> Unit)?, playbackReady: Boolean, playback: EpisodePlayback,
                         onDeleteDownloaded: ((String) -> Unit)?) {
    val download = state.downloads.firstOrNull { it.showUrl == show.url && it.episodeId == episode.id && it.folder == folder.toString() }
    val listened = episode.id in show.listened
    val current = !download?.uri.isNullOrBlank() && download?.uri == playback.currentUri
    val action = episodeAction(download?.status, listened, current, playback.playing)
    val canPlay = playbackReady && onPlayDownloaded != null && !download?.uri.isNullOrBlank()
    // Deslizar a la izquierda borra la descarga, igual que «Borrar descarga» en la ficha (B-039, D-019).
    val file = download?.uri?.takeIf { it.isNotBlank() && download.status == "done" }
    com.ainalluna.michimusica.ui.SwipeToDelete("Borrar descarga", { file?.let { onDeleteDownloaded?.invoke(it) } }, enabled = file != null && onDeleteDownloaded != null) {
    PodcastEpisodeRow(show, episode.copy(isNew = episode.isUnseenRecent(now)), download, download?.let { progress[it.key] },
        listened = listened, showName = showName, position = episodePosition(download, playback), action = action,
        actionEnabled = canPlay || action !in listOf(EpisodeAction.PLAY, EpisodeAction.REPLAY),
        onDetails = { nav.detail = show to episode },
        onAction = {
            when (action) {
                EpisodeAction.DOWNLOAD, EpisodeAction.RETRY -> onDownload(show, episode)
                EpisodeAction.CANCEL -> download?.let { onCancel(it.key) }
                EpisodeAction.PLAY, EpisodeAction.REPLAY -> download?.uri?.let { onPlayDownloaded?.invoke(it) }
                EpisodeAction.PAUSE -> playback.onPause()
            }
        })
    }
}

/** Título de un apartado de la portada de Podcasts con su número de episodios. */
@Composable
private fun SectionHeading(title: String, count: Int) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 14.dp, bottom = 2.dp).semantics(mergeDescendants = true) { heading() }, verticalAlignment = Alignment.Bottom) {
        Text(title, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        if (count > 0) Text("$count", Modifier.padding(start = 8.dp, bottom = 2.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
    }
}

/** Notas del episodio que suena: su descripción, en una hoja inferior (D-014). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EpisodeNotesSheet(title: String, description: String, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
            Text("Notas del episodio", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(title, Modifier.padding(top = 6.dp, bottom = 12.dp), color = MaterialTheme.colorScheme.primary, fontSize = 14.sp)
            Text(description.ifBlank { "Este episodio no tiene descripción." }, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp, lineHeight = 21.sp)
        }
    }
}

@Composable
private fun SectionHint(text: String) {
    Text(text, Modifier.padding(horizontal = 8.dp, vertical = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
}

@Composable
private fun EmptyFilter(clear: () -> Unit) {
    Column(Modifier.padding(8.dp)) { Text("No hay coincidencias."); TextButton(clear) { Text("Borrar búsqueda") } }
}

/** Qué dice el botón de un episodio a un lector de pantalla. */
private fun episodeActionLabel(action: EpisodeAction, title: String): String = when (action) {
    EpisodeAction.DOWNLOAD -> "Descargar $title"
    EpisodeAction.RETRY -> "Reintentar la descarga de $title"
    EpisodeAction.CANCEL -> "Cancelar la descarga de $title"
    EpisodeAction.PLAY -> "Reproducir $title"
    EpisodeAction.PAUSE -> "Pausar $title"
    EpisodeAction.REPLAY -> "Volver a escuchar $title"
}

private fun episodeActionIcon(action: EpisodeAction): Int = when (action) {
    EpisodeAction.DOWNLOAD, EpisodeAction.RETRY -> R.drawable.ic_search_download
    EpisodeAction.CANCEL -> R.drawable.ic_home_close
    EpisodeAction.PLAY -> R.drawable.ic_home_play_arrow
    EpisodeAction.PAUSE -> R.drawable.ic_home_pause
    EpisodeAction.REPLAY -> R.drawable.ic_search_check
}

/**
 * Fila de episodio (B-033, D-014): tocar la fila abre la ficha y el botón redondo hace lo siguiente que toca.
 * Todo va en una línea para que quepan más episodios en pantalla.
 */
@Composable
private fun PodcastEpisodeRow(show: PodcastShow, episode: PodcastEpisode, download: PodcastDownload?, progress: Int?,
                              listened: Boolean, showName: Boolean, position: Long, action: EpisodeAction, actionEnabled: Boolean,
                              onDetails: () -> Unit, onAction: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val transfer = when (download?.status) {
        "queued" -> "En cola"
        "downloading" -> if (progress != null && progress >= 0) "$progress %" else "Descargando…"
        else -> null
    }
    val state = if (listened) "Escuchado" else if (episode.isNew) "Nuevo" else null
    val saved = "Guardado en Música".takeIf { download?.status == "music" }
    val meta = listOfNotNull(state, transfer ?: episodeTimeLabel(position, episode.duration), dateLabel(episode.published),
        saved, show.title.takeIf { showName }).joinToString(" · ")
    val played = episodeProgress(position, episode.duration).takeIf { !listened }
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = "Detalles de ${episode.title}", onClick = onDetails)
                .padding(vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                PodcastArtwork(episode.image.ifBlank { show.image }, Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp, end = 4.dp)) {
                    Text(episode.title, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (listened) FontWeight.Normal else FontWeight.Medium,
                        color = if (listened) colors.onSurfaceVariant else colors.onSurface)
                    Text(meta, Modifier.padding(top = 3.dp), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = if (episode.isNew && !listened) colors.primary else colors.onSurfaceVariant)
                    if (download?.error?.isNotBlank() == true) Text(download.error, Modifier.padding(top = 3.dp), fontSize = 12.sp, color = colors.error)
                    if (played != null) LinearProgressIndicator(progress = { played },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp), color = colors.primary,
                        trackColor = colors.outline.copy(alpha = .3f), gapSize = 0.dp, drawStopIndicator = {})
                }
            }
            EpisodeActionButton(action, progress, actionEnabled, episodeActionLabel(action, episode.title), onAction)
        }
        HorizontalDivider(Modifier.padding(horizontal = 8.dp), color = colors.outline.copy(alpha = .25f))
    }
}

/** Botón redondo de 40 dp dentro de un objetivo táctil de 56 dp. Relleno si reproduce o pausa; aro de progreso si descarga. */
@Composable
internal fun EpisodeActionButton(action: EpisodeAction, progress: Int?, enabled: Boolean, description: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val filled = action == EpisodeAction.PLAY || action == EpisodeAction.PAUSE
    val line = when {
        !enabled -> colors.onSurface.copy(alpha = .38f)
        action == EpisodeAction.REPLAY -> colors.onSurfaceVariant
        else -> colors.primary
    }
    val shape = when {
        action == EpisodeAction.CANCEL -> Modifier
        filled -> Modifier.background(line, CircleShape)
        else -> Modifier.border(1.5.dp, line, CircleShape)
    }
    Box(Modifier.size(56.dp).clip(CircleShape).clickable(enabled = enabled, role = Role.Button, onClick = onClick)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(40.dp).then(shape), contentAlignment = Alignment.Center) {
            if (action == EpisodeAction.CANCEL) {
                if (progress != null && progress >= 0) CircularProgressIndicator(progress = { progress / 100f }, modifier = Modifier.size(40.dp), strokeWidth = 2.dp)
                else CircularProgressIndicator(Modifier.size(40.dp), strokeWidth = 2.dp)
            }
            HomeIcon(episodeActionIcon(action), null, Modifier.size(if (action == EpisodeAction.CANCEL) 20.dp else 24.dp),
                tint = if (filled) colors.onPrimary else line)
        }
    }
}

@Composable
private fun SheetAction(icon: Int, label: String, modifier: Modifier, tint: Color, onClick: () -> Unit) {
    Column(modifier.heightIn(min = 64.dp).clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        HomeIcon(icon, null, tint = tint)
        Text(label, Modifier.padding(top = 5.dp), fontSize = 12.sp, color = tint, textAlign = TextAlign.Center)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PodcastDialogs(nav: PodcastNavigation, controller: PodcastController, state: PodcastState, folder: Uri,
                   progress: Map<String, Int> = emptyMap(), playback: EpisodePlayback = EpisodePlayback(),
                   onPlayDownloaded: ((String) -> Unit)? = null, playbackReady: Boolean = true,
                   onDeleteDownloaded: ((String) -> Unit)? = null) {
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
    // Ficha del episodio (B-033, D-014): hoja inferior con la acción principal arriba y la descripción debajo.
    nav.detail?.let { (shown, episode) ->
        val colors = MaterialTheme.colorScheme
        val show = state.shows.firstOrNull { it.url == shown.url } ?: shown
        val download = state.downloads.firstOrNull { it.showUrl == show.url && it.episodeId == episode.id && it.folder == folder.toString() }
        val listened = episode.id in show.listened
        val position = episodePosition(download, playback)
        val current = !download?.uri.isNullOrBlank() && download?.uri == playback.currentUri
        val action = episodeAction(download?.status, listened, current, playback.playing)
        val percent = download?.let { progress[it.key] }?.takeIf { it >= 0 }
        val canPlay = playbackReady && onPlayDownloaded != null && !download?.uri.isNullOrBlank()
        val label = when (action) {
            EpisodeAction.DOWNLOAD -> "Descargar"
            EpisodeAction.RETRY -> "Reintentar la descarga"
            EpisodeAction.CANCEL -> listOfNotNull("Cancelar la descarga", percent?.let { "$it %" }).joinToString(" · ")
            EpisodeAction.PLAY -> if (position > 0) listOfNotNull("Continuar", episodeTimeLabel(position, episode.duration)).joinToString(" · ") else "Reproducir"
            EpisodeAction.PAUSE -> "Pausar"
            EpisodeAction.REPLAY -> "Volver a escuchar"
        }
        ModalBottomSheet(onDismissRequest = { nav.detail = null }) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PodcastArtwork(episode.image.ifBlank { show.image }, Modifier.size(64.dp))
                    Column(Modifier.weight(1f).padding(start = 14.dp)) {
                        Text(show.title, color = colors.primary, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(episode.title, Modifier.padding(top = 2.dp).semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 19.sp,
                            lineHeight = 24.sp, fontWeight = FontWeight.Bold, maxLines = 4, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(listOfNotNull(dateLabel(episode.published), episodeLength(episode.duration), when {
                    listened -> "Escuchado"
                    download?.status == "music" -> "Guardado en Música"
                    download?.status == "done" -> "Descargado"
                    else -> null
                }).joinToString(" · "), Modifier.padding(vertical = 12.dp), color = colors.onSurfaceVariant, fontSize = 13.sp)
                if (download?.error?.isNotBlank() == true) Text(download.error, Modifier.padding(bottom = 12.dp), color = colors.error, fontSize = 13.sp)
                Button({
                    when (action) {
                        EpisodeAction.DOWNLOAD, EpisodeAction.RETRY -> controller.download(show, episode, folder)
                        EpisodeAction.CANCEL -> download?.let { controller.cancel(it.key) }
                        EpisodeAction.PLAY, EpisodeAction.REPLAY -> download?.uri?.let { onPlayDownloaded?.invoke(it) }
                        EpisodeAction.PAUSE -> playback.onPause()
                    }
                }, Modifier.fillMaxWidth().heightIn(min = 50.dp), enabled = canPlay || action !in listOf(EpisodeAction.PLAY, EpisodeAction.REPLAY)) {
                    HomeIcon(episodeActionIcon(action), null)
                    Text(label, Modifier.padding(start = 8.dp), fontSize = 16.sp)
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                    SheetAction(R.drawable.ic_search_check, if (listened) "Marcar no escuchado" else "Marcar escuchado", Modifier.weight(1f), colors.onSurface) {
                        controller.listened(show, episode, !listened)
                    }
                    if (nav.showUrl != show.url) SheetAction(R.drawable.ic_home_library_music, "Ver programa", Modifier.weight(1f), colors.onSurface) {
                        nav.detail = null; nav.tab = PodcastTab.FOLLOWING; nav.filter = PodcastFilter.ALL; nav.query = ""; nav.showUrl = show.url
                    }
                    val file = download?.uri?.takeIf { it.isNotBlank() && download.status == "done" }
                    if (file != null && onDeleteDownloaded != null) SheetAction(R.drawable.ic_home_delete, "Borrar descarga", Modifier.weight(1f), colors.error) {
                        nav.detail = null; onDeleteDownloaded(file)
                    }
                }
                HorizontalDivider(Modifier.padding(vertical = 10.dp), color = colors.outline.copy(alpha = .25f))
                Text(episode.description.ifBlank { "Este episodio no tiene descripción." }, color = colors.onSurfaceVariant, fontSize = 14.sp, lineHeight = 21.sp)
            }
        }
    }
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
