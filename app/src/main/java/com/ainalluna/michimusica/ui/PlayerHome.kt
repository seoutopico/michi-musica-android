package com.ainalluna.michimusica.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ainalluna.michimusica.R
import com.ainalluna.michimusica.formatTime
import com.ainalluna.michimusica.library.Song
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerHome(song: Song, playing: Boolean, position: Long, duration: Long,
               shuffle: Boolean, repeatOne: Boolean, ready: Boolean, canPrevious: Boolean, canNext: Boolean,
               buffering: Boolean, failed: Boolean, sourceName: String?, artworkRevision: Int,
               onClose: () -> Unit, onToggle: () -> Unit, onPrevious: () -> Unit, onNext: () -> Unit,
               onSeek: (Long) -> Unit, onShuffle: () -> Unit, onRepeat: () -> Unit,
               onLyrics: () -> Unit, onRetry: () -> Unit, modifier: Modifier = Modifier,
               podcast: Boolean = false,
               onDelete: (() -> Unit)? = null, onClassify: (() -> Unit)? = null,
               sleepTimer: com.ainalluna.michimusica.playback.SleepTimerDisplay = com.ainalluna.michimusica.playback.SleepTimerDisplay(),
               onSleepTimer: (com.ainalluna.michimusica.playback.SleepChoice) -> Unit = {},
               onTags: (() -> Unit)? = null, onSimilar: (() -> Unit)? = null, similarEnabled: Boolean = true,
               onAddToList: (() -> Unit)? = null,
               speed: Float = 1f, onSpeed: (() -> Unit)? = null, onNotes: (() -> Unit)? = null, nextTitle: String? = null) {
    val colors = MaterialTheme.colorScheme
    var scrubFraction by remember(song.id) { mutableStateOf<Float?>(null) }
    val shownPosition = scrubFraction?.let { playerSeekPosition(it, duration) }
        ?: if (duration > 0) position.coerceIn(0, duration) else position.coerceAtLeast(0)
    // El aviso de preparación solo aparece si la espera dura más que un cambio de pista normal; así no parpadea (MMA-048).
    val preparing = buffering || !ready
    var preparingLongEnough by remember { mutableStateOf(false) }
    LaunchedEffect(preparing) {
        if (preparing) { delay(PREPARING_NOTICE_DELAY_MS); preparingLongEnough = true } else preparingLongEnough = false
    }
    val status = playerStatus(failed, preparing, preparingLongEnough)
    BoxWithConstraints(modifier.fillMaxSize()) {
        // Altura fija del resto de la pantalla (cabecera, textos, barra, tiempos, controles y modos); la carátula absorbe lo que sobra.
        // Mínimo 120 dp para que en móviles de 360 dp de ancho y poca altura todo quepa sin desplazamiento (MMA-048).
        val artworkSize = minOf(maxWidth - 48.dp, (maxHeight - (if (podcast && nextTitle != null) 464.dp else 440.dp)).coerceIn(120.dp, 340.dp))
        val density = LocalDensity.current
        val scope = rememberCoroutineScope()
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClose) { HomeIcon(R.drawable.ic_player_keyboard_arrow_down, "Minimizar reproductor", Modifier.size(30.dp)) }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Ahora suena", Modifier.semantics { heading() }, fontFamily = FontFamily.Serif, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text(sourceName ?: "Tu biblioteca", Modifier.padding(top = 3.dp), fontSize = 12.sp,
                        color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (onDelete != null || onClassify != null || onTags != null || onSimilar != null || onAddToList != null)
                    PlayerMenu(song, podcast, onClassify, onDelete, onTags.takeIf { TAGS_VISIBLE }, onSimilar.takeIf { TAGS_VISIBLE }, similarEnabled, onAddToList)
                else Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) { HomeCat(Modifier.size(24.dp)) }
            }
            // Deslizar la carátula cambia de pista: hacia la izquierda Siguiente, hacia la derecha Anterior (MMA-049).
            // La carátula acompaña el dedo ligeramente y vuelve a su sitio; los botones siguen siendo el camino accesible.
            val swipeOffset = remember { Animatable(0f) }
            val swipeThreshold = with(density) { 64.dp.toPx() }
            var dragTotal by remember { mutableStateOf(0f) }
            Surface(Modifier.padding(top = 16.dp).size(artworkSize)
                .graphicsLayer { translationX = swipeOffset.value }
                .semantics { contentDescription = "Carátula. Desliza a la izquierda para la siguiente canción o a la derecha para la anterior" }
                .pointerInput(ready, canPrevious, canNext) {
                    detectHorizontalDragGestures(
                        onDragStart = { dragTotal = 0f },
                        onDragEnd = {
                            when (swipeTrackAction(dragTotal, swipeThreshold, ready && canPrevious, ready && canNext)) { 1 -> onNext(); -1 -> onPrevious() }
                            scope.launch { swipeOffset.animateTo(0f) }
                        },
                        onDragCancel = { scope.launch { swipeOffset.animateTo(0f) } },
                    ) { change, dragAmount -> change.consume(); dragTotal += dragAmount; scope.launch { swipeOffset.snapTo(dragTotal * .35f) } }
                }, shape = RoundedCornerShape(8.dp), color = colors.surfaceContainerHigh, shadowElevation = 8.dp) {
                SongArtwork(song, Modifier.fillMaxSize(), artworkRevision, maxDimension = 1024, largePlaceholder = true, holdPrevious = true)
            }
            // Título y artista en un bloque de altura reservada para dos líneas de título. Un título corto se centra en el bloque
            // en vez de dejar el hueco debajo, y la barra y los controles no se desplazan entre canciones (MMA-048/049).
            val titleBlockHeight = with(density) { (33.sp * 2).toDp() + 6.dp + 22.sp.toDp() }
            Box(Modifier.fillMaxWidth().padding(top = 16.dp).height(titleBlockHeight), contentAlignment = Alignment.CenterStart) {
                Column(Modifier.fillMaxWidth()) {
                    Text(song.title, fontFamily = FontFamily.Serif, fontSize = 27.sp, lineHeight = 33.sp,
                        fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Text(song.artist.ifBlank { song.album.ifBlank { song.filename } }, Modifier.padding(top = 6.dp),
                        fontSize = 16.sp, lineHeight = 22.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            // Barra fluida: el servicio informa de la posición cada 500 ms; entre lecturas el punto avanza de forma continua hacia la
            // posición prevista. Al arrastrar, en pausa o al retroceder se coloca de inmediato (MMA-049).
            val targetFraction = progressTarget(shownPosition, duration, playing && scrubFraction == null, PROGRESS_POLL_MS)
            val progress = remember { Animatable(0f) }
            LaunchedEffect(targetFraction, playing, scrubFraction != null, song.id) {
                if (scrubFraction != null || !playing || targetFraction < progress.value) progress.snapTo(targetFraction)
                else progress.animateTo(targetFraction, tween(PROGRESS_POLL_MS.toInt(), easing = LinearEasing))
            }
            Slider(value = progress.value,
                onValueChange = { scrubFraction = it }, onValueChangeFinished = {
                    scrubFraction?.let { onSeek(playerSeekPosition(it, duration)) }; scrubFraction = null
                }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp).semantics {
                    contentDescription = "Posición de reproducción"
                    stateDescription = "${formatTime(shownPosition)} de ${formatTime(duration)}"
                }, enabled = ready && duration > 0,
                thumb = { Box(Modifier.size(14.dp).background(if (ready) colors.primary else colors.outline, CircleShape)) },
                track = { sliderState ->
                    Box(Modifier.fillMaxWidth().height(4.dp).background(colors.outline.copy(alpha = .4f), CircleShape)) {
                        Box(Modifier.fillMaxWidth(sliderState.value.coerceIn(0f, 1f)).height(4.dp).background(colors.primary, CircleShape))
                    }
                })
            // Fila de tiempos de altura fija; «Preparando…» se muestra en su centro sin añadir filas ni mover los controles (MMA-048).
            Row(Modifier.fillMaxWidth().height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(formatTime(shownPosition), fontSize = 12.sp, color = colors.onSurfaceVariant)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    if (status == PlayerStatus.PREPARING) Row(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(12.dp), strokeWidth = 1.5.dp)
                        Text("Preparando la canción…", Modifier.padding(start = 6.dp), fontSize = 12.sp, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Text(if (duration > 0) "−${formatTime((duration - shownPosition).coerceAtLeast(0))}" else "—", fontSize = 12.sp, color = colors.onSurfaceVariant)
            }
            // Pódcast: Atrás 5 · Reproducir · Adelante 5, como Apple Podcasts y Spotify (Aina elige la opción A, B-029, D-013).
            // Anterior y Siguiente quedan en el gesto de la carátula y en la notificación. Con música la fila no cambia.
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                if (podcast) IconButton({ onSeek(skipSeekPosition(shownPosition, duration, -PODCAST_SKIP_MS)) }, Modifier.size(56.dp), enabled = ready && duration > 0) {
                    HomeIcon(R.drawable.ic_player_replay_5, "Atrás 5 segundos", Modifier.size(38.dp))
                } else IconButton(onPrevious, Modifier.size(56.dp), enabled = ready && canPrevious) {
                    HomeIcon(R.drawable.ic_player_skip_previous, "Anterior", Modifier.size(38.dp))
                }
                Button(onToggle, Modifier.size(76.dp), enabled = ready, shape = CircleShape, contentPadding = PaddingValues(0.dp)) {
                    HomeIcon(if (playing) R.drawable.ic_home_pause else R.drawable.ic_home_play_arrow,
                        if (playing) "Pausar" else "Reproducir", Modifier.size(40.dp), colors.onPrimary)
                }
                if (podcast) IconButton({ onSeek(skipSeekPosition(shownPosition, duration, PODCAST_SKIP_MS)) }, Modifier.size(56.dp), enabled = ready && duration > 0) {
                    HomeIcon(R.drawable.ic_player_forward_5, "Adelante 5 segundos", Modifier.size(38.dp))
                } else IconButton(onNext, Modifier.size(56.dp), enabled = ready && canNext) {
                    HomeIcon(R.drawable.ic_home_skip_next, "Siguiente", Modifier.size(38.dp))
                }
            }
            // El error es un estado excepcional en el que hay que actuar: es la única fila que se añade, con Reintentar en línea.
            if (status == PlayerStatus.FAILED) Row(Modifier.fillMaxWidth().padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically) {
                Text("No se puede reproducir esta canción.", Modifier.weight(1f), color = colors.error, fontSize = 14.sp)
                TextButton(onRetry, enabled = ready) { Text("Reintentar") }
            }
            Row(Modifier.fillMaxWidth().padding(top = if (podcast && nextTitle != null) 4.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Con un pódcast, Azar, Repetir y Letra dejan su sitio a Velocidad y Notas (D-014).
                if (podcast) {
                    val label = com.ainalluna.michimusica.podcasts.speedLabel(speed)
                    Column(Modifier.weight(1f).heightIn(min = 64.dp).clickable(enabled = ready && onSpeed != null, role = Role.Button, onClickLabel = "Cambiar la velocidad", onClick = { onSpeed?.invoke() })
                        .padding(vertical = 8.dp).semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(Modifier.height(24.dp), contentAlignment = Alignment.Center) {
                            Text(label, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = if (speed != 1f) colors.primary else colors.onSurfaceVariant)
                        }
                        Text("Velocidad", Modifier.padding(top = 5.dp), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                    Column(Modifier.weight(1f).heightIn(min = 64.dp).clickable(enabled = onNotes != null, role = Role.Button, onClick = { onNotes?.invoke() })
                        .padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        HomeIcon(R.drawable.ic_player_lyrics, null, tint = if (onNotes != null) colors.onSurfaceVariant else colors.onSurface.copy(alpha = .38f))
                        Text("Notas", Modifier.padding(top = 5.dp), fontSize = 12.sp, color = colors.onSurfaceVariant)
                    }
                } else {
                PlayerMode("Azar", R.drawable.ic_home_shuffle, shuffle, ready, onShuffle, Modifier.weight(1f))
                PlayerMode(if (repeatOne) "Repetir una" else "Repetir", if (repeatOne) R.drawable.ic_player_repeat_one else R.drawable.ic_player_repeat,
                    repeatOne, ready, onRepeat, Modifier.weight(1f))
                Column(Modifier.weight(1f).heightIn(min = 64.dp).clickable(enabled = ready, role = Role.Button, onClick = onLyrics)
                    .padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    HomeIcon(R.drawable.ic_player_lyrics, null, tint = if (ready) colors.onSurfaceVariant else colors.onSurface.copy(alpha = .38f))
                    Text("Letra", Modifier.padding(top = 5.dp), fontSize = 12.sp, color = colors.onSurfaceVariant)
                }
                }
                SleepTimerMode(sleepTimer, ready, podcast, onSleepTimer, Modifier.weight(1f))
            }
            if (podcast && nextTitle != null) Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Después", color = colors.primary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                Text(nextTitle, Modifier.weight(1f).padding(start = 10.dp), color = colors.onSurfaceVariant, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Menú de opciones de la pista en la cabecera (MMA-044). Mismo gesto y etiquetas que el menú de cada fila de Biblioteca; pensado para crecer. */
@Composable
private fun PlayerMenu(song: Song, podcast: Boolean, onClassify: (() -> Unit)?, onDelete: (() -> Unit)?,
                       onTags: (() -> Unit)? = null, onSimilar: (() -> Unit)? = null, similarEnabled: Boolean = true, onAddToList: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    var open by remember(song.id) { mutableStateOf(false) }
    Box {
        IconButton({ open = true }, Modifier.size(48.dp)) {
            HomeIcon(R.drawable.ic_lyrics_more_vert, "Opciones de ${song.title}", tint = colors.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (onTags != null) DropdownMenuItem(text = { Text(TAGS_ACTION_LABEL) }, onClick = { open = false; onTags() })
            if (onSimilar != null) DropdownMenuItem(text = { Column { Text(SIMILAR_ACTION_LABEL); if (!similarEnabled) Text("Etiqueta esta canción primero", fontSize = 12.sp, color = colors.onSurfaceVariant) } },
                enabled = similarEnabled, onClick = { open = false; onSimilar() })
            if (onAddToList != null) DropdownMenuItem(text = { Text(ADD_TO_LIST_ACTION_LABEL) }, onClick = { open = false; onAddToList() })
            if (onClassify != null) DropdownMenuItem(text = { Text(classifyActionLabel(podcast)) }, onClick = { open = false; onClassify() })
            if (onDelete != null) DropdownMenuItem(text = { Text(deleteActionLabel(podcast), color = colors.error) }, onClick = { open = false; onDelete() })
        }
    }
}

@Composable
private fun PlayerMode(label: String, icon: Int, active: Boolean, enabled: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val tint = if (!enabled) colors.onSurface.copy(alpha = .38f) else if (active) colors.primary else colors.onSurfaceVariant
    Column(modifier.heightIn(min = 64.dp).toggleable(active, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
        .padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        HomeIcon(icon, null, tint = tint)
        Text(label, Modifier.padding(top = 5.dp), color = tint, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

/** Qué se anuncia en la ranura de estado de Ahora suena. */
internal enum class PlayerStatus { NONE, PREPARING, FAILED }

/** Tiempo que debe durar una preparación antes de anunciarla; un cambio de pista normal termina antes. */
internal const val PREPARING_NOTICE_DELAY_MS = 400L

/** El error prevalece; la preparación solo se anuncia si ya ha durado más que un cambio de pista normal (MMA-048). */
internal fun playerStatus(failed: Boolean, preparing: Boolean, preparingLongEnough: Boolean): PlayerStatus = when {
    failed -> PlayerStatus.FAILED
    preparing && preparingLongEnough -> PlayerStatus.PREPARING
    else -> PlayerStatus.NONE
}

/** Intervalo con el que la actividad lee la posición del servicio; la barra anima exactamente ese tramo. */
internal const val PROGRESS_POLL_MS = 500L

/** Fracción objetivo de la barra: si avanza, apunta a la posición prevista tras [lookaheadMs] para no ir con retraso (MMA-049). */
internal fun progressTarget(position: Long, duration: Long, advancing: Boolean, lookaheadMs: Long): Float {
    if (duration <= 0) return 0f
    val target = (position + if (advancing) lookaheadMs else 0L).coerceIn(0, duration)
    return (target.toDouble() / duration).toFloat()
}

/** Resultado de soltar un deslizamiento horizontal sobre la carátula: 1 Siguiente, -1 Anterior, 0 nada (MMA-049). */
internal fun swipeTrackAction(totalDragPx: Float, thresholdPx: Float, canPrevious: Boolean, canNext: Boolean): Int = when {
    !totalDragPx.isFinite() || thresholdPx <= 0f -> 0
    totalDragPx <= -thresholdPx && canNext -> 1
    totalDragPx >= thresholdPx && canPrevious -> -1
    else -> 0
}

/** Salto de los botones Atrás y Adelante de los pódcast (B-029). Si Aina quiere otro, cambiar aquí y los iconos replay/forward. */
internal const val PODCAST_SKIP_MS = 5_000L

/** Posición tras un salto: nunca antes de 0 ni después del final; sin duración conocida, solo se limita por abajo. */
internal fun skipSeekPosition(position: Long, duration: Long, deltaMs: Long): Long {
    val target = (position.coerceAtLeast(0) + deltaMs).coerceAtLeast(0)
    return if (duration > 0) target.coerceAtMost(duration) else target
}

internal fun playerSeekPosition(fraction: Float, duration: Long): Long =
    if (!fraction.isFinite() || duration <= 0) 0L else (fraction.coerceIn(0f, 1f).toDouble() * duration).toLong().coerceIn(0, duration)
