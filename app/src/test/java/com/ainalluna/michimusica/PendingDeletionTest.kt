package com.ainalluna.michimusica

import com.ainalluna.michimusica.library.deletionMessage
import com.ainalluna.michimusica.library.episodeHeard
import com.ainalluna.michimusica.library.removedWithIndices
import com.ainalluna.michimusica.library.restoreRemoved
import com.ainalluna.michimusica.podcasts.PodcastDownload
import com.ainalluna.michimusica.podcasts.PodcastEpisode
import com.ainalluna.michimusica.podcasts.PodcastShow
import com.ainalluna.michimusica.podcasts.listenedDownloadUris
import com.ainalluna.michimusica.ui.swipeDeletes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Borrado con «Deshacer» (B-039, D-019). */
class PendingDeletionTest {
    @Test fun undoReturnsEveryItemToItsPlace() {
        val original = listOf("a", "b", "c", "d", "e")
        val list = original.toMutableList()
        val removed = removedWithIndices(list) { it in setOf("b", "d", "e") }
        list.removeAll { it in setOf("b", "d", "e") }
        assertEquals(listOf("a", "c"), list)
        restoreRemoved(list, removed)
        assertEquals(original, list)
    }

    @Test fun undoStillWorksWhenTheListShrankMeanwhile() {
        val list = mutableListOf("a", "b", "c")
        val removed = removedWithIndices(list) { it == "c" }
        list.clear(); list.add("a")
        restoreRemoved(list, removed)
        assertEquals(listOf("a", "c"), list)
    }

    @Test fun duplicatesInAQueueKeepTheirPlaces() {
        val queue = mutableListOf("x", "gone", "y", "gone")
        val removed = removedWithIndices(queue) { it == "gone" }
        queue.removeAll { it == "gone" }
        restoreRemoved(queue, removed)
        assertEquals(listOf("x", "gone", "y", "gone"), queue)
    }

    @Test fun barTextNamesWhatWasDeleted() {
        assertEquals("Canción borrada", deletionMessage(1, podcast = false))
        assertEquals("3 canciones borradas", deletionMessage(3, podcast = false))
        assertEquals("Descarga borrada", deletionMessage(1, podcast = true))
        assertEquals("3 descargas borradas", deletionMessage(3, podcast = true))
    }

    @Test fun rowIsDeletedOnlyPastAThirdOfItsWidth() {
        assertFalse(swipeDeletes(0f, 360))
        assertFalse(swipeDeletes(-119f, 360))
        assertTrue(swipeDeletes(-120f, 360))
        assertTrue(swipeDeletes(-360f, 360))
        assertFalse(swipeDeletes(-200f, 0)) // fila aún sin medir
        assertFalse(swipeDeletes(200f, 360)) // hacia la derecha no borra
    }

    @Test fun heardMeansFinishedOrMarkedInTheShow() {
        assertTrue(episodeHeard(durationMs = 60_000, position = 60_000, listened = false))
        assertTrue(episodeHeard(durationMs = 60_000, position = 0, listened = true))
        assertFalse(episodeHeard(durationMs = 60_000, position = 59_000, listened = false))
        assertFalse(episodeHeard(durationMs = 0, position = 5_000, listened = false)) // sin duración conocida no se da por terminado
    }

    @Test fun listenedDownloadsAreTheOnesOfThisFolderMarkedInTheirShow() {
        fun episode(id: String) = PodcastEpisode(id, id, "", "https://example.test/$id.mp3", "audio/mpeg", 0, 0, "")
        fun download(id: String, folder: String = "folder", status: String = "done", uri: String = "uri-$id") =
            PodcastDownload("key-$id", "show", id, id, "", "", "audio/mpeg", folder, uri, status)
        val show = PodcastShow("show", "Programa", "", "", listOf(episode("heard"), episode("pending"), episode("elsewhere"), episode("music")), listened = setOf("heard", "elsewhere", "music"))
        val downloads = listOf(download("heard"), download("pending"), download("elsewhere", folder = "other"), download("music", status = "music"))
        assertEquals(setOf("uri-heard"), listenedDownloadUris(listOf(show), downloads, "folder"))
    }
}
