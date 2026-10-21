package com.ainalluna.michimusica

import com.ainalluna.michimusica.podcasts.*
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

class PodcastStoreTest {
    private fun fixture() = PodcastState(listOf(PodcastShow("https://example.org/feed", "Café 🐈", "Aina", "", listOf(
        PodcastEpisode("one", "Uno", "Descripción", "https://example.org/a.mp3", "audio/mpeg", 12, 300, isNew = true)
    ), 77, seen = setOf("one", "old"), listened = setOf("old"))), listOf(
        PodcastDownload("key", "https://example.org/feed", "one", "Uno", "Café", "https://example.org/a.mp3", "audio/mpeg", "content://folder", "content://file", "done")
    ), false, true)
    private fun bytes(state: PodcastState) = ByteArrayOutputStream().also { PodcastStore.write(state, it) }.toByteArray()
    @Test fun preservesFollowingNewsReceiptsAndPreferences() {
        val original = fixture()
        assertEquals(original, PodcastStore.read(ByteArrayInputStream(bytes(original))))
    }
    @Test fun emptyIsAValidState() { assertEquals(PodcastState(), PodcastStore.read(ByteArrayInputStream(bytes(PodcastState())))) }
    @Test fun truncatedSnapshotIsNotTreatedAsEmpty() {
        val content = bytes(fixture())
        assertTrue(runCatching { PodcastStore.read(ByteArrayInputStream(content.copyOf(content.size - 10))) }.isFailure)
    }
    @Test fun version1SnapshotsWithoutListenedStillLoad() {
        // Formato anterior a 1.17.2: sin la lista de escuchados.
        val out = ByteArrayOutputStream(); val d = java.io.DataOutputStream(out)
        d.writeInt(1); d.writeBoolean(true); d.writeBoolean(false)
        d.writeInt(1)
        listOf("https://example.org/feed", "Café", "Aina", "", "").forEach(d::writeUTF)
        d.writeLong(77); d.writeInt(0)
        d.writeInt(1); d.writeUTF("one")
        d.writeInt(0)
        d.writeInt(0); d.flush()
        val state = PodcastStore.read(ByteArrayInputStream(out.toByteArray()))
        assertEquals(setOf("one"), state.shows.single().seen); assertTrue(state.shows.single().listened.isEmpty())
    }
    @Test fun listenedSurvivesRefreshAndClearsNew() {
        val previous = fixture().shows.single().copy(listened = setOf("one"))
        val merged = mergePodcast(previous, previous.copy(listened = emptySet(), episodes = previous.episodes + PodcastEpisode("two", "Dos", "", "https://example.org/b.mp3", "audio/mpeg", 13, 300)), 100)
        assertEquals(setOf("one"), merged.listened)
    }
    @Test fun wrongVersionAndTrailingBytesAreRejected() {
        val wrong = bytes(fixture()); wrong[3] = 99
        assertTrue(runCatching { PodcastStore.read(ByteArrayInputStream(wrong)) }.isFailure)
        assertTrue(runCatching { PodcastStore.read(ByteArrayInputStream(bytes(fixture()) + byteArrayOf(1))) }.isFailure)
    }
}
