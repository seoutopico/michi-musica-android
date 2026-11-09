package com.ainalluna.michimusica

import android.content.Context
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.test.core.app.ApplicationProvider
import com.ainalluna.michimusica.library.AudioCatalog
import com.ainalluna.michimusica.library.AudioSection
import com.ainalluna.michimusica.library.Song
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
class DownloadPlaybackTest {
    private fun song(id: String) = Song(id, "Igual.mp3", "Mismo título", durationMs = 120_000, uri = id.toUri())
    private val first = song("content://test/first")
    private val downloaded = song("content://test/downloaded")
    private val podcast = song("content://test/episode")
    private val library = listOf(first, downloaded, podcast)
    private fun catalog(): AudioCatalog = AudioCatalog(ApplicationProvider.getApplicationContext<Context>()).also {
        it.preferences.edit().clear().commit()
        it.classify(podcast.id, AudioSection.PODCASTS)
    }

    @Test fun musicUsesExactDownloadedUriAndMusicQueue() {
        val player = RecordingPlayer()
        playDownloadedSong(player.player, downloaded, library, catalog())
        assertEquals(listOf(first.id, downloaded.id), player.items.map { it.mediaId })
        assertEquals(downloaded.uri, player.items[player.index].localConfiguration!!.uri)
        assertEquals(0L, player.position)
        assertTrue(player.prepared && player.played)
        assertEquals("Música", player.items[player.index].mediaMetadata.extras!!.getString("source_name"))
        assertNull(player.items[player.index].mediaMetadata.extras!!.getString("playlist_uri"))
    }

    @Test fun podcastResumesSavedPositionAndExcludesMusic() {
        val catalog = catalog().also { it.savePosition(podcast.id, 42_000) }
        val player = RecordingPlayer()
        playDownloadedSong(player.player, podcast, library, catalog)
        assertEquals(listOf(podcast.id), player.items.map { it.mediaId })
        assertEquals(42_000L, player.position)
        assertEquals(false, player.shuffle)
        assertEquals(Player.REPEAT_MODE_OFF, player.repeat)
        assertTrue(player.prepared && player.played)
    }

    @Test fun currentlyPlayingPodcastKeepsLivePosition() {
        val catalog = catalog().also { it.savePosition(podcast.id, 10_000) }
        val player = RecordingPlayer(podcast.id, 63_000)
        playDownloadedSong(player.player, podcast, library, catalog)
        assertEquals(63_000L, player.position)
    }

    @Test fun finishedPodcastStartsAtZero() {
        val catalog = catalog().also { it.savePosition(podcast.id, 120_000) }
        val player = RecordingPlayer()
        playDownloadedSong(player.player, podcast, library, catalog)
        assertEquals(0L, player.position)
    }

    @Test fun missingDownloadDoesNotReplaceCurrentPlayback() {
        val player = RecordingPlayer(first.id, 8_000)
        assertThrows(IllegalArgumentException::class.java) {
            playDownloadedSong(player.player, downloaded, listOf(first, podcast), catalog())
        }
        assertTrue(player.items.isEmpty())
        assertFalse(player.prepared || player.played)
    }

    private class RecordingPlayer(currentId: String? = null, currentPosition: Long = 0) {
        var items = emptyList<MediaItem>()
        var index = -1
        var position = -1L
        var prepared = false
        var played = false
        var shuffle: Boolean? = null
        var repeat: Int? = null
        val player = Proxy.newProxyInstance(Player::class.java.classLoader, arrayOf(Player::class.java)) { _, method, args ->
            when (method.name) {
                "getCurrentMediaItem" -> currentId?.let { MediaItem.Builder().setMediaId(it).build() }
                "getCurrentPosition" -> currentPosition
                "setMediaItems" -> {
                    items = (args!![0] as List<*>).map { it as MediaItem }
                    index = args[1] as Int; position = args[2] as Long
                    null
                }
                "setShuffleModeEnabled" -> { shuffle = args!![0] as Boolean; null }
                "setRepeatMode" -> { repeat = args!![0] as Int; null }
                "prepare" -> { prepared = true; null }
                "play" -> { played = true; null }
                else -> error("Unexpected Player call: ${method.name}")
            }
        } as Player
    }
}
