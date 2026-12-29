package com.ainalluna.michimusica.ui

import androidx.compose.ui.focus.focusRequester
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ainalluna.michimusica.R
import com.ainalluna.michimusica.formatTime
import com.ainalluna.michimusica.library.AudioSection
import com.ainalluna.michimusica.library.Song
import com.ainalluna.michimusica.library.episodeHeard
import com.ainalluna.michimusica.searchable
import com.ainalluna.michimusica.tags.TagChip
import com.ainalluna.michimusica.tags.TagChipRow
import com.ainalluna.michimusica.tags.TagFilter
import com.ainalluna.michimusica.tags.TagKind
import com.ainalluna.michimusica.tags.TagSearch
import com.ainalluna.michimusica.tags.TagVocabulary

data class LibraryNotice(val text: String, val needsFolder: Boolean = false)

/** Todo lo que Biblioteca necesita saber de las etiquetas (MMA-046). Sin etiquetas ni filtro, la pantalla es idéntica a la de 1.16. */
data class LibraryTags(
    val tagsOf: (Song) -> Set<String> = { emptySet() },
    val topCodes: List<String> = emptyList(),
    val counts: Map<String, Int> = emptyMap(),
    val activeFilter: TagFilter? = null,
    val headline: String? = null,
    val similarBanner: String? = null,
    val showRowTags: Boolean = false,
    val onToggle: ((String) -> Unit)? = null,
    val onOpenFilter: (() -> Unit)? = null,
    val onSaveFilterAsList: (() -> Unit)? = null,
    val onCloseSimilar: (() -> Unit)? = null,
    val onTags: ((Song) -> Unit)? = null,
    val onSimilar: ((Song) -> Unit)? = null,
    val onAddToList: ((Song) -> Unit)? = null,
    /** Etiquetas de un programa de podcasts por su URL, y edición (url, título). */
    val showTagsOf: (String) -> Set<String> = { emptySet() },
    val onEditShowTags: ((String, String) -> Unit)? = null,
    val onOpenSettings: (() -> Unit)? = null,
)

/** Las etiquetas no se enseñan (D-016, decisión de Aina del 28 de diciembre de 2026). El código y los datos se conservan. */
internal const val TAGS_VISIBLE = false

