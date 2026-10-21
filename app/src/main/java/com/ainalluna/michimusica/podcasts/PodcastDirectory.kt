package com.ainalluna.michimusica.podcasts

import com.ainalluna.michimusica.tags.MiniJson
import java.net.URI
import java.net.URLEncoder
import java.util.Locale

/** Programa encontrado en el directorio público o deducido de un enlace; `feedUrl` es el RSS que se seguirá. */
data class PodcastMatch(val title: String, val author: String, val feedUrl: String, val image: String, val episodes: Int)

/** Qué hay que hacer con lo que la persona escribió en «Añadir podcast». */
internal sealed class PodcastLookup {
    /** RSS público o canal de YouTube: se sigue directamente con el flujo existente. */
    data class Feed(val url: String) : PodcastLookup()
    /** Texto libre: buscar por nombre en el directorio público. */
    data class Search(val query: String) : PodcastLookup()
    /** Enlace de Apple Podcasts: se consulta su identificador para obtener el RSS. */
    data class Apple(val id: String) : PodcastLookup()
    /** Página de programa de iVoox: su RSS público se deduce del identificador `sq_f1…`. */
    data class Ivoox(val programId: String) : PodcastLookup()
    /** Enlace de Spotify: no publica RSS; se lee el nombre del programa y se busca por nombre. */
    data class Spotify(val url: String) : PodcastLookup()
    /** Cualquier otra página web: se busca en ella el enlace RSS anunciado (`<link rel="alternate">`). */
    data class Page(val url: String) : PodcastLookup()
}

internal sealed class PodcastResolution {
    data class Feed(val url: String) : PodcastResolution()
    data class Matches(val query: String, val list: List<PodcastMatch>) : PodcastResolution()
}

/**
 * Buscar programas por nombre y aceptar enlaces normales (MMA-047). Usa solo el directorio público de Apple Podcasts
 * (sin cuenta ni clave) y páginas públicas; no hay cuentas, pagos ni RSS privados. La música local nunca sale del dispositivo.
 */
internal object PodcastDirectory {
    const val MAX_BYTES = 2 * 1024 * 1024
    private const val SEARCH_LIMIT = 12
    private val hostLike = Regex("^[A-Za-z0-9][A-Za-z0-9-]*(\\.[A-Za-z0-9-]+)+(/.*)?$")
    private val appleId = Regex("/id(\\d{3,})(?=[/?#]|$)")
    private val ivooxProgram = Regex("_sq_f1(\\d+)")
    private val feedPath = Regex("(\\.xml|\\.rss|/rss|/feed)(/|$)", RegexOption.IGNORE_CASE)

    fun looksLikeLink(raw: String): Boolean {
        val text = raw.trim()
        return text.startsWith("http://", true) || text.startsWith("https://", true) || (hostLike.matches(text) && !text.contains(' '))
    }

    fun classify(raw: String): PodcastLookup {
        val spaced = raw.trim().replace(Regex("\\s+"), " ")
        require(spaced.isNotBlank()) { "Escribe el nombre del programa o pega su enlace." }
        if (!looksLikeLink(spaced)) return PodcastLookup.Search(spaced)
        // El teclado mete espacios tras «.» y «/» al escribir un enlace («www. ivoox. com»); en un enlace no hay espacios.
        val text = spaced.replace(" ", "")
        val withScheme = if (text.contains("://")) text.replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://") else "https://$text"
        val uri = runCatching { URI(withScheme) }.getOrElse { error("El enlace no es válido.") }
        val host = uri.host.orEmpty().lowercase(Locale.ROOT).removePrefix("www.")
        val path = uri.path.orEmpty()
        return when {
            host == "youtube.com" || host == "m.youtube.com" || host == "youtu.be" -> PodcastLookup.Feed(withScheme)
            host == "podcasts.apple.com" || host == "itunes.apple.com" ->
                appleId.find(path)?.let { PodcastLookup.Apple(it.groupValues[1]) }
                    ?: error("Pega el enlace de un programa de Apple Podcasts (termina en /id y un número).")
            host == "ivoox.com" || host.endsWith(".ivoox.com") -> when {
                path.contains("feed_fg_f1") -> PodcastLookup.Feed(withScheme)
                else -> ivooxProgram.find(path)?.let { PodcastLookup.Ivoox(it.groupValues[1]) } ?: PodcastLookup.Page(withScheme)
            }
            host == "open.spotify.com" || host == "spotify.com" -> PodcastLookup.Spotify(withScheme)
            feedPath.containsMatchIn(path) -> PodcastLookup.Feed(withScheme)
            else -> PodcastLookup.Page(withScheme)
        }
    }

    fun searchUrl(query: String): String =
        // Tienda de España para que los programas en español salgan antes; el directorio es el mismo en todos los países.
        "https://itunes.apple.com/search?media=podcast&entity=podcast&country=ES&limit=$SEARCH_LIMIT&term=" + URLEncoder.encode(query, "UTF-8")

    fun lookupUrl(id: String): String {
        require(id.all { it.isDigit() } && id.length in 3..20) { "El identificador de Apple Podcasts no es válido." }
        return "https://itunes.apple.com/lookup?entity=podcast&id=$id"
    }

    fun ivooxFeed(programId: String): String {
        require(programId.all { it.isDigit() } && programId.length in 1..12) { "El enlace de iVoox no es válido." }
        return "https://feeds.ivoox.com/feed_fg_f1${programId}_filtro_1.xml"
    }

