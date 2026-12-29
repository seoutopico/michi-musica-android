package com.ainalluna.michimusica

import com.ainalluna.michimusica.security.readBoundedText
import com.ainalluna.michimusica.podcasts.*

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.lifecycle.lifecycleScope
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.ainalluna.michimusica.library.MarkdownPlaylist
import com.ainalluna.michimusica.library.MusicFolderReader
import com.ainalluna.michimusica.library.AudioCatalog
import com.ainalluna.michimusica.library.AudioSection
import com.ainalluna.michimusica.library.episodeResumePosition
import com.ainalluna.michimusica.library.Song
import com.ainalluna.michimusica.library.deleteSongFile
import com.ainalluna.michimusica.library.removedSongIndices
import com.ainalluna.michimusica.library.PendingDeletion
import com.ainalluna.michimusica.library.QueuedSong
import com.ainalluna.michimusica.library.DeletionFailure
import com.ainalluna.michimusica.library.UNDO_DELETION_MILLIS
import com.ainalluna.michimusica.library.removedWithIndices
import com.ainalluna.michimusica.library.restoreRemoved
import com.ainalluna.michimusica.library.deletionMessage
import com.ainalluna.michimusica.library.deletionFailureMessage
import com.ainalluna.michimusica.ui.LibraryTags
import com.ainalluna.michimusica.ui.closeNowPlayingAfterSongVanished
import com.ainalluna.michimusica.tags.SimilarSongs
import com.ainalluna.michimusica.tags.TagEditorSheet
import com.ainalluna.michimusica.tags.TagFilter
import com.ainalluna.michimusica.tags.TagFilterRules
import com.ainalluna.michimusica.tags.TagFilterSheet
import com.ainalluna.michimusica.tags.TagKind
import com.ainalluna.michimusica.tags.TagOrigin
import com.ainalluna.michimusica.tags.TagSource
import com.ainalluna.michimusica.tags.TagVocabulary
import com.ainalluna.michimusica.tags.TagsRepository
import com.ainalluna.michimusica.tags.tagKey
import com.ainalluna.michimusica.tags.DynamicList
import com.ainalluna.michimusica.tags.TagAiPanel
import com.ainalluna.michimusica.tags.TagsSettingsSheet
import com.ainalluna.michimusica.tags.AiPlaylistSheet
import com.ainalluna.michimusica.tags.rememberTagsAiController
import com.ainalluna.michimusica.lists.AddToListDialog
import com.ainalluna.michimusica.lists.PlaylistDocument
import com.ainalluna.michimusica.lists.PlaylistEditorSheet
import com.ainalluna.michimusica.lists.PlaylistStorage
import com.ainalluna.michimusica.ui.ListAction
import com.ainalluna.michimusica.ui.ListAddActions
import androidx.media3.common.C
import com.ainalluna.michimusica.lyrics.LyricsScreen
import com.ainalluna.michimusica.lyrics.keepScreenOnForLyrics
import com.ainalluna.michimusica.playback.PlaybackService
import com.ainalluna.michimusica.playback.canAdvanceTrack
import com.ainalluna.michimusica.playback.advanceTrack
import com.ainalluna.michimusica.ui.MichiSkin
import com.ainalluna.michimusica.ui.MichiTheme
import com.ainalluna.michimusica.ui.MichiArtwork
import com.ainalluna.michimusica.ui.MichiFace
import com.ainalluna.michimusica.ui.MichiIcon
import com.ainalluna.michimusica.ui.MichiIconType
import com.ainalluna.michimusica.ui.LibraryHome
import com.ainalluna.michimusica.ui.LibraryNotice
import com.ainalluna.michimusica.ui.HomeMiniPlayer
import com.ainalluna.michimusica.ui.HomeNavigation
import com.ainalluna.michimusica.ui.ListsHome
import com.ainalluna.michimusica.ui.PlaylistCollection
import com.ainalluna.michimusica.ui.PlayerHome
import com.ainalluna.michimusica.youtube.YouTubeScreen
import com.ainalluna.michimusica.youtube.rememberYouTubeSearchController
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import java.text.Normalizer

private const val PREFS = "michi_preferences"
private const val PREF_FOLDER = "music_folder_uri"
private const val PREF_PLAYLIST = "playlist_uri"
private const val PREF_PLAYLISTS = "playlist_uris"
private const val PREF_SKIN = "skin"
private const val PREF_LAST_SONG = "last_song_id"
private const val PREF_LAST_POSITION = "last_song_position"
private const val PREF_LAST_PLAYLIST = "last_playlist_uri"

private enum class Destination(val label: String, val icon: MichiIconType) {
    MUSIC("Biblioteca", MichiIconType.MUSIC),
    SEARCH("Buscar", MichiIconType.SEARCH),
    PLAYLISTS("Listas", MichiIconType.PLAYLIST),
}

private data class PlayerState(
    val index: Int = 0, val playing: Boolean = false, val shuffle: Boolean = false,
    val repeatOne: Boolean = false, val position: Long = 0, val duration: Long = 0,
    val engaged: Boolean = false, val buffering: Boolean = false, val failed: Boolean = false,
)

private data class SavedPlaylist(val uri: Uri, val name: String, val songCount: Int, val missingCount: Int, val artworkSongs: List<Song> = emptyList(),
                                 val editable: Boolean = false, val dynamic: Boolean = false)
/** Lista propia abierta en el editor; `uri` nula = lista nueva aún sin archivo. */
private data class ListEditorState(val uri: Uri?, val name: String, val entries: List<String>)
private data class ResumeListening(val song: Song, val positionMs: Long, val sourceUri: Uri?)
private data class PendingRestore(val songId: String, val positionMs: Long, val play: Boolean, val advance: Boolean, val sourceUri: Uri?)
private data class ResolvedSource(val title: String, val songs: List<Song>)

/** Posición de cada pista en la ronda de Azar de la cola actual; vacío si no hay cola. Sirve de desempate en «Parecidas». */
private fun shuffleOrder(player: Player?): Map<String, Int> {
    if (player == null || player.mediaItemCount == 0) return emptyMap()
    val timeline = player.currentTimeline
    val order = HashMap<String, Int>()
    var index = timeline.getFirstWindowIndex(true)
    var position = 0
    while (index != C.INDEX_UNSET && position < player.mediaItemCount) {
        order[player.getMediaItemAt(index).mediaId] = position++
        index = timeline.getNextWindowIndex(index, Player.REPEAT_MODE_OFF, true)
    }
    return order
}

/** Resuelve una fuente `michi://tags/...` sobre la música disponible. `null` si ya no existe lo que referencia. */
private fun resolveTagSource(source: TagSource, music: List<Song>, tagsOf: (Song) -> Set<String>, tags: TagsRepository, player: Player?): ResolvedSource? = when (source) {
    is TagSource.Filter -> ResolvedSource(TagFilterRules.describe(source.filter), TagFilterRules.apply(source.filter, music, tagsOf))
    is TagSource.Dynamic -> tags.list(source.listId)?.let { ResolvedSource(it.name, TagFilterRules.apply(it.filter, music, tagsOf)) }
    is TagSource.Similar -> music.firstOrNull { it.id == source.songId }?.let { seed ->
        val queueOrder = shuffleOrder(player)
        val fallback = SimilarSongs.seededOrder(seed.id, music.map(Song::id))
        ResolvedSource("Parecidas a ${seed.title}", SimilarSongs.similar(seed, tagsOf(seed), music, tagsOf,
            tieBreak = { queueOrder[it.id] ?: (1_000_000 + (fallback[it.id] ?: 0)) }))
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Configure insets before the window's first draw, including asynchronous cache hydration.
        enableEdgeToEdge()
        var initialContentReady = false
        val content = findViewById<android.view.View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : android.view.ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (!initialContentReady) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
        lifecycleScope.launch {
            val initial = withContext(Dispatchers.IO) {
                runCatching { PodcastRepository.get(applicationContext).load() }
                val folder = getSharedPreferences(PREFS, MODE_PRIVATE).getString(PREF_FOLDER, null)?.toUri()
                val cached = if (folder != null && contentResolver.persistedUriPermissions.any { it.uri == folder && it.isReadPermission })
                    MusicFolderReader.cached(applicationContext, folder) else null
                InitialLibrary(folder, cached?.let { PodcastRepository.get(applicationContext).decorate(it) })
            }
            setContent { MichiApp(initial) }
            initialContentReady = true
        }
    }
}

private data class InitialLibrary(val folder: Uri?, val songs: List<Song>?)