/** Approved opening screen: real data and callbacks; no playback instance is owned by the UI. */
@Composable
fun LibraryHome(
    songs: List<Song>, selectedSongId: String?, playing: Boolean, ready: Boolean,
    loading: Boolean, notice: LibraryNotice?, sourceName: String?, artworkRevision: Int,
    onSelect: (Song) -> Unit, onShuffle: () -> Unit, onSettings: () -> Unit,
    onChooseFolder: () -> Unit, onAllMusic: () -> Unit, onDismissNotice: () -> Unit,
    onDelete: ((Song) -> Unit)? = null,
    /** Audios cuyo episodio está marcado como escuchado en su programa, y borrado de varios a la vez (B-039: «Borrar escuchados»). */
    listened: Set<String> = emptySet(), onDeleteMany: ((List<Song>) -> Unit)? = null,
    section: AudioSection = AudioSection.MUSIC, onSection: (AudioSection) -> Unit = {},
    onClassify: ((Song) -> Unit)? = null, episodePosition: (Song) -> Long = { 0L },
    podcastHeader: (@Composable () -> Unit)? = null,
    /** Qué hace el icono Buscar de la cabecera cuando la sección lleva su propia búsqueda (Podcasts). */
    onSearch: (() -> Unit)? = null,
    /** Dentro de un programa de Podcasts se ocultan marca, título y pestañas: la página del programa trae su propio «Volver» (MMA-054). */
    hideChrome: Boolean = false,
    podcastContent: (LazyListScope.() -> Unit)? = null,
    podcastDownloads: (LazyListScope.() -> Unit)? = null,
    tags: LibraryTags = LibraryTags(),
    /** Barra fija que sustituye a la común cuando `hideChrome` (página de programa). Recibe si el título ya salió de la vista y la acción de volver arriba (B-036). */
    topBar: (@Composable (titleVisible: Boolean, onTop: () -> Unit) -> Unit)? = null,
    /** Cada incremento lleva la lista al principio: lo usa la pestaña «Biblioteca» al tocarla estando ya en ella (B-036). */
    scrollToTop: Int = 0,
    /** Al cambiar, la lista empieza arriba (por ejemplo, al entrar o salir de un programa). */
    scrollKey: Any? = null,
) {
    var query by rememberSaveable(section) { mutableStateOf("") }
    var searchOpen by rememberSaveable(section) { mutableStateOf(false) }
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }
    val positions by produceState(emptyMap<String, Long>(), songs.toList(), section) {
        if (section == AudioSection.PODCASTS) while (true) {
            value = songs.associate { it.id to episodePosition(it) }
            kotlinx.coroutines.delay(5_000)
        }
    }
    val wanted = searchable(query)
    val filtered by remember(songs, wanted, tags) { derivedStateOf { songs.filter { wanted.isBlank() || searchable("${it.title} ${it.artist} ${it.album} ${it.filename} ${TagSearch.searchableLabels(tags.tagsOf(it))}").contains(wanted) } } }
    val tagKind = if (section == AudioSection.PODCASTS) TagKind.PODCAST else TagKind.MUSIC
    val tagMatches = remember(query, tags.activeFilter, section) { if (tags.onToggle == null) emptyList() else TagSearch.matchTagLabels(query, tagKind).filter { it.code !in tags.activeFilter?.codes.orEmpty() } }
    val colors = MaterialTheme.colorScheme
    val focus = LocalFocusManager.current
    // Cabecera fija (B-036, D-017): la barra no forma parte de la lista, así que no se marcha al desplazar.
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val toTop: () -> Unit = { scope.launch { listState.animateScrollToItem(0) } }
    LaunchedEffect(section, scrollKey) { listState.scrollToItem(0) }
    LaunchedEffect(scrollToTop) { if (scrollToTop > 0) listState.animateScrollToItem(0) }
    val titleLimit = with(LocalDensity.current) { 72.dp.toPx() }
    val lifted by remember { derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0 } }
    // En la página de programa el primer elemento son los avisos y el segundo la portada con el título.
    val titleVisible by remember(titleLimit) { derivedStateOf { listState.firstVisibleItemIndex >= 2 || (listState.firstVisibleItemIndex == 1 && listState.firstVisibleItemScrollOffset > titleLimit) } }
    val wholeLibrary = section == AudioSection.MUSIC && sourceName == null && wanted.isBlank() && tags.activeFilter == null && tags.similarBanner == null
    val letters = remember(filtered, wholeLibrary) { if (wholeLibrary) filtered.associate { song -> song.id to (searchable(song.title).firstOrNull()?.takeIf { it.isLetter() }?.uppercase() ?: "#") } else emptyMap() }
    Column(Modifier.fillMaxSize()) {
    if (hideChrome) topBar?.invoke(titleVisible, toTop) else HomeTopBar(section, { focus.clearFocus(); onSection(it) }, toTop,
        onSearch = { if (onSearch != null) onSearch() else { searchOpen = !searchOpen; if (!searchOpen) { query = ""; focus.clearFocus() } }; toTop() }, onSettings = onSettings)
    HorizontalDivider(color = colors.outline.copy(alpha = if (lifted) .4f else 0f))
    Box(Modifier.weight(1f).fillMaxWidth()) {
    LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 16.dp)) {
        if (section == AudioSection.PODCASTS && podcastHeader != null) item(key = "podcast-controls") { podcastHeader() }
        if (section == AudioSection.PODCASTS && podcastContent != null) podcastContent(this) else {
        if (section == AudioSection.PODCASTS) podcastDownloads?.invoke(this)
        if (section == AudioSection.PODCASTS || searchOpen || query.isNotEmpty()) item(key = "filter") {
            if (section == AudioSection.MUSIC) LaunchedEffect(searchOpen) { if (searchOpen) runCatching { searchFocus.requestFocus() } }
            TextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 8.dp).focusRequester(searchFocus),
                placeholder = { Text(if (section == AudioSection.PODCASTS) "Buscar en tus podcasts" else "Buscar en tu música", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { HomeIcon(R.drawable.ic_home_search, null) },
                trailingIcon = if (query.isNotEmpty()) { { IconButton({ query = "" }) { HomeIcon(R.drawable.ic_home_close, "Borrar búsqueda") } } } else null,
                singleLine = true, shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = colors.surfaceContainerHigh, unfocusedContainerColor = colors.surfaceContainerHigh,
                    focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                ))
        }
        // Coincidencia de la búsqueda con un nombre de etiqueta: chip discontinuo «Etiqueta: Tranquila». Tocarlo pasa de buscar a filtrar.
        if (TAGS_VISIBLE && tagMatches.isNotEmpty() && tags.onToggle != null) item(key = "tag-matches") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                tagMatches.forEach { def ->
                    TagChip("Etiqueta: ${def.headerLabel}", selected = false, suggested = true, count = tags.counts[def.code],
                        onClick = { focus.clearFocus(); query = ""; tags.onToggle.invoke(def.code) })
                }
            }
        }
        val active = tags.activeFilter
        if (TAGS_VISIBLE && tags.onToggle != null && tags.onOpenFilter != null && (tags.topCodes.isNotEmpty() || active != null) && tags.similarBanner == null) item(key = "tag-chips") {
            TagChipRow(tags.topCodes, active?.codes.orEmpty(), tags.counts, { focus.clearFocus(); tags.onToggle.invoke(it) }, { focus.clearFocus(); tags.onOpenFilter.invoke() },
                Modifier.padding(horizontal = 8.dp, vertical = 4.dp), enabled = !loading)
        }
        item(key = "heading") {
            // «Canciones · 127 · Azar» en una sola línea (D-015).
            val noun = if (section == AudioSection.PODCASTS) { if (songs.size == 1) "episodio" else "episodios" } else if (songs.size == 1) "canción" else "canciones"
            // «Borrar escuchados» (B-039, D-019): limpia de una vez lo ya oído; se puede deshacer.
            val heard = if (section == AudioSection.PODCASTS && onDeleteMany != null) songs.filter { episodeHeard(it.durationMs, positions[it.id] ?: 0L, it.id in listened) } else emptyList()
            val deleteHeard: @Composable () -> Unit = {
                TextButton({ focus.clearFocus(); onDeleteMany?.invoke(heard) }, enabled = ready && !loading,
                    modifier = Modifier.semantics { contentDescription = if (heard.size == 1) "Borrar el episodio escuchado" else "Borrar los ${heard.size} episodios escuchados" }) {
                    HomeIcon(R.drawable.ic_home_delete, null)
                    Text("Borrar escuchados · ${heard.size}", Modifier.padding(start = 6.dp), fontSize = 14.sp, maxLines = 1)
                }
            }
            // Con texto muy aumentado no cabe junto al título: baja a su propia línea.
            val roomy = LocalDensity.current.fontScale <= 1.15f
            Row(Modifier.fillMaxWidth().padding(start = 8.dp, top = 6.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), verticalAlignment = Alignment.Bottom) {
                    Text(if (section == AudioSection.PODCASTS) "Descargados" else "Canciones", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text(when {
                        wanted.isNotBlank() -> "${filtered.size} de ${songs.size}"
                        tags.headline != null -> tags.headline
                        else -> "${songs.size}"
                    }, Modifier.padding(start = 8.dp, bottom = 2.dp).semantics { if (wanted.isBlank() && tags.headline == null) contentDescription = "${songs.size} $noun" },
                        color = colors.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (section == AudioSection.MUSIC) TextButton({ focus.clearFocus(); onShuffle() }, enabled = ready && songs.isNotEmpty() && !loading) {
                    HomeIcon(R.drawable.ic_home_shuffle, null, tint = if (ready) colors.primary else colors.onSurfaceVariant)
                    Text("Azar", Modifier.padding(start = 8.dp), fontSize = 16.sp)
                }
                if (heard.isNotEmpty() && roomy) deleteHeard()
            }
            if (heard.isNotEmpty() && !roomy) deleteHeard()
            if (tags.similarBanner != null) Surface(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), color = colors.surfaceContainerHigh, shape = RoundedCornerShape(12.dp)) {
                Row(Modifier.padding(start = 14.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tags.similarBanner, Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    if (tags.onCloseSimilar != null) IconButton(tags.onCloseSimilar) { HomeIcon(R.drawable.ic_home_close, "Cerrar parecidas", tint = colors.onSurfaceVariant) }
                }
            } else if (sourceName != null || active != null) Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(sourceName ?: "", Modifier.weight(1f), fontSize = 14.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (active != null && !active.untagged && tags.onSaveFilterAsList != null) TextButton(tags.onSaveFilterAsList) {
                    HomeIcon(R.drawable.ic_lists_add, null); Text("Guardar como lista", Modifier.padding(start = 6.dp))
                }
                TextButton(onAllMusic) { Text("Ver toda") }
            }
        }
        if (notice != null) item(key = "notice") {
            Surface(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp).semantics { liveRegion = LiveRegionMode.Polite },
                color = if (notice.needsFolder) colors.errorContainer else colors.surfaceContainerHigh, shape = RoundedCornerShape(12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text(notice.text, color = if (notice.needsFolder) colors.onErrorContainer else colors.onSurface)
                    TextButton(if (notice.needsFolder) onChooseFolder else onDismissNotice) { Text(if (notice.needsFolder) "Elegir carpeta" else "Entendido") }
                }
            }
        }
        if (loading) item(key = "loading") {
            LinearProgressIndicator(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp))
            Text("Leyendo tu biblioteca…", Modifier.padding(8.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = colors.onSurfaceVariant)
        }
        if (!loading && filtered.isEmpty() && notice?.needsFolder != true) item(key = "empty") {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 24.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (songs.isEmpty()) { if (section == AudioSection.PODCASTS) "Tus podcasts, aquí" else "Tu biblioteca está vacía" } else "No hay coincidencias", style = MaterialTheme.typography.titleLarge)
                Text(if (songs.isEmpty()) { if (section == AudioSection.PODCASTS) "Descarga un episodio desde Siguiendo o Novedades. También puedes guardar un audio desde Buscar eligiendo Podcasts." else "Elige una carpeta que contenga música." } else "Prueba con otro título, artista o álbum.", color = colors.onSurfaceVariant)
                if (section == AudioSection.MUSIC || songs.isNotEmpty()) TextButton(if (songs.isEmpty()) onChooseFolder else { { query = "" } }) { Text(if (songs.isEmpty()) "Elegir carpeta" else "Borrar búsqueda") }
            }
        }
        items(filtered, key = Song::id) { song ->
            val codes = tags.tagsOf(song)
            // Deslizar a la izquierda borra, igual que «Borrar» en el menú de la fila (B-039, D-019).
            SwipeToDelete(deleteActionLabel(section == AudioSection.PODCASTS), { focus.clearFocus(); onDelete?.invoke(song) }, Modifier.animateItem(), enabled = onDelete != null && ready && !loading) {
            HomeSongRow(song, song.id == selectedSongId, playing && song.id == selectedSongId, ready && !loading,
                artworkRevision, podcast = section == AudioSection.PODCASTS, position = positions[song.id] ?: 0L, listened = song.id in listened,
                onClassify = onClassify?.let { action -> { action(song) } }, onDelete = onDelete?.let { action -> { focus.clearFocus(); action(song) } },
                tagLine = if (TAGS_VISIBLE && tags.showRowTags && codes.isNotEmpty()) TagVocabulary.sorted(codes).take(4).joinToString(" · ") { TagVocabulary.headerLabel(it) } else null,
                onTags = tags.onTags?.takeIf { TAGS_VISIBLE }?.let { action -> { focus.clearFocus(); action(song) } },
                onSimilar = tags.onSimilar?.takeIf { TAGS_VISIBLE }?.let { action -> { focus.clearFocus(); action(song) } }, similarEnabled = codes.isNotEmpty(),
                onAddToList = tags.onAddToList?.let { action -> { focus.clearFocus(); action(song) } }) { focus.clearFocus(); onSelect(song) }
            }
        }
        }
    }
    // Agarre de desplazamiento rápido: solo en listas largas de música; la letra solo si la lista es la biblioteca entera, que va por título.
    if (section == AudioSection.MUSIC && filtered.size >= 30) FastScroller(listState, if (wholeLibrary) { key -> letters[key] } else null)
    }
    }
}

