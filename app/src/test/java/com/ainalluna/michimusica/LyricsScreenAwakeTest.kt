package com.ainalluna.michimusica

import com.ainalluna.michimusica.lyrics.keepScreenOnForLyrics
import org.junit.Assert.*
import org.junit.Test

class LyricsScreenAwakeTest {
    @Test fun screenStaysOnOnlyWhileLyricsAreOpenAndPlaying() {
        assertTrue(keepScreenOnForLyrics(lyricsOpen = true, playing = true))
    }
    @Test fun pausedLyricsAllowTheSystemTimeout() {
        assertFalse(keepScreenOnForLyrics(lyricsOpen = true, playing = false))
    }
    @Test fun playingOutsideLyricsDoesNotHoldTheScreen() {
        assertFalse(keepScreenOnForLyrics(lyricsOpen = false, playing = true))
        assertFalse(keepScreenOnForLyrics(lyricsOpen = false, playing = false))
    }
}