@Composable
private fun MichiApp(initial: InitialLibrary) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }
    var skinName by rememberSaveable { mutableStateOf(preferences.getString(PREF_SKIN, "midnight") ?: "midnight") }
    val skin = if (skinName == "midnight") MichiSkin.MIDNIGHT else MichiSkin.ROSE
    SideEffect {
        val style = if (skin == MichiSkin.MIDNIGHT) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        (context as? ComponentActivity)?.enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
    }
    val catalog = remember { AudioCatalog(context) }
    var podcastIds by remember { mutableStateOf(catalog.podcastIds()) }
    // Etiquetas (MMA-046): estado compartido con la carpeta; las sugerencias sin confirmar se distinguen en la hoja.
    val tagsRepo = remember { TagsRepository.get(context) }
    val tagsState by tagsRepo.state.collectAsState()
    val tagsError by tagsRepo.error.collectAsState()
    val podcastShared by PodcastRepository.get(context).state.collectAsState()
    val tagsOf: (Song) -> Set<String> = remember(tagsState, podcastShared) {
        { song -> tagsState.songs[tagKey(song.filename)]?.codes
            ?: podcastShared.downloads.firstOrNull { it.uri == song.id }?.showUrl?.let { url -> tagsState.shows[url]?.codes }
            ?: emptySet() }
    }
    var editingTags by remember { mutableStateOf<Song?>(null) }
    var filterSheet by remember { mutableStateOf(false) }
    var saveListSheet by remember { mutableStateOf(false) }
    var previousSourceUri by remember { mutableStateOf<Uri?>(null) }
    var listEditor by remember { mutableStateOf<ListEditorState?>(null) }
    var listsBusy by remember { mutableStateOf(false) }
    var listsError by remember { mutableStateOf<String?>(null) }
    var addToListSong by remember { mutableStateOf<Song?>(null) }
    var renamingList by remember { mutableStateOf<DynamicList?>(null) }
    val aiController = rememberTagsAiController(tagsRepo)
    var tagsSettings by remember { mutableStateOf(false) }
    var aiPlaylist by remember { mutableStateOf(false) }
    var editingShow by remember { mutableStateOf<Pair<String, String>?>(null) } // url a título
    val currentActivity = androidx.activity.compose.LocalActivity.current
    var section by rememberSaveable { mutableStateOf(if (currentActivity?.intent?.getBooleanExtra("podcast_news", false) == true) AudioSection.PODCASTS else AudioSection.MUSIC) }
    DisposableEffect(catalog) {
        val listener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "podcasts") podcastIds = catalog.podcastIds()
        }
        catalog.preferences.registerOnSharedPreferenceChangeListener(listener)
        onDispose { catalog.preferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    val library = remember { mutableStateListOf<Song>().apply { addAll(initial.songs.orEmpty()) } }
    val songs = remember { mutableStateListOf<Song>().apply {
        addAll(initial.songs.orEmpty().filter { (it.id in podcastIds) == (section == AudioSection.PODCASTS) })
    } }
    var folderUri by remember { mutableStateOf(preferences.getString(PREF_FOLDER, null)?.toUri()) }
    var playlistUri by remember { mutableStateOf(preferences.getString(PREF_PLAYLIST, null)?.toUri()) }
    var folderRevision by remember { mutableIntStateOf(0) }
    var playlistRevision by remember { mutableIntStateOf(0) }
    var playlistName by remember { mutableStateOf<String?>(null) }
    val savedPlaylists = remember { mutableStateListOf<SavedPlaylist>() }
    var listsLoading by remember { mutableStateOf(true) }
    var pendingResume by remember { mutableStateOf<PendingRestore?>(null) }
    var restoreRevision by remember { mutableIntStateOf(0) }
    var loadedSourceUri by remember { mutableStateOf<Uri?>(null) }
    var loading by remember { mutableStateOf(initial.folder != null && initial.songs == null) }
    var libraryLoaded by remember { mutableStateOf(false) }
    var loadedFolder by remember { mutableStateOf(initial.folder) }
    var forceFolderRead by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<LibraryNotice?>(null) }
    var controller by remember { mutableStateOf<MediaController?>(null) }
    val deletionScope = rememberCoroutineScope()
    // Borrado con «Deshacer» (B-039, D-019): las pistas se esconden al momento y el archivo se borra al cerrarse la barra.
    var pendingDeletion by remember { mutableStateOf<PendingDeletion?>(null) }
    var deletionFailure by remember { mutableStateOf<DeletionFailure?>(null) }
    var hiddenIds by remember { mutableStateOf(emptySet<String>()) }
    var deletionToken by remember { mutableIntStateOf(0) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            preferences.edit { putString(PREF_FOLDER, uri.toString()) }
            if (folderUri != uri) { playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) } }
            folderUri = uri; folderRevision++
        }.onFailure { notice = LibraryNotice("Android no pudo conservar el acceso. Vuelve a elegir la carpeta.", needsFolder = true) }
    }
    val playlistPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            val stored = preferences.getStringSet(PREF_PLAYLISTS, emptySet()).orEmpty().toMutableSet().apply { add(uri.toString()) }
            playlistUri = uri; playlistRevision++
            preferences.edit { putString(PREF_PLAYLIST, uri.toString()); putStringSet(PREF_PLAYLISTS, stored) }
        }.onFailure { notice = LibraryNotice("No pude conservar el acceso a esa lista.") }
    }

    DisposableEffect(Unit) {
        val future: ListenableFuture<MediaController> = MediaController.Builder(
            context, SessionToken(context, ComponentName(context, PlaybackService::class.java)),
        ).buildAsync()
        future.addListener({ runCatching { future.get() }.onSuccess { controller = it } }, ContextCompat.getMainExecutor(context))
        onDispose { controller = null; MediaController.releaseFuture(future) }
    }

    LaunchedEffect(folderUri, folderRevision) {
        val uri = folderUri ?: return@LaunchedEffect
        libraryLoaded = false
        if (loadedFolder != uri) { library.clear(); songs.clear(); loadedFolder = uri }
        notice = null
        val cached = withContext(Dispatchers.IO) {
            if (context.contentResolver.persistedUriPermissions.any { it.uri == uri && it.isReadPermission })
                MusicFolderReader.cached(context, uri) else null
        }
            if (cached != null) { library.clear(); library.addAll(PodcastRepository.get(context).decorate(cached).filterNot { it.id in hiddenIds }) }
        loading = library.isEmpty()
        val force = forceFolderRead
        forceFolderRead = false
        runCatching { withContext(Dispatchers.IO) { PodcastRepository.get(context).decorate(MusicFolderReader.read(context, uri, force)) } }.onSuccess { read ->
            // Lo que espera a «Deshacer» sigue en la carpeta, pero no se enseña (B-039).
            val found = read.filterNot { it.id in hiddenIds }
            library.clear(); library.addAll(found)
            // Igualar el volumen (B-041): mide en segundo plano lo que aún no tiene medida.
            if (preferences.getBoolean(com.ainalluna.michimusica.playback.PREF_NORMALIZE_VOLUME, true))
                com.ainalluna.michimusica.playback.LoudnessScanner.request(context, found.map { it.id })
            if (found.isEmpty()) {
                playlistUri = null; playlistName = null; pendingResume = null
                preferences.edit { remove(PREF_PLAYLIST) }
            }
            if (playlistUri == null) { songs.clear(); songs.addAll(found.filter { (it.id in podcastIds) == (section == AudioSection.PODCASTS) }); loadedSourceUri = null }
            libraryLoaded = true
            val previousId = preferences.getString(PREF_LAST_SONG, null)
            if (previousId != null && read.none { it.id == previousId }) {
                preferences.edit { remove(PREF_LAST_SONG); remove(PREF_LAST_POSITION); remove(PREF_LAST_PLAYLIST) }
                if (found.isNotEmpty()) notice = LibraryNotice("La última canción ya no está en esta carpeta. Elige otra para escuchar.")
            }
        }.onFailure {
            if (it is CancellationException) throw it
            notice = LibraryNotice("Ya no puedo leer esa carpeta. Elígela de nuevo.", needsFolder = true)
        }
        loading = false
    }

    LaunchedEffect(folderUri, folderRevision) {
        val uri = folderUri ?: return@LaunchedEffect
        runCatching { tagsRepo.load(uri) }.onFailure { if (it is CancellationException) throw it }
    }
    LaunchedEffect(tagsError) { tagsError?.let { notice = LibraryNotice(it) } }

    LaunchedEffect(library.toList(), playlistUri, playlistRevision, section, podcastIds, tagsState) {
        if (section == AudioSection.PODCASTS || playlistUri == null) {
            songs.clear(); songs.addAll(library.filter { (it.id in podcastIds) == (section == AudioSection.PODCASTS) })
            loadedSourceUri = if (section == AudioSection.PODCASTS) null else playlistUri
            return@LaunchedEffect
        }
        val uri = playlistUri ?: return@LaunchedEffect
        if (library.isEmpty()) return@LaunchedEffect
        if (TagSource.isTagSource(uri.toString())) {
            // Fuente por etiquetas: se resuelve en memoria, sin abrir documentos. Mismos fallbacks que una lista Markdown.
            val music = library.filterNot { it.id in podcastIds }
            val source = TagSource.parse(uri.toString())
            val resolved = source?.let { resolveTagSource(it, music, tagsOf, tagsRepo, controller) }
            val restoring = pendingResume
            when {
                resolved == null || resolved.songs.isEmpty() -> {
                    songs.clear(); songs.addAll(music); playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) }
                    loadedSourceUri = null; pendingResume = restoring?.copy(sourceUri = null); previousSourceUri = null
                    notice = LibraryNotice(if (source is TagSource.Similar) "Aún hay pocas canciones etiquetadas como esa. Etiqueta más o prueba con un filtro."
                        else "Ninguna canción coincide con esas etiquetas. Se muestra toda tu música.")
                }
                restoring != null && resolved.songs.none { it.id == restoring.songId } -> {
                    songs.clear(); songs.addAll(music); playlistUri = null; playlistName = null; loadedSourceUri = null
                    preferences.edit { remove(PREF_PLAYLIST) }
                    pendingResume = restoring.copy(sourceUri = null)
                    notice = LibraryNotice("La canción ya no está en esa selección. Puedes retomarla desde Biblioteca.")
                }
                else -> { songs.clear(); songs.addAll(resolved.songs); playlistName = resolved.title; loadedSourceUri = uri }
            }
            return@LaunchedEffect
        }
        runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readBoundedText(1_000_000) } ?: error("No se pudo abrir")
            require(text.length <= 300_000); MarkdownPlaylist.resolve(text, library).let { it.copy(songs = it.songs.filterNot { song -> song.id in podcastIds }) }
        }.onSuccess { result ->
            if (result.entries.isEmpty() || result.songs.isEmpty()) {
                songs.clear(); songs.addAll(library.filterNot { it.id in podcastIds }); playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) }
                loadedSourceUri = null
                pendingResume = pendingResume?.copy(sourceUri = null)
                notice = LibraryNotice("La lista no contiene canciones disponibles. Se muestra toda tu música.")
            } else {
                val restoring = pendingResume
                if (restoring != null && result.songs.none { it.id == restoring.songId }) {
                    songs.clear(); songs.addAll(library.filterNot { it.id in podcastIds }); playlistUri = null; playlistName = null; loadedSourceUri = null
                    preferences.edit { remove(PREF_PLAYLIST) }
                    pendingResume = restoring.copy(sourceUri = null)
                    notice = LibraryNotice("La canción ya no está en esa lista. Puedes retomarla desde Biblioteca.")
                } else {
                    songs.clear(); songs.addAll(result.songs); playlistName = result.title.ifBlank { "Playlist Markdown" }; loadedSourceUri = uri
                }
            }
        }.onFailure {
            songs.clear(); songs.addAll(library.filterNot { it.id in podcastIds }); playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) }
            loadedSourceUri = null
            pendingResume = pendingResume?.copy(sourceUri = null)
            notice = LibraryNotice("No pude abrir esa lista. Se muestra toda tu música.")
        }
    }

    LaunchedEffect(library.toList(), playlistRevision, podcastIds) {
        if (library.isEmpty()) { savedPlaylists.clear(); listsLoading = false; return@LaunchedEffect }
        listsLoading = true
        val snapshot = library.toList()
        val storedUris = preferences.getStringSet(PREF_PLAYLISTS, emptySet()).orEmpty()
            .toMutableSet().apply { playlistUri?.let { add(it.toString()) } }
            .filterNot { TagSource.isTagSource(it) } // las fuentes por etiquetas no son documentos
        val listsFolder = folderUri
        try {
        val summaries = withContext(Dispatchers.IO) {
            // Documentos creados por Michi en «Michi Listas»: los únicos que se pueden editar desde la app.
            val editable = listsFolder?.let { folder -> runCatching { PlaylistStorage.documents(context, folder).map { it.uri.toString() }.toSet() }.getOrDefault(emptySet()) }.orEmpty()
            storedUris.mapNotNull { raw ->
            runCatching {
                val uri = raw.toUri()
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readBoundedText(1_000_000) } ?: return@runCatching null
                val result = MarkdownPlaylist.resolve(text.take(300_000), snapshot).let { it.copy(songs = it.songs.filterNot { song -> song.id in podcastIds }) }
                if (result.songs.isEmpty() && raw !in editable) return@runCatching null
                SavedPlaylist(
                    uri = uri,
                    name = result.title.ifBlank { DocumentFile.fromSingleUri(context, uri)?.name?.substringBeforeLast('.') ?: "Playlist Markdown" },
                    songCount = result.songs.size,
                    missingCount = result.missing.size,
                    artworkSongs = result.songs.take(4),
                    editable = raw in editable,
                )
            }.getOrNull()
        }.sortedBy { it.name.lowercase() } }
        savedPlaylists.clear(); savedPlaylists.addAll(summaries)
        } finally { listsLoading = false }
    }

    // Browsing never replaces the service queue. Only explicit playback does.
    LaunchedEffect(controller, library.toList(), loading, libraryLoaded) {
        val player = controller ?: return@LaunchedEffect
        if (!libraryLoaded || loading) return@LaunchedEffect
        val available = library.map(Song::id).toSet()
        for (index in player.mediaItemCount - 1 downTo 0) {
            if (player.getMediaItemAt(index).mediaId !in available) {
                if (index == player.currentMediaItemIndex) player.pause()
                player.removeMediaItem(index)
            }
        }
    }
    LaunchedEffect(controller, pendingResume, loadedSourceUri, songs.toList(), section) {
        val request = pendingResume ?: return@LaunchedEffect
        val player = controller ?: return@LaunchedEffect
        if (request.sourceUri != loadedSourceUri) return@LaunchedEffect
        val index = songs.indexOfFirst { it.id == request.songId }
        if (index < 0) return@LaunchedEffect
        player.setMediaItems(songs.map { it.asMediaItem(if (section == AudioSection.PODCASTS) "Podcasts" else playlistName ?: "Música", request.sourceUri) }, index, request.positionMs)
        if (section == AudioSection.PODCASTS) { player.shuffleModeEnabled = false; player.repeatMode = Player.REPEAT_MODE_OFF }
        player.prepare()
        if (request.advance) player.advanceTrack()
        player.playWhenReady = request.play
        restoreRevision++
        pendingResume = null
    }

    val resume = remember(library.toList(), podcastIds, preferences.getString(PREF_LAST_SONG, null), preferences.getLong(PREF_LAST_POSITION, 0L)) {
        val songId = preferences.getString(PREF_LAST_SONG, null)
        val position = preferences.getLong(PREF_LAST_POSITION, 0L)
        val song = library.firstOrNull { it.id == songId }
        if (song != null) {
            ResumeListening(song, resumePosition(if (song.id in podcastIds) catalog.position(song.id) else position, song.durationMs), if (song.id in podcastIds) null else preferences.getString(PREF_LAST_PLAYLIST, null)?.toUri())
        } else null
    }

    // ---- Fuentes por etiquetas: filtro activo, Parecidas y hojas (MMA-046) ----
    fun selectSource(uri: Uri?) {
        section = AudioSection.MUSIC
        if (uri == null) {
            playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) }
            loadedSourceUri = null
            songs.clear(); songs.addAll(library.filterNot { it.id in podcastIds })
        } else {
            playlistUri = uri; playlistRevision++; preferences.edit { putString(PREF_PLAYLIST, uri.toString()) }
        }
    }
    val musicLibrary = remember(library.toList(), podcastIds) { library.filterNot { it.id in podcastIds } }
    val activeSource = remember(playlistUri, section) { if (section == AudioSection.MUSIC) TagSource.parse(playlistUri?.toString()) else null }
    val activeFilter = (activeSource as? TagSource.Filter)?.filter
    fun applyFilter(next: TagFilter) { if (next.isEmpty) selectSource(null) else selectSource(TagSource.Filter(next).encode().toUri()) }
    val libraryTags = LibraryTags(
        tagsOf = tagsOf,
        topCodes = remember(musicLibrary, tagsState) { TagFilterRules.topCodes(musicLibrary, tagsOf, TagKind.MUSIC) },
        counts = remember(musicLibrary, tagsState, activeFilter) { TagFilterRules.counts(musicLibrary, tagsOf, activeFilter ?: TagFilter(), TagKind.MUSIC) },
        activeFilter = activeFilter,
        headline = when (activeSource) {
            is TagSource.Filter -> TagFilterRules.headline(activeSource.filter, songs.size, musicLibrary.size)
            is TagSource.Similar -> "Por ánimo y energía parecidos"
            is TagSource.Dynamic -> "${songs.size} de ${musicLibrary.size} · ${playlistName ?: "Lista por etiqueta"}"
            null -> null
        },
        similarBanner = if (activeSource is TagSource.Similar) "${playlistName ?: "Parecidas"} · ${songs.size} ${if (songs.size == 1) "canción" else "canciones"}" else null,
        showRowTags = activeSource is TagSource.Similar,
        onToggle = { code -> applyFilter(TagFilter(TagVocabulary.toggle(activeFilter?.codes.orEmpty(), code))) },
        onOpenFilter = { filterSheet = true },
        onSaveFilterAsList = if (activeFilter != null && !activeFilter.untagged) { { saveListSheet = true } } else null,
        onCloseSimilar = {
            val back = previousSourceUri; previousSourceUri = null
            if (back == null || TagSource.parse(back.toString()) is TagSource.Similar) selectSource(null) else selectSource(back)
        },
        onTags = { editingTags = it },
        onSimilar = { target -> if (activeSource !is TagSource.Similar) previousSourceUri = playlistUri; selectSource(TagSource.Similar(target.id).encode().toUri()) },
        onAddToList = { addToListSong = it },
        showTagsOf = { url -> tagsState.shows[url]?.codes.orEmpty() },
        onEditShowTags = { url, title -> editingShow = url to title },
        onOpenSettings = { tagsSettings = true },
    )

    // ---- Listas propias (Markdown en «Michi Listas») y listas por etiqueta (MMA-046) ----
    val listsScope = rememberCoroutineScope()
    val dynamicLists = remember(musicLibrary, tagsState) {
        tagsState.lists.map { list ->
            val matched = TagFilterRules.apply(list.filter, musicLibrary, tagsOf)
            SavedPlaylist(TagSource.Dynamic(list.id).encode().toUri(), list.name, matched.size, 0, matched.take(4), dynamic = true)
        }
    }
    fun registerPlaylist(uri: Uri, replacing: Uri? = null) {
        val stored = preferences.getStringSet(PREF_PLAYLISTS, emptySet()).orEmpty().toMutableSet()
        if (replacing != null) stored.remove(replacing.toString())
        stored.add(uri.toString())
        preferences.edit { putStringSet(PREF_PLAYLISTS, stored) }
        if (replacing != null && playlistUri == replacing) { playlistUri = uri; preferences.edit { putString(PREF_PLAYLIST, uri.toString()) } }
        playlistRevision++
    }
    fun listsFailure(failure: Throwable, fallback: String): String =
        if (failure is SecurityException) "Android ha retirado el permiso de la carpeta. Vuelve a elegirla en Ajustes." else failure.message ?: fallback
    fun openListEditor(uri: Uri?, initialEntries: List<String> = emptyList()) {
        if (uri == null) { listEditor = ListEditorState(null, "", initialEntries); return }
        listsScope.launch {
            runCatching { withContext(Dispatchers.IO) { PlaylistDocument.entries(PlaylistStorage.read(context, uri), library.map(Song::filename)) } }
                .onSuccess { listEditor = ListEditorState(uri, it.title.ifBlank { DocumentFile.fromSingleUri(context, uri)?.name?.substringBeforeLast('.').orEmpty() }, it.all) }
                .onFailure { if (it is CancellationException) throw it; notice = LibraryNotice(listsFailure(it, "No pude abrir esa lista para editarla.")) }
        }
    }
    fun saveListEditor(state: ListEditorState, name: String, entries: List<String>) {
        val folder = folderUri ?: run { notice = LibraryNotice("Elige una carpeta de música para guardar listas.", needsFolder = true); return }
        listsBusy = true; listsError = null
        listsScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val markdown = PlaylistDocument.render(name, entries)
                if (state.uri == null) PlaylistStorage.create(context, folder, name, markdown)
                else { PlaylistStorage.write(context, state.uri, markdown); PlaylistStorage.rename(context, folder, state.uri, name) to PlaylistDocument.safeListName(name) }
            } }.onSuccess { (uri, finalName) ->
                registerPlaylist(uri, replacing = state.uri)
                listEditor = null
                notice = LibraryNotice("Lista «$finalName» guardada en Michi Listas.")
            }.onFailure { if (it is CancellationException) throw it; listsError = listsFailure(it, "No se pudo guardar la lista.") }
            listsBusy = false
        }
    }
    fun addSongToList(song: Song, target: SavedPlaylist) {
        listsScope.launch {
            runCatching { withContext(Dispatchers.IO) {
                val entries = PlaylistDocument.entries(PlaylistStorage.read(context, target.uri), library.map(Song::filename))
                if (entries.all.any { it.equals(song.filename, ignoreCase = true) }) false
                else { PlaylistStorage.write(context, target.uri, PlaylistDocument.render(entries.title.ifBlank { target.name }, entries.all + song.filename)); true }
            } }.onSuccess { added ->
                if (added) playlistRevision++
                notice = LibraryNotice(if (added) "«${song.title}» añadida a ${target.name}." else "«${song.title}» ya está en ${target.name}.")
            }.onFailure { if (it is CancellationException) throw it; notice = LibraryNotice(listsFailure(it, "No se pudo añadir la canción a la lista.")) }
            addToListSong = null
        }
    }
    fun exportToMarkdown(name: String, filenames: List<String>, successNotice: (String) -> String) {
        val folder = folderUri ?: run { notice = LibraryNotice("Elige una carpeta de música para guardar listas.", needsFolder = true); return }
        if (filenames.isEmpty()) { notice = LibraryNotice("La lista no tiene canciones disponibles ahora mismo."); return }
        listsScope.launch {
            runCatching { withContext(Dispatchers.IO) { PlaylistStorage.create(context, folder, name, PlaylistDocument.render(name, filenames)) } }
                .onSuccess { (uri, finalName) -> registerPlaylist(uri); notice = LibraryNotice(successNotice(finalName)) }
                .onFailure { if (it is CancellationException) throw it; notice = LibraryNotice(listsFailure(it, "No se pudo crear la lista.")) }
        }
    }
    fun onListAction(target: SavedPlaylist, action: ListAction) {
        val dynamic = if (target.dynamic) (TagSource.parse(target.uri.toString()) as? TagSource.Dynamic)?.let { tagsRepo.list(it.listId) } else null
        when (action) {
            ListAction.EDIT -> openListEditor(target.uri)
            ListAction.RENAME -> renamingList = dynamic
            ListAction.REMOVE -> dynamic?.let { list ->
                tagsRepo.removeList(list.id)
                if (playlistUri == target.uri) selectSource(null)
                notice = LibraryNotice("Lista «${list.name}» quitada. Las etiquetas de tus canciones no cambian.")
            }
            ListAction.EXPORT -> dynamic?.let { list ->
                exportToMarkdown(list.name, TagFilterRules.apply(list.filter, musicLibrary, tagsOf).map(Song::filename)) { "Exportada como «$it.md» en Michi Listas. La verás en Tus listas." }
            }
            ListAction.DUPLICATE -> listsScope.launch {
                runCatching { withContext(Dispatchers.IO) { PlaylistDocument.entries(PlaylistStorage.read(context, target.uri), library.map(Song::filename)) } }
                    .onSuccess { exportToMarkdown(it.title.ifBlank { target.name }, it.all) { "Copia «$it» creada en Michi Listas. Ya puedes editarla." } }
                    .onFailure { if (it is CancellationException) throw it; notice = LibraryNotice(listsFailure(it, "No pude leer esa lista.")) }
            }
        }
    }
    val listAddActions = ListAddActions(
        onFromFilter = { saveListSheet = true },
        onNewList = { openListEditor(null) },
        onAskAi = if (aiController.hasKey) { { aiPlaylist = true } } else null, aiHint = "Añade tu clave de OpenAI en Ajustes › Etiquetas e IA",
        onImport = { playlistPicker.launch(arrayOf("text/markdown", "text/plain")) },
    )

    // Borra de verdad los archivos de un borrado pendiente. Solo actúa una vez por borrado.
    fun commitDeletion(pending: PendingDeletion) {
        if (pendingDeletion?.token != pending.token) return
        pendingDeletion = null
        val ids = pending.removed.map { it.value.id }.toSet()
        deletionScope.launch {
            // Una vez decidido, se termina aunque la pantalla se cierre.
            withContext(NonCancellable) {
                val failed = mutableListOf<IndexedValue<Song>>()
                var reason: Throwable? = null
                withContext(Dispatchers.IO) {
                    pending.removed.forEach { entry ->
                        runCatching { deleteSongFile(context, pending.folder, entry.value.uri) }.onFailure {
                            // Si el archivo ya no existe, el resultado es el que se pedía.
                            val gone = runCatching { DocumentFile.fromSingleUri(context, entry.value.uri)?.exists() != true }.getOrDefault(false)
                            if (!gone) { failed += entry; if (reason == null) reason = it }
                        }
                    }
                    val deleted = ids - failed.map { it.value.id }.toSet()
                    deleted.forEach { id -> runCatching { MusicFolderReader.forget(context, pending.folder, id) } }
                    // El episodio vuelve a ofrecer «Descargar» en su programa.
                    if (deleted.isNotEmpty()) runCatching {
                        PodcastRepository.get(context).update { state -> state.copy(downloads = state.downloads.map { if (it.uri in deleted) it.copy(status = "missing", uri = "") else it }) }
                    }
                }
                val failedIds = failed.map { it.value.id }.toSet()
                (ids - failedIds).forEach { id ->
                    if (pendingResume?.songId == id) pendingResume = null
                    if (preferences.getString(PREF_LAST_SONG, null) == id) preferences.edit {
                        remove(PREF_LAST_SONG); remove(PREF_LAST_POSITION); remove(PREF_LAST_PLAYLIST)
                    }
                    catalog.forget(id)
                }
                if (failed.isNotEmpty() && folderUri == pending.folder) restoreRemoved(library, failed.filter { entry -> library.none { it.id == entry.value.id } })
                hiddenIds = hiddenIds - ids
                if (failedIds.size < ids.size) playlistRevision++
                if (failed.isNotEmpty()) deletionFailure = DeletionFailure(pending.token, failed.map { it.value }, deletionFailureMessage(failed.map { it.value }, reason))
            }
        }
    }
    // Esconde las pistas, las saca de la cola y deja el borrado a la espera de «Deshacer». No pregunta.
    fun requestDeletion(targets: List<Song>) {
        val folder = folderUri ?: return
        val ids = targets.map { it.id }.toSet()
        val removed = removedWithIndices(library) { it.id in ids }
        if (removed.isEmpty()) return
        pendingDeletion?.let { commitDeletion(it) }
        deletionFailure = null
        val queue = mutableListOf<IndexedValue<QueuedSong>>()
        runCatching { controller?.let { player ->
            if (player.currentMediaItem?.mediaId?.let { it in ids } == true) player.pause()
            for (index in player.mediaItemCount - 1 downTo 0) {
                val item = player.getMediaItemAt(index)
                val song = removed.firstOrNull { it.value.id == item.mediaId }?.value ?: continue
                val extras = item.mediaMetadata.extras
                queue += IndexedValue(index, QueuedSong(song, extras?.getString("source_name"), extras?.getString("playlist_uri")))
                player.removeMediaItem(index)
            }
        } }
        hiddenIds = hiddenIds + ids
        library.removeAll { it.id in ids }; songs.removeAll { it.id in ids }
        deletionToken++
        pendingDeletion = PendingDeletion(deletionToken, folder, removed, queue.reversed(), podcast = removed.all { it.value.id in podcastIds })
    }
    // «Deshacer»: cada pista vuelve a su puesto en la lista y en la cola. El archivo no se ha tocado.
    fun undoDeletion(token: Int) {
        val pending = pendingDeletion?.takeIf { it.token == token } ?: return
        pendingDeletion = null
        hiddenIds = hiddenIds - pending.removed.map { it.value.id }.toSet()
        if (folderUri == pending.folder) restoreRemoved(library, pending.removed.filter { entry -> library.none { it.id == entry.value.id } })
        runCatching { controller?.let { player ->
            pending.queue.forEach { (index, queued) ->
                player.addMediaItem(index.coerceIn(0, player.mediaItemCount), queued.song.asMediaItem(queued.sourceName ?: "Música", queued.playlistUri?.toUri()))
            }
        } }
    }
    // Al salir de Michi no queda ningún borrado a medias: se completa en ese momento.
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_STOP) pendingDeletion?.let { commitDeletion(it) }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    MichiTheme(skin) {
        MichiRoot(
            songs, library, savedPlaylists, controller, folderUri, playlistUri, skin, playlistName, resume,
            loading = loading, listsLoading = listsLoading, notice = notice, artworkRevision = folderRevision, restoreRevision = restoreRevision,
            libraryLoaded = libraryLoaded,
            libraryTags = libraryTags,
            dynamicLists = dynamicLists, listAddActions = listAddActions, onListAction = ::onListAction,
            onDismissNotice = { notice = null; tagsRepo.dismissError() },
            section = section, onSection = { section = it }, podcastIds = podcastIds,
            onClassify = { target ->
                val next = if (target.id in podcastIds) AudioSection.MUSIC else AudioSection.PODCASTS
                // Moving the current audio keeps it playing, but removes the old category's queue.
                controller?.let { player ->
                    if (player.currentMediaItem?.mediaId == target.id) {
                        if (player.mediaItemCount > player.currentMediaItemIndex + 1) player.removeMediaItems(player.currentMediaItemIndex + 1, player.mediaItemCount)
                        if (player.currentMediaItemIndex > 0) player.removeMediaItems(0, player.currentMediaItemIndex)
                        player.shuffleModeEnabled = false
                    } else removedSongIndices(List(player.mediaItemCount) { player.getMediaItemAt(it).mediaId }, target.id).forEach { player.removeMediaItem(it) }
                }
                catalog.classify(target.id, next)
                if (next == AudioSection.PODCASTS && controller?.currentMediaItem?.mediaId == target.id) catalog.savePosition(target.id, controller!!.currentPosition)
            },
            onDeleteSongs = ::requestDeletion,
            pendingDeletion = pendingDeletion, deletionFailure = deletionFailure, hiddenIds = hiddenIds,
            onUndoDeletion = ::undoDeletion, onCommitDeletion = ::commitDeletion, onDismissDeletionFailure = { deletionFailure = null },
            onChooseFolder = { folderPicker.launch(folderUri) },
            onChoosePlaylist = { playlistPicker.launch(arrayOf("text/markdown", "text/plain")) },
            onAllMusic = {
                section = AudioSection.MUSIC
                playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) }
                loadedSourceUri = null
                songs.clear(); songs.addAll(library.filterNot { it.id in podcastIds })
            },
            onSelectPlaylist = { uri ->
                section = AudioSection.MUSIC
                playlistUri = uri; playlistRevision++; preferences.edit { putString(PREF_PLAYLIST, uri.toString()) }
            },
            onResume = { saved, play, advance ->
                section = if (saved.song.id in podcastIds) AudioSection.PODCASTS else AudioSection.MUSIC
                pendingResume = PendingRestore(saved.song.id, saved.positionMs, play, advance, saved.sourceUri)
                if (saved.sourceUri == null) {
                    playlistUri = null; playlistName = null; preferences.edit { remove(PREF_PLAYLIST) }
                    loadedSourceUri = null
                    songs.clear(); songs.addAll(library.filterNot { it.id in podcastIds })
                } else {
                    playlistUri = saved.sourceUri; playlistRevision++; preferences.edit { putString(PREF_PLAYLIST, saved.sourceUri.toString()) }
                }
            },
            onRefresh = { forceFolderRead = true; folderRevision++ },
            onDownloaded = { folderRevision++ },
            onPlayDownloaded = { id ->
                val folder = folderUri ?: error("Elige la carpeta donde guardaste el audio.")
                val player = controller ?: error("El reproductor aún se está preparando. Vuelve a intentarlo.")
                val found = withContext(Dispatchers.IO) {
                    PodcastRepository.get(context).decorate(MusicFolderReader.read(context, folder))
                }
                check(folderUri == folder && controller === player) { "La carpeta ha cambiado. Vuelve a elegir el audio." }
                library.clear(); library.addAll(found.filterNot { it.id in hiddenIds })
                val target = found.firstOrNull { it.id == id }
                    ?: throw java.io.FileNotFoundException("El archivo ya no está en esta carpeta. Vuelve a descargarlo.")
                withContext(Dispatchers.IO) {
                    context.contentResolver.openAssetFileDescriptor(target.uri, "r")?.use { }
                        ?: throw java.io.FileNotFoundException("No puedo abrir el audio descargado. Vuelve a descargarlo.")
                }
                check(folderUri == folder && controller === player) { "La carpeta ha cambiado. Vuelve a elegir el audio." }
                pendingResume = null
                // Cola de pódcast en el orden de «Para escuchar» (D-014).
                val order = PodcastRepository.get(context).state.value.let { podcasts ->
                    com.ainalluna.michimusica.podcasts.listenQueue(podcasts.shows, podcasts.downloads, folder.toString(), catalog::position).map { it.download.uri }
                }
                playDownloadedSong(player, target, found, catalog, order)
                restoreRevision++
            },
            onSkinChange = {
                skinName = if (it == MichiSkin.ROSE) "rose" else "midnight"; preferences.edit { putString(PREF_SKIN, skinName) }
            },
        )
        editingTags?.let { target ->
            val podcast = target.id in podcastIds
            val entry = tagsState.songs[tagKey(target.filename)]
            val pending = entry != null && !entry.confirmed
            TagEditorSheet(
                title = target.title.ifBlank { target.filename },
                subtitle = listOf(target.artist, target.album).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { target.filename },
                kind = if (podcast) TagKind.PODCAST else TagKind.MUSIC,
                current = if (pending) emptySet() else entry?.codes.orEmpty(),
                suggested = if (pending) entry!!.codes else emptySet(),
                onSave = { codes ->
                    val keepAi = entry?.origin == TagOrigin.AI && codes == entry.codes
                    tagsRepo.setSongTags(target.filename, codes, origin = if (keepAi) TagOrigin.AI else TagOrigin.MANUAL, confirmed = true)
                    editingTags = null; aiController.dismissErrors()
                },
                onDismiss = { editingTags = null; aiController.dismissErrors() },
                ai = TagAiPanel(available = aiController.hasKey, running = aiController.suggestingFor == target.filename, error = aiController.suggestError,
                    onSuggest = { aiController.suggestSong(target, if (podcast) TagKind.PODCAST else TagKind.MUSIC) }),
            )
        }
        editingShow?.let { (url, title) ->
            val entry = tagsState.shows[url]
            val pending = entry != null && !entry.confirmed
            val show = podcastShared.shows.firstOrNull { it.url == url }
            TagEditorSheet(
                title = title, subtitle = show?.author?.ifBlank { "Programa seguido" } ?: "Programa seguido", kind = TagKind.PODCAST,
                current = if (pending) emptySet() else entry?.codes.orEmpty(),
                suggested = if (pending) entry!!.codes else emptySet(),
                onSave = { codes ->
                    val keepAi = entry?.origin == TagOrigin.AI && codes == entry.codes
                    tagsRepo.setShowTags(url, codes, origin = if (keepAi) TagOrigin.AI else TagOrigin.MANUAL, confirmed = true)
                    editingShow = null; aiController.dismissErrors()
                },
                onDismiss = { editingShow = null; aiController.dismissErrors() },
                ai = TagAiPanel(available = aiController.hasKey, running = aiController.suggestingFor == url, error = aiController.suggestError,
                    onSuggest = { aiController.suggestShow(url, title, show?.author.orEmpty(), show?.episodes?.firstOrNull()?.description.orEmpty()) }),
            )
        }
        if (tagsSettings) {
            val untagged = TagFilterRules.untaggedCount(musicLibrary, tagsOf)
            TagsSettingsSheet(aiController, untaggedCount = untagged, taggedCount = musicLibrary.size - untagged,
                pending = tagsState.songs.values.filterNot { it.confirmed }.sortedBy { it.name.lowercase() },
                onTagNew = { aiController.tagNew(aiController.pendingFor(musicLibrary, tagsOf)) },
                onReview = { entry -> library.firstOrNull { tagKey(it.filename) == tagKey(entry.name) }?.let { tagsSettings = false; editingTags = it } },
                onConfirmAll = { tagsRepo.confirmAll(); notice = LibraryNotice("Sugerencias confirmadas. Puedes cambiar cualquier etiqueta desde el menú de la canción.") },
                onDiscardAll = { tagsRepo.discardSuggestions(); aiController.forgetUnrecognised(); notice = LibraryNotice("Sugerencias descartadas. Lo etiquetado a mano no cambia; puedes volver a pedir sugerencias.") },
                onDismiss = { tagsSettings = false; aiController.dismissErrors() })
        }
        if (aiPlaylist) AiPlaylistSheet(aiController, musicLibrary.map { it to tagsOf(it) },
            onSave = { name, songs -> aiPlaylist = false; exportToMarkdown(name, songs.map(Song::filename)) { "Lista «$it» guardada en Michi Listas." } },
            onDismiss = { aiPlaylist = false })
        listEditor?.let { state ->
            PlaylistEditorSheet(state.name, state.entries, musicLibrary, listsBusy, listsError,
                onSave = { name, entries -> saveListEditor(state, name, entries) },
                onDismiss = { if (!listsBusy) { listEditor = null; listsError = null } })
        }
        addToListSong?.let { target ->
            val editable = savedPlaylists.filter { it.editable }
            AddToListDialog(target, editable.map { it.uri.toString() to it.name },
                onPick = { id -> editable.firstOrNull { it.uri.toString() == id }?.let { addSongToList(target, it) } },
                onNew = { addToListSong = null; openListEditor(null, listOf(target.filename)) },
                onDismiss = { addToListSong = null })
        }
        renamingList?.let { list ->
            var name by remember(list.id) { mutableStateOf(list.name) }
            AlertDialog(onDismissRequest = { renamingList = null }, title = { Text("Renombrar lista") },
                text = { OutlinedTextField(name, { name = it.take(120) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Nombre") }) },
                confirmButton = { TextButton({ tagsRepo.renameList(list.id, name); renamingList = null }, enabled = name.isNotBlank()) { Text("Guardar") } },
                dismissButton = { TextButton({ renamingList = null }) { Text("Cancelar") } })
        }
        if (filterSheet || saveListSheet) TagFilterSheet(
            kind = TagKind.MUSIC, initial = activeFilter ?: TagFilter(),
            counts = { TagFilterRules.counts(musicLibrary, tagsOf, it, TagKind.MUSIC) },
            matched = { TagFilterRules.apply(it, musicLibrary, tagsOf).size },
            untagged = TagFilterRules.untaggedCount(musicLibrary, tagsOf),
            nounSingular = "canción", nounPlural = "canciones",
            onApply = { filterSheet = false; applyFilter(it) },
            onDismiss = { filterSheet = false; saveListSheet = false },
            saveAsList = saveListSheet,
            onSaveList = { name, filter ->
                val list = tagsRepo.addList(name, filter)
                saveListSheet = false
                notice = LibraryNotice(if (list != null) "Lista «${list.name}» guardada. La encontrarás en Listas, en Por etiqueta." else "No se pudo guardar la lista.")
            },
        )
    }
}

@Composable
private fun MichiRoot(
    songs: List<Song>, library: List<Song>, savedPlaylists: List<SavedPlaylist>, player: Player?, folderUri: Uri?, playlistUri: Uri?, skin: MichiSkin, playlistName: String?, resume: ResumeListening?,
    onChooseFolder: () -> Unit, onChoosePlaylist: () -> Unit, onAllMusic: () -> Unit, onRefresh: () -> Unit,
    onSelectPlaylist: (Uri) -> Unit, onResume: (ResumeListening, Boolean, Boolean) -> Unit,
    onDownloaded: (String) -> Unit, onSkinChange: (MichiSkin) -> Unit,
    onPlayDownloaded: (suspend (String) -> Unit)? = null,
    loading: Boolean, listsLoading: Boolean, notice: LibraryNotice?, artworkRevision: Int, restoreRevision: Int, onDismissNotice: () -> Unit,
    onDeleteSongs: (List<Song>) -> Unit,
    section: AudioSection, onSection: (AudioSection) -> Unit, podcastIds: Set<String>, onClassify: (Song) -> Unit,
    libraryLoaded: Boolean,
    libraryTags: LibraryTags = LibraryTags(),
    dynamicLists: List<SavedPlaylist> = emptyList(),
    listAddActions: ListAddActions? = null,
    onListAction: ((SavedPlaylist, ListAction) -> Unit)? = null,
    pendingDeletion: PendingDeletion? = null, deletionFailure: DeletionFailure? = null, hiddenIds: Set<String> = emptySet(),
    onUndoDeletion: (Int) -> Unit = {}, onCommitDeletion: (PendingDeletion) -> Unit = {}, onDismissDeletionFailure: () -> Unit = {},
) {
    val onDeleteSong: (Song) -> Unit = { onDeleteSongs(listOf(it)) }
    var destination by rememberSaveable { mutableStateOf(Destination.MUSIC) }
    var nowPlaying by rememberSaveable { mutableStateOf(false) }
    var lyricsOpen by rememberSaveable { mutableStateOf(false) }
    // Tocar «Biblioteca» estando ya en ella lleva la lista al principio (B-036).
    var libraryTop by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf(PlayerState()) }
    val searchController = rememberYouTubeSearchController(folderUri, { player?.pause() }, onDownloaded)
    val playbackScope = rememberCoroutineScope()
    val playbackMessages = remember { SnackbarHostState() }
    var downloadPlaybackBusy by remember { mutableStateOf(false) }
    val startDownloadedPlayback by rememberUpdatedState(onPlayDownloaded)
    val playDownloaded: (String) -> Unit = { id ->
        if (!downloadPlaybackBusy && player != null && startDownloadedPlayback != null) {
            downloadPlaybackBusy = true
            searchController.pausePreview()
            playbackScope.launch {
                try {
                    startDownloadedPlayback?.invoke(id)
                    state = state.copy(engaged = true)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    if (failure is java.io.FileNotFoundException) searchController.forgetDownload(id)
                    onDownloaded("")
                    playbackMessages.showSnackbar(if (failure is java.io.FileNotFoundException) failure.message.orEmpty()
                        else "No puedo reproducir ese archivo. Comprueba el acceso a tu carpeta y vuelve a intentarlo.")
                } finally { downloadPlaybackBusy = false }
            }
        }
    }
    val downloadPlaybackReady = player != null && onPlayDownloaded != null && !downloadPlaybackBusy
    val podcastController = rememberPodcastController()
    val podcastState by podcastController.repository.state.collectAsState()
    val onPodcastDownloaded by rememberUpdatedState(onDownloaded)
    val completedPodcasts = podcastState.downloads.filter { it.status == "done" }.map { it.uri }
    LaunchedEffect(completedPodcasts) { if (completedPodcasts.isNotEmpty()) onPodcastDownloaded("") }
    LaunchedEffect(library.toList(), loading, libraryLoaded, folderUri, podcastController.ready, podcastIds) {
        if (libraryLoaded && !loading && folderUri != null && podcastController.ready) podcastController.reconcile(library.toList(), folderUri)
    }
    LaunchedEffect(destination, nowPlaying, state.playing) {
        if (destination != Destination.SEARCH || nowPlaying || state.playing) searchController.pausePreview()
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences(PREFS, Context.MODE_PRIVATE) }

    DisposableEffect(player, restoreRevision) {
        if (player == null) return@DisposableEffect onDispose { }
        // An armed timer also identifies an explicitly selected podcast, including paused at 0:00 after recreation.
        fun refresh() { state = state.copy(index = player.currentMediaItemIndex.coerceAtLeast(0), position = player.currentPosition.coerceAtLeast(0), playing = player.isPlaying, buffering = player.playbackState == Player.STATE_BUFFERING, failed = player.playerError != null, shuffle = player.shuffleModeEnabled, repeatOne = player.repeatMode == Player.REPEAT_MODE_ONE, duration = player.duration.takeIf { it > 0 } ?: 0, engaged = restoreRevision > 0 || com.ainalluna.michimusica.playback.PodcastSleepTimer.state.value.active || hasActiveListeningSession(state.engaged, player.isPlaying, player.currentPosition)) }
        val listener = object : Player.Listener { override fun onEvents(player: Player, events: Player.Events) = refresh() }
        player.addListener(listener); refresh(); onDispose { player.removeListener(listener) }
    }
    LaunchedEffect(player) { while (true) { state = state.copy(position = player?.currentPosition?.coerceAtLeast(0) ?: 0, duration = player?.duration?.takeIf { it > 0 } ?: 0); delay(500) } }
    val song = if (state.engaged) library.firstOrNull { it.id == player?.currentMediaItem?.mediaId } else null
    val visibleSong = song ?: resume?.song
    val visiblePosition = if (song != null) state.position else resume?.positionMs ?: 0L
    BackHandler(nowPlaying || lyricsOpen) { if (lyricsOpen) lyricsOpen = false else nowPlaying = false }
    // Si la pista mostrada deja de existir (borrada desde Ahora suena y sin siguiente), volver a la pantalla de origen (MMA-044).
    var hadVisibleSong by remember { mutableStateOf(false) }
    LaunchedEffect(visibleSong?.id) {
        if (closeNowPlayingAfterSongVanished(hadVisibleSong, visibleSong != null)) { nowPlaying = false; lyricsOpen = false }
        hadVisibleSong = visibleSong != null
    }
    // Modo letras: mantener la pantalla encendida mientras suena la canción (MMA-043).
    val keepScreenOn = keepScreenOnForLyrics(lyricsOpen && song != null, state.playing)
    DisposableEffect(keepScreenOn) {
        val window = (context as? android.app.Activity)?.window
        if (keepScreenOn) window?.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    LaunchedEffect(song?.id, state.position / 5_000L, state.engaged, playlistUri) {
        if (song != null && state.engaged && player?.currentMediaItem?.mediaId == song.id) {
            preferences.edit {
                putString(PREF_LAST_SONG, song.id)
                putLong(PREF_LAST_POSITION, player.currentPosition.coerceAtLeast(0))
                val source = player.currentMediaItem?.mediaMetadata?.extras?.getString("playlist_uri")
                if (source == null) remove(PREF_LAST_PLAYLIST) else putString(PREF_LAST_PLAYLIST, source)
            }
        }
    }

    // Barra con «Deshacer» (B-039, D-019). Si se agota el tiempo, el archivo se borra de verdad.
    val accessibility = androidx.compose.ui.platform.LocalAccessibilityManager.current
    LaunchedEffect(pendingDeletion?.token) {
        val pending = pendingDeletion ?: return@LaunchedEffect
        val millis = accessibility?.calculateRecommendedTimeoutMillis(UNDO_DELETION_MILLIS, containsText = true, containsControls = true) ?: UNDO_DELETION_MILLIS
        val result = kotlinx.coroutines.withTimeoutOrNull(millis) {
            playbackMessages.showSnackbar(DeletionBar(deletionMessage(pending.removed.size, pending.podcast), "Deshacer", millis))
        }
        if (result == SnackbarResult.ActionPerformed) onUndoDeletion(pending.token) else onCommitDeletion(pending)
    }
    LaunchedEffect(deletionFailure?.token) {
        val failure = deletionFailure ?: return@LaunchedEffect
        val result = playbackMessages.showSnackbar(DeletionBar(failure.message, "Reintentar", 0))
        if (result == SnackbarResult.ActionPerformed) onDeleteSongs(failure.songs) else onDismissDeletionFailure()
    }

    if (folderUri == null) { OnboardingScreen(onChooseFolder); return }
    Scaffold(
        modifier = Modifier.imePadding(),
        snackbarHost = { SnackbarHost(playbackMessages) { MichiSnackbar(it) } },
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            Column(Modifier.fillMaxWidth()) {
                if (visibleSong != null && (!nowPlaying || lyricsOpen) && notice?.needsFolder != true) HomeMiniPlayer(
                    visibleSong, song != null && state.playing, visiblePosition, if (song != null && state.duration > 0) state.duration else visibleSong.durationMs,
                    ready = player != null && !loading, nextEnabled = if (song != null) player?.canAdvanceTrack() == true else library.filter { (it.id in podcastIds) == (visibleSong.id in podcastIds) }.let { queue -> queue.indexOfFirst { it.id == visibleSong.id }.let { it >= 0 && queue.size > 1 && (state.shuffle || it < queue.lastIndex) } },
                    artworkRevision = artworkRevision,
                    onToggle = { if (song == null && resume != null) onResume(resume, true, false) else if (player?.isPlaying == true) player.pause() else player?.play() },
                    onNext = { if (song == null && resume != null) onResume(resume, false, true) else player?.advanceTrack() },
                    onOpen = { if (song == null && resume != null) onResume(resume, false, false); lyricsOpen = false; nowPlaying = true },
                )
                MichiNavigationBar(destination) {
                    if (it == destination && it == Destination.MUSIC && !nowPlaying && !lyricsOpen) libraryTop++
                    destination = it
                    nowPlaying = false
                    lyricsOpen = false
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when {
                lyricsOpen && song != null -> LyricsScreen(song, folderUri, state.position, onBack = { lyricsOpen = false }, onSeek = { player?.seekTo(it) }, onChooseFolder = onChooseFolder)
                nowPlaying && visibleSong != null -> NowPlayingScreen(visibleSong, if (song != null) state else state.copy(position = visiblePosition, duration = visibleSong.durationMs), if (song != null) player else null, { nowPlaying = false }, { lyricsOpen = true }, sourceName = if (visibleSong.id in podcastIds) "Podcasts" else player?.currentMediaItem?.mediaMetadata?.extras?.getString("source_name") ?: "Música", artworkRevision = artworkRevision,
                    onDelete = { onDeleteSong(visibleSong) }, onClassify = { onClassify(visibleSong) },
                    onTags = libraryTags.onTags?.let { action -> { action(visibleSong) } },
                    onSimilar = if (visibleSong.id in podcastIds) null else libraryTags.onSimilar?.let { action -> { action(visibleSong); nowPlaying = false; destination = Destination.MUSIC } },
                    similarEnabled = libraryTags.tagsOf(visibleSong).isNotEmpty(),
                    onAddToList = if (visibleSong.id in podcastIds) null else libraryTags.onAddToList?.let { action -> { action(visibleSong) } })
                else -> when (destination) {
                    Destination.MUSIC -> LibraryScreen(songs, state, player, skin, if (section == AudioSection.PODCASTS) null else playlistName, resume, { state = state.copy(engaged = true) }, onChooseFolder, onRefresh, onSkinChange,
                        loading, notice, artworkRevision, onAllMusic, onDismissNotice, onDeleteSong, section, onSection, onClassify, playlistUri,
                        podcastController, folderUri, onPlayDownloaded = playDownloaded, downloadPlaybackReady = downloadPlaybackReady, tags = if (section == AudioSection.MUSIC) libraryTags else LibraryTags(tagsOf = libraryTags.tagsOf, onTags = libraryTags.onTags), scrollToTop = libraryTop,
                        hiddenIds = hiddenIds, onDeleteSongs = onDeleteSongs)
                    Destination.SEARCH -> YouTubeScreen(searchController, onChooseFolder, playDownloaded, downloadPlaybackReady)
                    Destination.PLAYLISTS -> PlaylistsScreen(
                        library.count { it.id !in podcastIds }, savedPlaylists, playlistUri,
                        onAllMusic = { onAllMusic(); destination = Destination.MUSIC },
                        onChoosePlaylist = onChoosePlaylist,
                        onSelectPlaylist = { onSelectPlaylist(it); destination = Destination.MUSIC },
                        loading = loading || listsLoading, artworkRevision = artworkRevision,
                        dynamicLists = dynamicLists, addActions = listAddActions, onListAction = onListAction,
                    )
                }
            }
        }
    }
}

/** Barra de borrado: con «Deshacer» y el tiempo que queda, o de error con «Reintentar» si Android no dejó borrar (B-039, D-019). */
internal class DeletionBar(override val message: String, override val actionLabel: String, val undoMillis: Long) : SnackbarVisuals {
    override val withDismissAction = false
    override val duration = if (undoMillis > 0) SnackbarDuration.Indefinite else SnackbarDuration.Long
}

@Composable
internal fun MichiSnackbar(data: SnackbarData) {
    val bar = data.visuals as? DeletionBar
    if (bar == null) { Snackbar(data); return }
    val colors = MaterialTheme.colorScheme
    val error = bar.undoMillis <= 0
    Box(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
        Snackbar(
            action = { TextButton(data::performAction, colors = ButtonDefaults.textButtonColors(contentColor = if (error) colors.onErrorContainer else colors.inversePrimary)) { Text(bar.actionLabel, fontWeight = FontWeight.Bold) } },
            shape = RoundedCornerShape(12.dp),
            containerColor = if (error) colors.errorContainer else colors.inverseSurface,
            contentColor = if (error) colors.onErrorContainer else colors.inverseOnSurface,
        ) { Text(bar.message) }
        if (!error) {
            // Línea que se acorta: enseña cuánto queda para poder deshacer.
            val left = remember { androidx.compose.animation.core.Animatable(1f) }
            LaunchedEffect(Unit) { left.animateTo(0f, androidx.compose.animation.core.tween(bar.undoMillis.coerceAtMost(60_000L).toInt(), easing = androidx.compose.animation.core.LinearEasing)) }
            Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 12.dp).fillMaxWidth(left.value).height(3.dp).background(colors.inversePrimary, RoundedCornerShape(2.dp)))
        }
    }
}