/** Barra superior fija de una línea: gato, Música / Podcasts, Buscar y Ajustes (B-036, D-017). El gato y la sección ya elegida llevan arriba. */
@Composable
private fun HomeTopBar(section: AudioSection, onSection: (AudioSection) -> Unit, onTop: () -> Unit, onSearch: () -> Unit, onSettings: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().height(52.dp).padding(start = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        // Con texto muy aumentado el gato cede su sitio a las dos secciones.
        if (LocalDensity.current.fontScale <= 1.15f) Box(Modifier.size(48.dp).clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = "Volver arriba", onClick = onTop).semantics { contentDescription = "Michi Música" }, contentAlignment = Alignment.Center) {
            HomeCat(Modifier.size(26.dp))
        }
        Row(Modifier.weight(1f).selectableGroup()) {
            AudioSection.entries.forEach { item ->
                val on = section == item
                Column(Modifier.heightIn(min = 48.dp).selectable(on, role = Role.Tab, onClick = { if (on) onTop() else onSection(item) }).padding(horizontal = 10.dp).width(IntrinsicSize.Max),
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(item.label, color = if (on) colors.primary else colors.onSurfaceVariant, fontSize = 17.sp,
                        fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, softWrap = false)
                    Box(Modifier.padding(top = 3.dp).fillMaxWidth().height(2.dp).background(if (on) colors.primary else Color.Transparent, RoundedCornerShape(1.dp)))
                }
            }
        }
        IconButton(onSearch) { HomeIcon(R.drawable.ic_home_search, "Buscar", Modifier.size(25.dp)) }
        IconButton(onSettings) { HomeIcon(R.drawable.ic_home_settings, "Ajustes", Modifier.size(25.dp)) }
    }
}

