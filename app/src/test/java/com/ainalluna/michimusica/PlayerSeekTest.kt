package com.ainalluna.michimusica

import com.ainalluna.michimusica.ui.PODCAST_SKIP_MS
import com.ainalluna.michimusica.ui.skipSeekPosition
import com.ainalluna.michimusica.ui.playerSeekPosition
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerSeekTest {
    @Test fun seekMapsTrackFractionToMilliseconds() {
        assertEquals(90_000L, playerSeekPosition(.5f, 180_000L))
        assertEquals(180_000L, playerSeekPosition(1f, 180_000L))
    }
    @Test fun outOfRangeGesturesStayInsideTrack() {
        assertEquals(0L, playerSeekPosition(-.4f, 180_000L))
        assertEquals(180_000L, playerSeekPosition(1.4f, 180_000L))
    }
    @Test fun podcastSkipsFiveSecondsEachWayAndStaysInsideTheEpisode() {
        assertEquals(5_000L, PODCAST_SKIP_MS)
        assertEquals(65_000L, skipSeekPosition(60_000L, 180_000L, PODCAST_SKIP_MS))
        assertEquals(55_000L, skipSeekPosition(60_000L, 180_000L, -PODCAST_SKIP_MS))
        assertEquals(180_000L, skipSeekPosition(178_000L, 180_000L, PODCAST_SKIP_MS))
        assertEquals(0L, skipSeekPosition(2_000L, 180_000L, -PODCAST_SKIP_MS))
    }
    @Test fun podcastSkipToleratesUnknownDurationAndNegativePositions() {
        assertEquals(65_000L, skipSeekPosition(60_000L, 0L, PODCAST_SKIP_MS))
        assertEquals(55_000L, skipSeekPosition(60_000L, -1L, -PODCAST_SKIP_MS))
        assertEquals(5_000L, skipSeekPosition(-3_000L, 180_000L, PODCAST_SKIP_MS))
        assertEquals(0L, skipSeekPosition(-3_000L, 180_000L, -PODCAST_SKIP_MS))
    }
    @Test fun unavailableDurationAndInvalidFractionsDoNotProduceInvalidSeek() {
        assertEquals(0L, playerSeekPosition(.5f, -1L))
        assertEquals(0L, playerSeekPosition(.5f, 0L))
        assertEquals(0L, playerSeekPosition(Float.NaN, 180_000L))
        assertEquals(0L, playerSeekPosition(Float.POSITIVE_INFINITY, 180_000L))
    }
}