    /** Resultados del directorio de Apple (`results[]` con `collectionName`, `artistName`, `feedUrl`, `artworkUrl600`, `trackCount`). */
    fun parseAppleResults(json: String): List<PodcastMatch> {
        val root = runCatching { MiniJson.parse(json) as? Map<*, *> }.getOrNull() ?: error("El directorio de podcasts no responde correctamente. Inténtalo más tarde.")
        val results = root["results"] as? List<*> ?: return emptyList()
        return results.mapNotNull { entry ->
            val item = entry as? Map<*, *> ?: return@mapNotNull null
            val feed = (item["feedUrl"] as? String)?.trim().orEmpty().replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
            if (!feed.startsWith("https://")) return@mapNotNull null
            PodcastMatch(
                title = (item["collectionName"] as? String ?: item["trackName"] as? String).orEmpty().trim(),
                author = (item["artistName"] as? String).orEmpty().trim(),
                feedUrl = feed,
                image = (item["artworkUrl600"] as? String ?: item["artworkUrl100"] as? String).orEmpty().trim(),
                episodes = (item["trackCount"] as? Number)?.toInt() ?: 0,
            ).takeIf { it.title.isNotBlank() }
        }.distinctBy { it.feedUrl.lowercase(Locale.ROOT) }
    }

    /** Nombre del programa en una página de Spotify: `og:title` o `<title>`, sin los sufijos de la web. */
    fun pageTitle(html: String): String? {
        val og = Regex("<meta[^>]+property=[\"']og:title[\"'][^>]+content=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
            ?: Regex("<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']og:title[\"']", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
        val title = og ?: Regex("<title[^>]*>([^<]+)</title>", RegexOption.IGNORE_CASE).find(html)?.groupValues?.get(1)
        return title?.let(::plainPodcastText)?.replace(Regex("\\s*[|\\-–]\\s*(Podcast on Spotify|Spotify)\\s*$", RegexOption.IGNORE_CASE), "")
            ?.trim()?.takeIf { it.isNotBlank() }
    }

    /** RSS anunciado por una página (`<link rel="alternate" type="application/rss+xml" href=…>`), resuelto contra la página. */
    fun discoverFeed(html: String, base: String): String? {
        val links = Regex("<link\\b[^>]*>", RegexOption.IGNORE_CASE).findAll(html).map { it.value }
        val candidate = links.firstOrNull { tag ->
            Regex("type=[\"']application/(rss|atom)\\+xml[\"']", RegexOption.IGNORE_CASE).containsMatchIn(tag) &&
                Regex("rel=[\"'][^\"']*alternate[^\"']*[\"']", RegexOption.IGNORE_CASE).containsMatchIn(tag)
        } ?: return null
        val href = Regex("href=[\"']([^\"']+)[\"']", RegexOption.IGNORE_CASE).find(candidate)?.groupValues?.get(1) ?: return null
        return runCatching { URI(base).resolve(plainPodcastText(href).trim()).toString() }.getOrNull()
            ?.replaceFirst(Regex("^http://", RegexOption.IGNORE_CASE), "https://")
    }

    private fun isHtml(bytes: ByteArray): Boolean =
        Regex("<(html|!doctype\\s+html)\\b", RegexOption.IGNORE_CASE).containsMatchIn(bytes.take(2048).toByteArray().toString(Charsets.UTF_8))

    /** Convierte lo escrito en un RSS a seguir o en una lista de programas entre los que elegir. */
    fun resolve(raw: String, fetch: (String) -> ByteArray): PodcastResolution = when (val lookup = classify(raw)) {
        is PodcastLookup.Feed -> PodcastResolution.Feed(lookup.url)
        is PodcastLookup.Search -> PodcastResolution.Matches(lookup.query, search(lookup.query, fetch))
        is PodcastLookup.Apple -> {
            val matches = parseAppleResults(fetch(lookupUrl(lookup.id)).toString(Charsets.UTF_8))
            PodcastResolution.Feed(matches.firstOrNull()?.feedUrl ?: error("Apple Podcasts no publica el RSS de ese programa. Busca el programa por su nombre."))
        }
        is PodcastLookup.Ivoox -> PodcastResolution.Feed(ivooxFeed(lookup.programId))
        is PodcastLookup.Spotify -> {
            val name = pageTitle(fetch(lookup.url).toString(Charsets.UTF_8))
                ?: error("Spotify no publica el RSS. Escribe el nombre del programa para buscarlo.")
            PodcastResolution.Matches(name, search(name, fetch))
        }
        is PodcastLookup.Page -> {
            val bytes = fetch(lookup.url)
            if (!isHtml(bytes)) PodcastResolution.Feed(lookup.url)
            else {
                val html = bytes.toString(Charsets.UTF_8)
                val feed = ivooxProgram.find(html)?.let { ivooxFeed(it.groupValues[1]) } ?: discoverFeed(html, lookup.url)
                PodcastResolution.Feed(feed ?: error("No encuentro el RSS en esa página. Escribe el nombre del programa para buscarlo."))
            }
        }
    }

    private fun search(query: String, fetch: (String) -> ByteArray): List<PodcastMatch> =
        parseAppleResults(fetch(searchUrl(query)).toString(Charsets.UTF_8))
}