/** Agarre que aparece al desplazar y se arrastra para recorrer la lista; enseña la inicial mientras se arrastra (B-036). */
@Composable
private fun BoxScope.FastScroller(state: LazyListState, letterOf: ((Any) -> String?)?) {
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var visible by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(state.isScrollInProgress, dragging) {
        if (state.isScrollInProgress || dragging) visible = true else { delay(1_500); visible = false }
    }
    val fraction by remember { derivedStateOf { fastScrollFraction(state.firstVisibleItemIndex, state.firstVisibleItemScrollOffset,
        state.layoutInfo.visibleItemsInfo.firstOrNull()?.size ?: 0, state.layoutInfo.visibleItemsInfo.size, state.layoutInfo.totalItemsCount) } }
    val letter by remember(letterOf) { derivedStateOf { letterOf?.let { find -> state.layoutInfo.visibleItemsInfo.firstNotNullOfOrNull { item -> if (item.offset + item.size / 2 >= 0) find(item.key) else null } } } }
    BoxWithConstraints(Modifier.align(Alignment.CenterEnd).fillMaxHeight().width(28.dp).clearAndSetSemantics {}) {
        val thumb = 52.dp
        val room = (maxHeight - thumb).coerceAtLeast(1.dp)
        val roomPx = with(LocalDensity.current) { room.toPx() }
        val shown = if (dragging) dragFraction else fraction
        AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.offset(y = room * shown).size(28.dp, thumb).pointerInput(roomPx) {
                detectVerticalDragGestures(onDragStart = { dragFraction = fraction; dragging = true }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { change, delta ->
                    change.consume()
                    dragFraction = (dragFraction + delta / roomPx).coerceIn(0f, 1f)
                    val info = state.layoutInfo
                    val (index, offset) = fastScrollTarget(dragFraction, info.visibleItemsInfo.size, info.totalItemsCount, info.visibleItemsInfo.firstOrNull()?.size ?: 0)
                    scope.launch { state.scrollToItem(index, offset) }
                }
            }, contentAlignment = Alignment.Center) {
                Box(Modifier.size(6.dp, 44.dp).background(colors.primary, RoundedCornerShape(3.dp)))
            }
        }
        val initial = letter
        if (dragging && initial != null) Box(Modifier.offset(x = (-50).dp, y = room * shown).requiredSize(56.dp)
            .background(colors.primary, RoundedCornerShape(28.dp, 28.dp, 4.dp, 28.dp)), contentAlignment = Alignment.Center) {
            Text(initial, color = colors.onPrimary, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 26.sp)
        }
    }
}

