package com.ainalluna.michimusica

import com.ainalluna.michimusica.podcasts.PodcastEpisode
import com.ainalluna.michimusica.podcasts.PodcastFilter
import com.ainalluna.michimusica.podcasts.PodcastShow
import com.ainalluna.michimusica.podcasts.podcastEmptyMessage
import com.ainalluna.michimusica.podcasts.podcastEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lista única de episodios con filtros Nuevos · Sin escuchar · Escuchados · Todos (MMA-054). */
class PodcastFilterTest {
    private val day = 24 * 60 * 60 * 1000L
    private val now = 100 * day
    private fun episode(id: String, title: String, daysAgo: Int) =
        PodcastEpisode(id, title, "", "https://example.org/$id.mp3", "audio/mpeg", now - daysAgo * day, 1000)
    private val dex = PodcastShow("https://feeds.example/dex", "Días Extraños", "Santiago", "", listOf(
        episode("k", "Kratom", 1), episode("p", "Piedras que levitan", 1), episode("old", "Episodio antiguo", 30)), listened = setOf("k"))
    private val nsn = PodcastShow("https://feeds.example/nsn", "Nadie Sabe Nada", "SER", "", listOf(episode("c", "Camerino", 2)))

    @Test fun allShowsNewestFirstAcrossPrograms() {
        val titles = podcastEntries(listOf(dex, nsn), PodcastFilter.ALL, "", now).map { it.second.title }
        assertEquals(listOf("Kratom", "Piedras que levitan", "Camerino", "Episodio antiguo"), titles)
    }
    @Test fun newKeepsLastThreeDaysExceptListened() {
        val titles = podcastEntries(listOf(dex, nsn), PodcastFilter.NEW, "", now).map { it.second.title }
        assertEquals(listOf("Piedras que levitan", "Camerino"), titles)
    }
    @Test fun unheardMeansDownloadedButNotListened() {
        val downloaded: (PodcastShow, PodcastEpisode) -> Boolean = { _, e -> e.id in setOf("k", "old") }
        val unheard = podcastEntries(listOf(dex), PodcastFilter.UNHEARD, "", now, downloaded).map { it.second.id }
        val heard = podcastEntries(listOf(dex), PodcastFilter.HEARD, "", now, downloaded).map { it.second.id }
        assertEquals(listOf("old"), unheard); assertEquals(listOf("k"), heard)
        assertTrue(podcastEntries(listOf(dex), PodcastFilter.UNHEARD, "", now).isEmpty())
    }
    @Test fun searchIgnoresAccentsAndMatchesProgramOrEpisode() {
        assertEquals(listOf("Kratom"), podcastEntries(listOf(dex, nsn), PodcastFilter.ALL, "KRÁTOM", now).map { it.second.title })
        assertEquals(1, podcastEntries(listOf(dex, nsn), PodcastFilter.ALL, "nadie sabe", now).size)
        assertTrue(podcastEntries(listOf(dex, nsn), PodcastFilter.ALL, "zzz", now).isEmpty())
    }
    @Test fun emptyMessagesExplainTheFilterButNotASearch() {
        assertEquals("No hay episodios nuevos en los últimos 3 días.", podcastEmptyMessage(PodcastFilter.NEW, "")!!.first)
        assertEquals("No tienes episodios descargados pendientes de escuchar.", podcastEmptyMessage(PodcastFilter.UNHEARD, "")!!.first)
        assertNull(podcastEmptyMessage(PodcastFilter.ALL, "algo"))
    }
}