@Composable
private fun MichiNavigationBar(destination: Destination, onSelect: (Destination) -> Unit) {
    HomeNavigation(destination.ordinal) { onSelect(Destination.entries[it]) }
}

@Composable
private fun EmptyLyricsScreen() {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("Letra", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Reproduce una canción para buscar o leer su letra.", Modifier.padding(top = 10.dp), textAlign = TextAlign.Center)
    }
}

@Composable
private fun OnboardingScreen(onChooseFolder: () -> Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CatMark(Modifier.fillMaxWidth().height(108.dp))
        Text("Hola, soy Michi", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Tu música se queda en este dispositivo", Modifier.padding(top = 10.dp, bottom = 28.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Button(onChooseFolder, Modifier.fillMaxWidth().height(54.dp)) { Text("Elegir carpeta") }
        Surface(Modifier.fillMaxWidth().padding(top = 16.dp), color = MaterialTheme.colorScheme.primaryContainer, shape = RoundedCornerShape(18.dp)) {
            Text("▣  Tu música es privada. No se sube ni se comparte.", Modifier.padding(16.dp), textAlign = TextAlign.Center)
        }
        Text("MP3 · WAV · OGG · M4A · AAC · FLAC · OPUS", Modifier.padding(top = 20.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun LibraryScreen(
    songs: List<Song>, state: PlayerState, player: Player?, skin: MichiSkin, playlistName: String?,
    resume: ResumeListening?, onEngage: () -> Unit,
    onChooseFolder: () -> Unit, onRefresh: () -> Unit,
    onSkinChange: (MichiSkin) -> Unit,
    loading: Boolean = false, notice: LibraryNotice? = null, artworkRevision: Int = 0,
    onAllMusic: () -> Unit = {}, onDismissNotice: () -> Unit = {},
    onDeleteSong: ((Song) -> Unit)? = null,
    section: AudioSection = AudioSection.MUSIC, onSection: (AudioSection) -> Unit = {},
    onClassify: (Song) -> Unit = {}, playlistUri: Uri? = null,
    podcastController: PodcastController? = null, podcastFolder: Uri? = null,
    onPlayDownloaded: ((String) -> Unit)? = null, downloadPlaybackReady: Boolean = true,
    tags: LibraryTags = LibraryTags(), scrollToTop: Int = 0,
    hiddenIds: Set<String> = emptySet(), onDeleteSongs: ((List<Song>) -> Unit)? = null,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val catalog = remember { AudioCatalog(context) }
    var settings by remember { mutableStateOf(false) }
    val podcastNav = rememberPodcastNavigation()
    val podcastState = (podcastController?.repository?.state?.collectAsState()?.value ?: PodcastState()).let { all ->
        // Lo que espera a «Deshacer» ya no cuenta como descargado (B-039).
        if (hiddenIds.isEmpty()) all else all.copy(downloads = all.downloads.filterNot { it.uri in hiddenIds })
    }
    val deleteDownloaded: ((String) -> Unit)? = onDeleteSong?.let { delete -> { uri -> songs.firstOrNull { it.id == uri }?.let(delete) } }
    val podcastNow = rememberPodcastTime(podcastState)
    val refreshing = podcastController?.repository?.refreshing?.collectAsState()?.value ?: false
    val downloadProgress = podcastController?.repository?.progress?.collectAsState()?.value.orEmpty()
    // Qué suena ahora, para que la fila y la ficha de cada episodio pinten su botón y su progreso (B-033).
    val episodePlayback = EpisodePlayback(
        currentUri = player?.currentMediaItem?.mediaId, playing = state.playing, position = state.position,
        savedPosition = { catalog.position(it) }, onPause = { player?.pause() },
    )
    if (section == AudioSection.PODCASTS && podcastController != null && podcastFolder != null)
        PodcastDialogs(podcastNav, podcastController, podcastState, podcastFolder,
            progress = downloadProgress, playback = episodePlayback,
            onPlayDownloaded = onPlayDownloaded, playbackReady = downloadPlaybackReady,
            onDeleteDownloaded = deleteDownloaded)
    LibraryHome(
        songs = songs,
        selectedSongId = if (state.engaged) player?.currentMediaItem?.mediaId else resume?.song?.id,
        playing = state.playing, ready = player != null && notice?.needsFolder != true,
        loading = loading, notice = notice, sourceName = playlistName, artworkRevision = artworkRevision,
        onSelect = { song ->
            val index = songs.indexOfFirst { it.id == song.id }
            if (index >= 0 && player != null) {
                onEngage()
                val podcast = section == AudioSection.PODCASTS
                val position = if (podcast) episodeResumePosition(if (player.currentMediaItem?.mediaId == song.id) player.currentPosition else catalog.position(song.id), song.durationMs) else 0L
                if (podcast) { player.shuffleModeEnabled = false; player.repeatMode = Player.REPEAT_MODE_OFF }
                player.setMediaItems(songs.map { it.asMediaItem(if (podcast) "Podcasts" else playlistName ?: "Música", if (podcast) null else playlistUri) }, index, position)
                player.prepare(); player.play()
            }
        },
        onShuffle = {
            if (songs.isNotEmpty() && player != null) {
                player.setMediaItems(songs.map { it.asMediaItem(playlistName ?: "Música", playlistUri) })
                player.prepare()
                player.shuffleModeEnabled = true
                val index = player.currentTimeline.getFirstWindowIndex(true)
                if (index >= 0) { onEngage(); player.seekToDefaultPosition(index); player.play() }
            }
        },
        onSettings = { settings = true }, onChooseFolder = onChooseFolder,
        onAllMusic = onAllMusic, onDismissNotice = onDismissNotice,
        onDelete = onDeleteSong, section = section, onSection = onSection, onClassify = onClassify,
        listened = podcastFolder?.let { listenedDownloadUris(podcastState.shows, podcastState.downloads, it.toString()) }.orEmpty(), onDeleteMany = onDeleteSongs,
        episodePosition = { catalog.position(it.id) },
        onSearch = if (section == AudioSection.PODCASTS && podcastNav.tab != PodcastTab.DOWNLOADED) { { podcastNav.search = !podcastNav.search; if (!podcastNav.search) podcastNav.query = "" } } else null,
        podcastHeader = podcastController?.let { pc -> { PodcastHeader(podcastNav, podcastState, refreshing, pc.ready, pc.error, pc::refresh, pc::dismissError, onSeen = pc::seen, now = podcastNow, folder = podcastFolder) } },
        hideChrome = section == AudioSection.PODCASTS && podcastNav.showUrl != null && podcastNav.tab != PodcastTab.DOWNLOADED,
        podcastContent = if (podcastController != null && podcastFolder != null && podcastNav.tab != PodcastTab.DOWNLOADED) {
            { podcastItems(podcastNav, podcastState, downloadProgress, podcastFolder,
                { show, episode -> podcastController.download(show, episode, podcastFolder) }, podcastController::cancel, podcastController::seen, now = podcastNow,
                showTags = { if (com.ainalluna.michimusica.ui.TAGS_VISIBLE) tags.showTagsOf(it.url) else emptySet() },
                onEditShowTags = tags.onEditShowTags?.takeIf { com.ainalluna.michimusica.ui.TAGS_VISIBLE }?.let { act -> { show -> act(show.url, show.title) } },
                onPlayDownloaded = onPlayDownloaded, playbackReady = downloadPlaybackReady, playback = episodePlayback, onDeleteDownloaded = deleteDownloaded) }
        } else null,
        podcastDownloads = if (podcastController != null && podcastFolder != null) {
            { podcastTransfers(podcastState, downloadProgress, podcastFolder, podcastController::retry, podcastController::cancel) }
        } else null,
        tags = tags,
        topBar = { titleVisible, onTop -> com.ainalluna.michimusica.podcasts.PodcastShowBar(podcastNav, podcastState, titleVisible, onTop, onSeen = { podcastController?.seen(it) }, now = podcastNow,
            showTags = { if (com.ainalluna.michimusica.ui.TAGS_VISIBLE) tags.showTagsOf(it.url) else emptySet() },
            onEditShowTags = tags.onEditShowTags?.takeIf { com.ainalluna.michimusica.ui.TAGS_VISIBLE }?.let { act -> { show -> act(show.url, show.title) } }) },
        scrollToTop = scrollToTop, scrollKey = podcastNav.showUrl to podcastNav.tab,
    )
    if (settings) AlertDialog({ settings = false }, title = { Text("Michi Música") }, text = { Column {
        Text("Apariencia", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeButton("Rosa", skin == MichiSkin.ROSE, Modifier.weight(1f)) { onSkinChange(MichiSkin.ROSE) }
            ThemeButton("Medianoche", skin == MichiSkin.MIDNIGHT, Modifier.weight(1f)) { onSkinChange(MichiSkin.MIDNIGHT) }
        }
        TextButton({ settings = false; onChooseFolder() }, Modifier.padding(top = 10.dp)) { MichiIcon(MichiIconType.FOLDER, "Carpeta", Modifier.size(20.dp)); Text("  Cambiar carpeta") }
        TextButton({ settings = false; onRefresh() }) { MichiIcon(MichiIconType.REFRESH, "Releer", Modifier.size(20.dp)); Text("  Releer música") }
        NormalizeVolumeRow()
        if (tags.onOpenSettings != null) TextButton({ settings = false; tags.onOpenSettings.invoke() }) { Text("Etiquetas e IA…") }
    } }, confirmButton = { TextButton({ settings = false }) { Text("Listo") } })
}

@Composable
private fun NormalizeVolumeRow() {
    // Igualar el volumen (B-041, D-020): interruptor estándar, activado de fábrica como en Spotify.
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember { context.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE) }
    var normalize by remember { mutableStateOf(preferences.getBoolean(com.ainalluna.michimusica.playback.PREF_NORMALIZE_VOLUME, true)) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp)
        .toggleable(normalize, role = Role.Switch) { normalize = it; preferences.edit { putBoolean(com.ainalluna.michimusica.playback.PREF_NORMALIZE_VOLUME, it) } }
        .padding(start = 12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text("Igualar el volumen")
            Text("Todos los audios suenan igual de fuerte", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(normalize, null)
    }
}

@Composable
private fun PlaylistsScreen(
    libraryCount: Int, playlists: List<SavedPlaylist>, activeUri: Uri?,
    onAllMusic: () -> Unit, onChoosePlaylist: () -> Unit, onSelectPlaylist: (Uri) -> Unit,
    loading: Boolean = false, artworkRevision: Int = 0,
    dynamicLists: List<SavedPlaylist> = emptyList(), addActions: ListAddActions? = null,
    onListAction: ((SavedPlaylist, ListAction) -> Unit)? = null,
) {
    fun SavedPlaylist.collection() = PlaylistCollection(uri.toString(), name, songCount, missingCount, artworkSongs, dynamic = dynamic, editable = editable)
    val all = playlists + dynamicLists
    ListsHome(libraryCount, playlists.map { it.collection() },
        activeUri?.toString(), loading, artworkRevision, onAllMusic, onChoosePlaylist, { onSelectPlaylist(it.toUri()) },
        dynamicCollections = dynamicLists.map { it.collection() }, addActions = addActions,
        onAction = onListAction?.let { act -> { collection, action -> all.firstOrNull { it.uri.toString() == collection.id }?.let { act(it, action) } } })
}

@Composable private fun ThemeButton(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    if (selected) Button(onClick, modifier) { Text(text) } else OutlinedButton(onClick, modifier) { Text(text) }
}

@Composable
private fun NowPlayingScreen(song: Song, state: PlayerState, player: Player?, onBack: () -> Unit, onLyrics: () -> Unit,
                             modifier: Modifier = Modifier, sourceName: String? = null, artworkRevision: Int = 0,
                             onDelete: (() -> Unit)? = null, onClassify: (() -> Unit)? = null,
                             onTags: (() -> Unit)? = null, onSimilar: (() -> Unit)? = null, similarEnabled: Boolean = true, onAddToList: (() -> Unit)? = null) {
    val ready = player != null && player.mediaItemCount > 0
    val podcast = sourceName == "Podcasts"
    val context = androidx.compose.ui.platform.LocalContext.current
    val catalog = remember { AudioCatalog(context) }
    var speed by remember { mutableStateOf(catalog.podcastSpeed) }
    var notes by remember(song.id) { mutableStateOf(false) }
    // Notas del episodio: su descripción, si el audio viene de un programa seguido (D-014).
    val podcastState = if (podcast) PodcastRepository.get(context).state.collectAsState().value else null
    val noted = podcastState?.let { all -> com.ainalluna.michimusica.podcasts.finishedEpisode(all.downloads, song.id)?.let { receipt ->
        all.shows.firstOrNull { it.url == receipt.showUrl }?.episodes?.firstOrNull { it.id == receipt.episodeId } } }
    val queueLabel = if (podcast && player != null && player.mediaItemCount > 1) "Podcasts · ${player.currentMediaItemIndex + 1} de ${player.mediaItemCount}" else sourceName
    val nextTitle = player?.takeIf { podcast && it.hasNextMediaItem() }?.let { it.getMediaItemAt(it.nextMediaItemIndex).mediaMetadata.title?.toString() }
    if (notes && noted != null) com.ainalluna.michimusica.podcasts.EpisodeNotesSheet(noted.title, noted.description) { notes = false }
    val sleepTimer by com.ainalluna.michimusica.playback.PodcastSleepTimer.state.collectAsState()
    PlayerHome(song, state.playing, state.position, state.duration, state.shuffle, state.repeatOne,
        ready = ready, canPrevious = player?.isCommandAvailable(Player.COMMAND_SEEK_TO_PREVIOUS) == true,
        canNext = player?.canAdvanceTrack() == true, buffering = state.buffering, failed = state.failed,
        sourceName = queueLabel, artworkRevision = artworkRevision, onClose = onBack,
        onToggle = { if (player?.isPlaying == true) player.pause() else { if (player?.playerError != null) player.prepare(); player?.play() } },
        onPrevious = { player?.seekToPreviousMediaItem() }, onNext = { player?.advanceTrack() },
        onSeek = { player?.seekTo(it) }, onShuffle = { player?.shuffleModeEnabled = !state.shuffle },
        onRepeat = { player?.repeatMode = if (state.repeatOne) Player.REPEAT_MODE_OFF else Player.REPEAT_MODE_ONE },
        onLyrics = onLyrics, onRetry = { player?.prepare(); player?.play() }, modifier = modifier,
        podcast = podcast, sleepTimer = sleepTimer, speed = speed, nextTitle = nextTitle,
        onSpeed = { speed = com.ainalluna.michimusica.podcasts.nextSpeed(speed); catalog.podcastSpeed = speed; player?.setPlaybackSpeed(speed) },
        onNotes = if (noted != null) { { notes = true } } else null,
        onSleepTimer = { com.ainalluna.michimusica.playback.PodcastSleepTimer.choose(it) },
        onDelete = onDelete, onClassify = onClassify,
        onTags = onTags, onSimilar = onSimilar, similarEnabled = similarEnabled, onAddToList = onAddToList)
}

@Composable private fun CatMark(modifier: Modifier) {
    val fill = MaterialTheme.colorScheme.primaryContainer; val ink = MaterialTheme.colorScheme.onPrimaryContainer
    Canvas(modifier.semantics { contentDescription = "Michi" }) {
        val w = size.width.coerceAtMost(size.height * 1.8f); val left = (size.width - w) / 2; val top = size.height * .2f
        val a = Path().apply { moveTo(left + w*.08f, top+w*.1f); lineTo(left+w*.23f, 0f); lineTo(left+w*.36f, top+w*.12f); close() }
        val b = Path().apply { moveTo(left+w*.64f, top+w*.12f); lineTo(left+w*.77f, 0f); lineTo(left+w*.92f, top+w*.1f); close() }
        drawPath(a, fill); drawPath(b, fill); drawRoundRect(fill, Offset(left, top), Size(w, size.height-top), CornerRadius(size.height*.28f))
        drawCircle(ink, size.height*.045f, Offset(size.width/2-w*.14f, top+size.height*.3f)); drawCircle(ink, size.height*.045f, Offset(size.width/2+w*.14f, top+size.height*.3f))
        val n = Path().apply { moveTo(size.width/2-5, top+size.height*.48f); lineTo(size.width/2+5, top+size.height*.48f); lineTo(size.width/2, top+size.height*.56f); close() }; drawPath(n, ink)
    }
}

internal fun playlistNeedsUpdate(currentIds: List<String>, nextIds: List<String>) = currentIds != nextIds
internal fun hasActiveListeningSession(engaged: Boolean, playing: Boolean, positionMs: Long) = engaged || playing || positionMs > 0L
internal fun resumePosition(positionMs: Long, durationMs: Long): Long = when {
    positionMs < 0L -> 0L
    durationMs > 0L && positionMs >= durationMs -> 0L
    else -> positionMs
}
internal fun restoreQueueReady(sourceMatches: Boolean, requestedIds: List<String>, playerIds: List<String>): Boolean =
    sourceMatches && requestedIds.isNotEmpty() && requestedIds == playerIds
internal fun canSynchronizeLibrary(loaded: Boolean, loading: Boolean, sourceMatches: Boolean): Boolean = loaded && !loading && sourceMatches
/** Uses the same local service and separate music/podcast queues as the library. */
internal fun playDownloadedSong(player: Player, target: Song, library: List<Song>, catalog: AudioCatalog, order: List<String>? = null) {
    val podcast = catalog.isPodcast(target.id)
    val queue = if (podcast && order != null) com.ainalluna.michimusica.podcasts.podcastQueueIds(target.id, order).mapNotNull { id -> library.firstOrNull { it.id == id } }
        else library.filter { catalog.isPodcast(it.id) == podcast }
    val index = queue.indexOfFirst { it.id == target.id }
    require(index >= 0) { "El archivo ya no está en la biblioteca." }
    val position = if (podcast) episodeResumePosition(
        if (player.currentMediaItem?.mediaId == target.id) player.currentPosition else catalog.position(target.id), target.durationMs
    ) else 0L
    if (podcast) { player.shuffleModeEnabled = false; player.repeatMode = Player.REPEAT_MODE_OFF }
    player.setMediaItems(queue.map { it.asMediaItem(if (podcast) "Podcasts" else "Música") }, index, position)
    player.prepare()
    player.play()
}

private fun Song.asMediaItem(sourceName: String = "Música", playlistUri: Uri? = null) = MediaItem.Builder().setMediaId(id).setUri(uri)
    .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).setAlbumTitle(album)
        .setExtras(Bundle().apply { putLong("duration_ms", durationMs); putString("source_name", sourceName); putString("playlist_uri", playlistUri?.toString()) }).build()).build()
internal fun formatTime(milliseconds: Long): String { val seconds = milliseconds.coerceAtLeast(0)/1000; return "%d:%02d".format(seconds/60, seconds%60) }
internal fun searchable(value: String): String = Normalizer.normalize(value, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase().trim()

private fun previewSongs() = listOf(
    Song("preview-luna", "Luna de septiembre.mp3", "Luna de septiembre", "Michi", "Noches tranquilas", 238_000, Uri.parse("content://preview/luna")),
    Song("preview-brisa", "Brisa de otoño.mp3", "Brisa de otoño", "Michi", "Noches tranquilas", 222_000, Uri.parse("content://preview/brisa")),
    Song("preview-mar", "Ecos del mar.mp3", "Ecos del mar", "Michi", "Noches tranquilas", 252_000, Uri.parse("content://preview/mar")),
)

@Preview(name = "01 · Primera apertura", device = "spec:width=412dp,height=915dp,dpi=420", showSystemUi = true)
@Composable
private fun OnboardingPreview() {
    MichiTheme(MichiSkin.ROSE) { OnboardingScreen {} }
}

@Preview(name = "03 · Ahora suena Rosa", device = "spec:width=412dp,height=915dp,dpi=420", showSystemUi = true)
@Composable
private fun NowPlayingRosePreview() {
    val song = previewSongs().first()
    MichiTheme(MichiSkin.ROSE) {
        Scaffold(bottomBar = { MichiNavigationBar(Destination.MUSIC) {} }) { padding ->
            NowPlayingScreen(song, PlayerState(playing = true, position = 84_000, duration = 238_000, engaged = true), null, {}, {}, Modifier.padding(padding))
        }
    }
}

@Preview(name = "04 · Listas", device = "spec:width=412dp,height=915dp,dpi=420", showSystemUi = true)
@Composable
private fun PlaylistsPreview() {
    MichiTheme(MichiSkin.ROSE) {
        Scaffold(bottomBar = { MichiNavigationBar(Destination.PLAYLISTS) {} }) { padding ->
            Box(Modifier.padding(padding)) {
                PlaylistsScreen(
                    112,
                    listOf(SavedPlaylist(Uri.parse("content://preview/night"), "Noches tranquilas", 24, 2)),
                    null,
                    {},
                    {},
                    {},
                )
            }
        }
    }
}

@Preview(name = "05 · Ahora suena Medianoche", device = "spec:width=412dp,height=915dp,dpi=420", showSystemUi = true)
@Composable
private fun NowPlayingMidnightPreview() {
    val song = previewSongs().last()
    MichiTheme(MichiSkin.MIDNIGHT) {
        Scaffold(bottomBar = { MichiNavigationBar(Destination.MUSIC) {} }) { padding ->
            NowPlayingScreen(song, PlayerState(playing = true, shuffle = true, position = 96_000, duration = 252_000, engaged = true), null, {}, {}, Modifier.padding(padding))
        }
    }
}
