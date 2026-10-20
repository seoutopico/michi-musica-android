package com.ainalluna.michimusica

import com.ainalluna.michimusica.lyrics.isLegacySyncedLyricsName
import com.ainalluna.michimusica.lyrics.lyricsFileName
import com.ainalluna.michimusica.lyrics.lyricsMimeType
import org.junit.Assert.*
import org.junit.Test

class LyricsFileNamesTest {
    private val stem = "No Doubt - It's My Life"

    @Test fun syncedLyricsUseLrcWithAGenericTypeSoAndroidKeepsTheName() {
        assertEquals("$stem.lrc", lyricsFileName(stem, synced = true))
        assertEquals("application/octet-stream", lyricsMimeType(synced = true))
    }

    @Test fun plainLyricsStayAsTextFiles() {
        assertEquals("$stem.txt", lyricsFileName(stem, synced = false))
        assertEquals("text/plain", lyricsMimeType(synced = false))
    }

    @Test fun legacyNamesProducedByTheOldBugAreRecognised() {
        assertTrue(isLegacySyncedLyricsName(stem, "$stem.lrc.txt"))
        assertTrue(isLegacySyncedLyricsName(stem, "$stem.lrc (1).txt"))
        assertTrue(isLegacySyncedLyricsName(stem, "$stem.lrc (12).txt"))
    }

    @Test fun correctNamesAndOtherSongsAreNotLegacy() {
        assertFalse(isLegacySyncedLyricsName(stem, "$stem.lrc"))
        assertFalse(isLegacySyncedLyricsName(stem, "$stem.txt"))
        assertFalse(isLegacySyncedLyricsName(stem, "Pink - Try.lrc.txt"))
        assertFalse(isLegacySyncedLyricsName(stem, "$stem.lrc (1).lrc"))
        assertFalse(isLegacySyncedLyricsName(stem, "$stem 2.lrc.txt"))
    }

    @Test fun regexCharactersInTitlesAreTreatedLiterally() {
        val tricky = "P!nk - Just Like A Pill (Official Video) [JDKGWaCglRM]"
        assertTrue(isLegacySyncedLyricsName(tricky, "$tricky.lrc.txt"))
        assertFalse(isLegacySyncedLyricsName(tricky, "P!nk - Just Like A Pill (Official Video) XJDKGWaCglRMX.lrc.txt"))
    }
}
