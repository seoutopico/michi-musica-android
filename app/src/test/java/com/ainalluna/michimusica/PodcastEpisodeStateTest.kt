package com.ainalluna.michimusica

import com.ainalluna.michimusica.podcasts.EpisodeAction
import com.ainalluna.michimusica.podcasts.PodcastDownload
import com.ainalluna.michimusica.podcasts.episodeAction
import com.ainalluna.michimusica.podcasts.episodeLength
import com.ainalluna.michimusica.podcasts.episodeProgress
import com.ainalluna.michimusica.podcasts.episodeTimeLabel
import com.ainalluna.michimusica.podcasts.finishedEpisode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Botón único de la fila, progreso y escuchado automático (B-033, D-014). */
class PodcastEpisodeStateTest {
    @Test fun buttonFollowsTheEpisodeState() {
        assertEquals(EpisodeAction.DOWNLOAD, episodeAction(null, listened = false, current = false, playing = false))
        assertEquals(EpisodeAction.DOWNLOAD, episodeAction("missing", listened = true, current = false, playing = false))
        assertEquals(EpisodeAction.RETRY, episodeAction("error", listened = false, current = false, playing = false))
        assertEquals(EpisodeAction.RETRY, episodeAction("unavailable", listened = false, current = false, playing = false))
        assertEquals(EpisodeAction.CANCEL, episodeAction("queued", listened = false, current = false, playing = false))
        assertEquals(EpisodeAction.CANCEL, episodeAction("downloading", listened = false, current = false, playing = true))
        assertEquals(EpisodeAction.PLAY, episodeAction("done", listened = false, current = false, playing = true))
        assertEquals(EpisodeAction.PLAY, episodeAction("done", listened = false, current = true, playing = false))
        assertEquals(EpisodeAction.PAUSE, episodeAction("done", listened = true, current = true, playing = true))
        assertEquals(EpisodeAction.REPLAY, episodeAction("music", listened = true, current = false, playing = false))
    }

    @Test fun progressOnlyForStartedEpisodes() {
        assertNull(episodeProgress(0, 60_000))
        assertNull(episodeProgress(30_000, 0))
        assertEquals(.5f, episodeProgress(30_000, 60_000)!!, .001f)
        assertEquals(1f, episodeProgress(90_000, 60_000)!!, .001f)
    }

    @Test fun lengthsReadAsMinutesAndHours() {
        assertNull(episodeLength(0))
        assertEquals("1 min", episodeLength(20_000))
        assertEquals("10 min", episodeLength(9 * 60_000L + 29_000))
        assertEquals("1 h 12 min", episodeLength(72 * 60_000L))
        assertEquals("47 min", episodeTimeLabel(0, 47 * 60_000L))
        assertEquals("quedan 43 min", episodeTimeLabel(4 * 60_000L, 47 * 60_000L))
        assertEquals("47 min", episodeTimeLabel(47 * 60_000L, 47 * 60_000L))
        assertNull(episodeTimeLabel(5_000, 0))
    }

    @Test fun finishedAudioFindsItsEpisodeReceipt() {
        fun receipt(uri: String, status: String, episode: String = "e1") =
            PodcastDownload("k$uri", "https://feed", episode, "Título", "Autor", "https://audio", "audio/mpeg", "folder", uri, status)
        val downloads = listOf(receipt("content://a", "done"), receipt("content://b", "music", "e2"), receipt("content://c", "downloading", "e3"))
        assertEquals("e1", finishedEpisode(downloads, "content://a")?.episodeId)
        assertEquals("e2", finishedEpisode(downloads, "content://b")?.episodeId)
        assertNull(finishedEpisode(downloads, "content://c"))
        assertNull(finishedEpisode(downloads, "content://cancion"))
        assertNull(finishedEpisode(downloads, null))
        assertNull(finishedEpisode(listOf(receipt("", "done")), ""))
    }

    @Test fun sectionsSplitDownloadedFromNew() {
        val day = 24 * 60 * 60 * 1000L; val now = 100 * day
        fun episode(id: String, daysAgo: Int) = com.ainalluna.michimusica.podcasts.PodcastEpisode(id, id, "", "https://a/$id.mp3", "audio/mpeg", now - daysAgo * day, 60_000)
        fun done(id: String) = PodcastDownload("k$id", "https://feed", id, id, "", "https://a/$id.mp3", "audio/mpeg", "folder", "content://$id", "done")
        val show = com.ainalluna.michimusica.podcasts.PodcastShow("https://feed", "Programa", "", "",
            listOf(episode("nuevo", 1), episode("bajado", 2), episode("empezado", 20), episode("oido", 1), episode("viejo", 30)), listened = setOf("oido"))
        val downloads = listOf(done("bajado"), done("empezado"), done("oido"), done("otra").copy(folder = "otra"))
        val queue = com.ainalluna.michimusica.podcasts.listenQueue(listOf(show), downloads, "folder") { if (it == "content://empezado") 5_000 else 0 }
        assertEquals(listOf("empezado", "bajado"), queue.map { it.episode.id })
        assertEquals(listOf("nuevo"), com.ainalluna.michimusica.podcasts.newsEpisodes(listOf(show), queue, now).map { it.second.id })
    }

    @Test fun queueStartsWithTheChosenEpisode() {
        assertEquals(listOf("a", "b"), com.ainalluna.michimusica.podcasts.podcastQueueIds("b", listOf("a", "b")))
        assertEquals(listOf("x", "a", "b"), com.ainalluna.michimusica.podcasts.podcastQueueIds("x", listOf("a", "b")))
    }

    @Test fun speedCyclesThroughFourSteps() {
        assertEquals(1.2f, com.ainalluna.michimusica.podcasts.nextSpeed(1f), .001f)
        assertEquals(1f, com.ainalluna.michimusica.podcasts.nextSpeed(2f), .001f)
        assertEquals("1×", com.ainalluna.michimusica.podcasts.speedLabel(1f))
        assertEquals("1,2×", com.ainalluna.michimusica.podcasts.speedLabel(1.2f))
    }
}
