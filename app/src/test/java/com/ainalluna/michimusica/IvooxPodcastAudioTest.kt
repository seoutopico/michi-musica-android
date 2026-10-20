package com.ainalluna.michimusica

import com.ainalluna.michimusica.podcasts.*
import org.junit.Assert.*
import org.junit.Test

class IvooxPodcastAudioTest {
    private val feedAudio = "https://www.ivoox.com/dex-10x02_mf_180437551_feed_1.mp3?d=1789295637"

    @Test fun resolvesPublicDownloadForTheSameRssEpisode() {
        val result = IvooxPodcastAudio.resolve(feedAudio) { id ->
            assertEquals("180437551", id)
            "/listen_md_${id}_1.mp3?t=public%2Bsignature"
        }
        assertEquals("https://www.ivoox.com/listen_md_180437551_1.mp3?t=public%2Bsignature", result)
    }

    @Test fun acceptsCanonicalAbsolutePublicDownload() {
        val url = "https://ivoox.com/listen_md_180437551_1.mp3?t=public"
        assertEquals(url, IvooxPodcastAudio.resolve(feedAudio) { url })
        assertEquals("180437551", IvooxPodcastAudio.episodeId(feedAudio.replace("www.ivoox.com", "ivoox.com")))
        assertEquals("https://www.ivoox.com/audio_rf_180437551_1.html", IvooxPodcastAudio.referer(feedAudio))
        assertNull(IvooxPodcastAudio.referer("https://example.org/episode.mp3"))
    }

    @Test fun unrelatedFeedsAndLookalikeHostsDoNotCallIvoox() {
        listOf("https://example.org/episode.mp3", feedAudio.replace("www.ivoox.com", "notivoox.com"),
            feedAudio.replace("www.ivoox.com", "www.ivoox.com.example.org"),
            "https://www.ivoox.com/other.mp3", "https://www.ivoox.com/_mf_123_feed_1.mp3").forEach { url ->
            assertEquals(url, IvooxPodcastAudio.resolve(url) { fail("Unexpected iVoox lookup"); "" })
        }
    }

    @Test fun rejectsMismatchedEpisodeAndUntrustedDestinations() {
        listOf("/listen_md_999_1.mp3", "//example.org/listen_md_180437551_1.mp3",
            "https://www.ivoox.com.example.org/listen_md_180437551_1.mp3",
            "http://www.ivoox.com/listen_md_180437551_1.mp3", "https://localhost/listen_md_180437551_1.mp3",
            "https://user:pass@www.ivoox.com/listen_md_180437551_1.mp3", "/login", "").forEach { url ->
            assertTrue(url, runCatching { IvooxPodcastAudio.resolve(feedAudio) { url } }.isFailure)
        }
    }

    @Test fun resolvesExpiringLinksAgainOnEveryRetry() {
        var calls = 0
        val lookup: (String) -> String = { "/listen_md_${it}_1.mp3?t=${++calls}" }
        assertNotEquals(IvooxPodcastAudio.resolve(feedAudio, lookup), IvooxPodcastAudio.resolve(feedAudio, lookup))
        assertEquals(2, calls)
    }

    @Test fun networkFailureRemainsRetryableInsteadOfClaimingPreview() {
        val failure = java.net.SocketTimeoutException()
        assertSame(failure, runCatching { IvooxPodcastAudio.resolve(feedAudio) { throw failure } }.exceptionOrNull())
    }

    @Test fun cancellationIsNotConvertedIntoUnavailableAudio() {
        val cancellation = java.util.concurrent.CancellationException()
        assertSame(cancellation, runCatching { IvooxPodcastAudio.resolve(feedAudio) { throw cancellation } }.exceptionOrNull())
    }

    @Test fun realDexDurationsAcceptFullDownloadButRejectRssSamples() {
        requireCompletePodcast(7880000L, 7880568L)
        requireCompletePodcast(3187000L, 3187670L)
        assertTrue(runCatching { requireCompletePodcast(7880000L, 727353L) }.exceptionOrNull() is PodcastPreviewException)
        assertTrue(runCatching { requireCompletePodcast(3187000L, 687360L) }.exceptionOrNull() is PodcastPreviewException)
    }
}
