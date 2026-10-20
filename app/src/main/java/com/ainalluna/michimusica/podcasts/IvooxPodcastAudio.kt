package com.ainalluna.michimusica.podcasts

import java.net.URI
import org.json.JSONObject

/** The public website's download action can provide full audio where its RSS provides a sample. */
internal object IvooxPodcastAudio {
    private val feedAudio = Regex("/[^/]+_mf_([0-9]{1,20})_feed_1\\.mp3")

    fun episodeId(audio: String): String? {
        val uri = runCatching { URI(publicHttps(audio)) }.getOrNull() ?: return null
        if (uri.host !in setOf("ivoox.com", "www.ivoox.com")) return null
        return feedAudio.matchEntire(uri.rawPath)?.groupValues?.get(1)
    }

    fun referer(audio: String): String? = episodeId(audio)?.let(::episodePage)

    private fun episodePage(id: String) = "https://www.ivoox.com/audio_rf_${id}_1.html"

    // Called only after re-reading the feed and applying its public-episode filters.
    // Resolve on each attempt: the public download URL expires and must not be stored.
    fun resolve(audio: String, lookup: (String) -> String = ::lookupPublicDownload): String {
        val id = episodeId(audio) ?: return audio
        val raw = lookup(id)
        require(raw.isNotBlank()) { "iVoox no ofrece una descarga pública de este episodio ahora. Reinténtalo más tarde." }
        val target = URI(publicHttps(URI("https://www.ivoox.com/").resolve(raw).toString()))
        require(target.host in setOf("ivoox.com", "www.ivoox.com") && target.rawPath == "/listen_md_${id}_1.mp3") {
            "No se pudo comprobar el enlace de descarga de iVoox. Reinténtalo más tarde."
        }
        return target.toString()
    }

    private fun lookupPublicDownload(id: String): String {
        val response = PodcastNetwork.bytes("https://vcore-web.ivoox.com/v1/public/audios/$id/download-url", 64 * 1024, episodePage(id))
        return try {
            JSONObject(response.toString(Charsets.UTF_8)).optJSONObject("data")?.optString("downloadUrl").orEmpty()
        } catch (failure: org.json.JSONException) {
            throw IllegalStateException("iVoox no ha devuelto un enlace de descarga válido. Reinténtalo más tarde.", failure)
        }
    }
}