/** Posición del agarre (0–1) según el primer elemento visible. */
internal fun fastScrollFraction(firstIndex: Int, firstOffset: Int, firstSize: Int, visibleCount: Int, total: Int): Float {
    val range = total - visibleCount
    if (range <= 0) return 0f
    val part = if (firstSize > 0) firstOffset.toFloat() / firstSize else 0f
    return ((firstIndex + part) / range).coerceIn(0f, 1f)
}

/** Elemento y desplazamiento dentro de él a los que lleva el agarre en la posición `fraction`. */
internal fun fastScrollTarget(fraction: Float, visibleCount: Int, total: Int, itemSize: Int): Pair<Int, Int> {
    val target = fraction.coerceIn(0f, 1f) * (total - visibleCount).coerceAtLeast(0)
    val index = target.toInt()
    return index to ((target - index) * itemSize).toInt()
}

@Composable
private fun HomeSongRow(song: Song, selected: Boolean, playing: Boolean, enabled: Boolean, artworkRevision: Int, onDelete: (() -> Unit)?, podcast: Boolean, position: Long, onClassify: (() -> Unit)?,
                        tagLine: String? = null, onTags: (() -> Unit)? = null, onSimilar: (() -> Unit)? = null, similarEnabled: Boolean = true, onAddToList: (() -> Unit)? = null,
                        listened: Boolean = false, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    var menuOpen by remember(song.id) { mutableStateOf(false) }
    Box(Modifier.fillMaxWidth().padding(vertical = 2.dp).clip(RoundedCornerShape(12.dp))
        .background(if (selected) Brush.horizontalGradient(listOf(colors.primaryContainer.copy(alpha = .6f), colors.surfaceContainerHigh.copy(alpha = .5f))) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent)))
        .clickable(enabled = enabled, role = Role.Button, onClickLabel = "Reproducir ${song.title}", onClick = onSelect)
        .semantics { this.selected = selected }) {
        if (selected) Box(Modifier.align(Alignment.CenterStart).width(2.dp).height(46.dp).background(colors.primary))
        Row(Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            SongArtwork(song, Modifier.size(56.dp), artworkRevision)
            Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
                Text(song.title, fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(song.artist.ifBlank { song.filename }, Modifier.weight(1f), fontSize = 14.sp, lineHeight = 20.sp,
                    color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (song.durationMs > 0) formatTime(song.durationMs) else "—", Modifier.padding(start = 8.dp), fontSize = 13.sp, color = colors.onSurfaceVariant)
                }
                if (podcast) Text(when {
                    episodeHeard(song.durationMs, position, listened) -> "Escuchado"
                    position > 0 -> "Continuar · ${formatTime(position)}"
                    else -> "Sin empezar"
                }, color = colors.primary, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                // Solo en «Parecidas a esta»: las etiquetas explican por qué cada canción está en la lista (MMA-046).
                if (tagLine != null) Text(tagLine, color = colors.onSurfaceVariant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 4.dp))
            }
            if (playing) PlayingBars(Modifier.size(16.dp))
            if (onDelete != null || onClassify != null || onTags != null || onSimilar != null || onAddToList != null) Box {
                IconButton({ menuOpen = true }, enabled = enabled) {
                    HomeIcon(R.drawable.ic_lyrics_more_vert, "Opciones de ${song.title}", tint = colors.onSurfaceVariant)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    if (onTags != null) DropdownMenuItem(text = { Text(TAGS_ACTION_LABEL) }, onClick = { menuOpen = false; onTags() })
                    if (onSimilar != null) DropdownMenuItem(text = { Column { Text(SIMILAR_ACTION_LABEL); if (!similarEnabled) Text("Etiqueta esta canción primero", fontSize = 12.sp, color = colors.onSurfaceVariant) } },
                        enabled = similarEnabled, onClick = { menuOpen = false; onSimilar() })
                    if (onAddToList != null) DropdownMenuItem(text = { Text(ADD_TO_LIST_ACTION_LABEL) }, onClick = { menuOpen = false; onAddToList() })
                    if (onClassify != null) DropdownMenuItem(text = { Text(classifyActionLabel(podcast)) }, onClick = { menuOpen = false; onClassify() })
                    if (onDelete != null) DropdownMenuItem(text = { Text(deleteActionLabel(podcast), color = colors.error) }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
}

@Composable
fun HomeMiniPlayer(song: Song, playing: Boolean, position: Long, duration: Long, ready: Boolean, nextEnabled: Boolean,
                   artworkRevision: Int, onToggle: () -> Unit, onNext: () -> Unit, onOpen: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp), color = colors.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, colors.outline.copy(alpha = .65f)), shadowElevation = 4.dp) {
        Column(Modifier.background(Brush.horizontalGradient(listOf(colors.primaryContainer.copy(alpha = .25f), Color.Transparent)))) {
            Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f).heightIn(min = 56.dp).clickable(enabled = ready, role = Role.Button, onClickLabel = "Abrir Ahora suena", onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
                    SongArtwork(song, Modifier.size(48.dp), artworkRevision, holdPrevious = true)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(song.title, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${if (playing) "Reproduciendo" else "En pausa"} · ${formatTime(position)}", Modifier.padding(top = 4.dp),
                            fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                IconButton(onToggle, enabled = ready) { HomeIcon(if (playing) R.drawable.ic_home_pause else R.drawable.ic_home_play_arrow, if (playing) "Pausar" else "Continuar", Modifier.size(32.dp)) }
                IconButton(onNext, enabled = ready && nextEnabled) { HomeIcon(R.drawable.ic_home_skip_next, "Siguiente canción", Modifier.size(27.dp)) }
            }
            LinearProgressIndicator(progress = { if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f },
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 6.dp).height(2.dp),
                color = colors.primary, trackColor = colors.outline.copy(alpha = .3f), gapSize = 0.dp, drawStopIndicator = {})
        }
    }
}

