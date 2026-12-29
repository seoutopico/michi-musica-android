package com.ainalluna.michimusica.podcasts

/**
 * Reglas de la fila y de la ficha de un episodio (B-033, D-014): qué hace el botón único y qué
 * texto de duración se enseña. Funciones puras para poder probarlas sin pantalla.
 */

/** Lo que hace el botón redondo de la fila, según el estado del episodio. */
enum class EpisodeAction { DOWNLOAD, RETRY, CANCEL, PLAY, PAUSE, REPLAY }

/**
 * Acción del botón: una descarga en marcha se cancela; un episodio descargado suena, se pausa si
 * ya está sonando o vuelve a sonar si estaba escuchado; el resto se descarga.
 */
internal fun episodeAction(status: String?, listened: Boolean, current: Boolean, playing: Boolean): EpisodeAction =
    when (status) {
        "queued", "downloading" -> EpisodeAction.CANCEL
        "done", "music" -> when {
            current && playing -> EpisodeAction.PAUSE
            listened -> EpisodeAction.REPLAY
            else -> EpisodeAction.PLAY
        }
        "error", "unavailable" -> EpisodeAction.RETRY
        else -> EpisodeAction.DOWNLOAD
    }

/** Parte escuchada entre 0 y 1; `null` si no se ha empezado o no se conoce la duración. */
internal fun episodeProgress(position: Long, duration: Long): Float? =
    if (position <= 0 || duration <= 0) null else (position.toDouble() / duration).toFloat().coerceIn(0f, 1f)

/** «9 min» o «1 h 12 min». Menos de un minuto se enseña como «1 min»; sin duración, `null`. */
internal fun episodeLength(milliseconds: Long): String? {
    if (milliseconds <= 0) return null
    val minutes = ((milliseconds + 59_999) / 60_000).coerceAtLeast(1)
    return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
}

/** «quedan 43 min» para un episodio empezado y sin terminar; en otro caso, su duración. */
internal fun episodeTimeLabel(position: Long, duration: Long): String? {
    val started = position > 0 && duration > 0 && position < duration
    return if (started) episodeLength(duration - position)?.let { "quedan $it" } else episodeLength(duration)
}

/** Recibo de la descarga que corresponde al audio que acaba de terminar, si es de un programa seguido. */
internal fun finishedEpisode(downloads: List<PodcastDownload>, mediaId: String?): PodcastDownload? =
    if (mediaId.isNullOrBlank()) null
    else downloads.firstOrNull { it.uri == mediaId && it.status in listOf("done", "music") && it.episodeId.isNotBlank() }

/** Audios de esta carpeta cuyo episodio está marcado como escuchado en su programa (B-039: «Borrar escuchados»). */
internal fun listenedDownloadUris(shows: List<PodcastShow>, downloads: List<PodcastDownload>, folder: String): Set<String> {
    val listened = shows.flatMap { show -> show.listened.map { show.url to it } }.toSet()
    return downloads.filter { it.folder == folder && it.status == "done" && it.uri.isNotBlank() && (it.showUrl to it.episodeId) in listened }
        .map { it.uri }.toSet()
}

/** Un episodio descargado y pendiente, con su programa y su recibo de descarga. */
internal data class QueuedEpisode(val show: PodcastShow, val episode: PodcastEpisode, val download: PodcastDownload)

/**
 * «Para escuchar» (D-014): episodios descargados en la carpeta y sin escuchar. El empezado va primero;
 * el resto, del más reciente al más antiguo. Es también el orden de la cola de reproducción.
 */
internal fun listenQueue(shows: List<PodcastShow>, downloads: List<PodcastDownload>, folder: String,
                         position: (String) -> Long): List<QueuedEpisode> =
    shows.flatMap { show ->
        show.episodes.filter { it.id !in show.listened }.mapNotNull { episode ->
            downloads.firstOrNull { it.showUrl == show.url && it.episodeId == episode.id && it.folder == folder && it.status == "done" && it.uri.isNotBlank() }
                ?.let { QueuedEpisode(show, episode, it) }
        }
    }.sortedWith(compareByDescending<QueuedEpisode> { position(it.download.uri) > 0 }.thenByDescending { it.episode.published })

/** «Novedades» (D-014): episodios recientes sin escuchar que aún no están en «Para escuchar». */
internal fun newsEpisodes(shows: List<PodcastShow>, queue: List<QueuedEpisode>, now: Long): List<Pair<PodcastShow, PodcastEpisode>> {
    val queued = queue.map { it.show.url to it.episode.id }.toSet()
    return shows.flatMap { show -> show.episodes.filter { it.isRecent(now) && it.id !in show.listened }.map { show to it } }
        .filter { (show, episode) -> (show.url to episode.id) !in queued }
        .sortedByDescending { it.second.published }
}

/** Orden en que suenan los pódcast: el elegido y después lo que queda de «Para escuchar» (D-014, respuesta 3A). */
internal fun podcastQueueIds(target: String, order: List<String>): List<String> =
    if (target in order) order else listOf(target) + order

/** Velocidades de los pódcast (D-014, respuesta 5A). La música suena siempre a 1×. */
internal val PODCAST_SPEEDS = listOf(1f, 1.2f, 1.5f, 2f)
internal fun nextSpeed(speed: Float): Float = PODCAST_SPEEDS[(PODCAST_SPEEDS.indexOfFirst { kotlin.math.abs(it - speed) < .01f } + 1) % PODCAST_SPEEDS.size]
internal fun speedLabel(speed: Float): String =
    (if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString().replace('.', ',')) + "×"