@Composable
fun HomeNavigation(selectedIndex: Int, onSelect: (Int) -> Unit) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(colors.background)) {
    Spacer(Modifier.height(4.dp))
    HorizontalDivider(color = colors.outline.copy(alpha = .55f))
    Row(Modifier.fillMaxWidth().padding(top = 4.dp).navigationBarsPadding().selectableGroup()) {
        listOf("Biblioteca" to R.drawable.ic_home_library_music, "Buscar" to R.drawable.ic_home_search, "Listas" to R.drawable.ic_home_playlist_play).forEachIndexed { index, item ->
            Column(Modifier.weight(1f).heightIn(min = 56.dp).selectable(selectedIndex == index, role = Role.Tab, onClick = { onSelect(index) }).padding(top = 6.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
                HomeIcon(item.second, null, Modifier.size(24.dp), if (selectedIndex == index) colors.primary else colors.onSurfaceVariant)
                Text(item.first, fontSize = 12.sp, color = if (selectedIndex == index) colors.primary else colors.onSurfaceVariant)
            }
        }
    }
    }
}

@Composable
fun HomeCat(modifier: Modifier = Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(modifier.clearAndSetSemantics {}) {
        val w = size.width; val h = size.height
        val outline = Path().apply {
            moveTo(w * .12f, h * .56f); lineTo(w * .12f, h * .08f); quadraticTo(w * .14f, 0f, w * .22f, h * .1f)
            lineTo(w * .38f, h * .28f); lineTo(w * .62f, h * .28f); lineTo(w * .8f, h * .08f)
            quadraticTo(w * .89f, 0f, w * .88f, h * .16f); lineTo(w * .88f, h * .56f)
            lineTo(w * .97f, h * .68f); quadraticTo(w * .85f, h * .9f, w * .5f, h * .99f)
            quadraticTo(w * .15f, h * .9f, w * .03f, h * .68f); close()
        }
        drawPath(outline, tint, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        drawCircle(tint, w * .045f, Offset(w * .31f, h * .65f))
        drawCircle(tint, w * .045f, Offset(w * .69f, h * .65f))
    }
}

@Composable
private fun PlayingBars(modifier: Modifier) {
    val tint = MaterialTheme.colorScheme.primary
    Canvas(modifier.semantics { contentDescription = "Reproduciendo" }) {
        listOf(.45f, .7f, 1f).forEachIndexed { index, height ->
            val x = size.width * (.15f + index * .35f)
            drawLine(tint, Offset(x, size.height), Offset(x, size.height * (1f - height)), size.width * .2f, StrokeCap.Round)
        }
    }
}

@Composable
fun HomeIcon(@DrawableRes resource: Int, description: String?, modifier: Modifier = Modifier, tint: Color = LocalContentColor.current) {
    Icon(painterResource(resource), description, modifier.sizeIn(minWidth = 24.dp, minHeight = 24.dp), tint)
}
