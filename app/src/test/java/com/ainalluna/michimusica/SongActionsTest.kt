package com.ainalluna.michimusica

import com.ainalluna.michimusica.ui.classifyActionLabel
import com.ainalluna.michimusica.ui.closeNowPlayingAfterSongVanished
import com.ainalluna.michimusica.ui.deleteActionLabel
import com.ainalluna.michimusica.ui.songActionLabels
import org.junit.Assert.*
import org.junit.Test

class SongActionsTest {
    @Test fun labelsNameTheKindOfAudioBeingHandled() {
        assertEquals("Borrar canción", deleteActionLabel(podcast = false))
        assertEquals("Borrar descarga", deleteActionLabel(podcast = true))
        assertEquals("Marcar como podcast", classifyActionLabel(podcast = false))
        assertEquals("Marcar como música", classifyActionLabel(podcast = true))
    }

    @Test fun destructiveActionIsAlwaysLastAndOnlyOfferedActionsAppear() {
        assertEquals(listOf("Marcar como podcast", "Borrar canción"), songActionLabels(podcast = false, canClassify = true, canDelete = true))
        assertEquals(listOf("Borrar descarga"), songActionLabels(podcast = true, canClassify = false, canDelete = true))
        assertEquals(listOf("Marcar como música"), songActionLabels(podcast = true, canClassify = true, canDelete = false))
        assertTrue(songActionLabels(podcast = false, canClassify = false, canDelete = false).isEmpty())
    }

    @Test fun organisingActionsComeFirstAndDeleteStaysLast() {
        assertEquals(listOf("Etiquetas…", "Parecidas a esta", "Añadir a lista…", "Marcar como podcast", "Borrar canción"),
            songActionLabels(podcast = false, canClassify = true, canDelete = true, canTags = true, canSimilar = true, canAddToList = true))
        assertEquals(listOf("Etiquetas…", "Marcar como música", "Borrar descarga"),
            songActionLabels(podcast = true, canClassify = true, canDelete = true, canTags = true))
    }

    @Test fun nowPlayingClosesOnlyWhenAShownSongDisappears() {
        assertTrue(closeNowPlayingAfterSongVanished(hadSong = true, hasSong = false))
        assertFalse(closeNowPlayingAfterSongVanished(hadSong = false, hasSong = false)) // arranque o recreación sin biblioteca cargada
        assertFalse(closeNowPlayingAfterSongVanished(hadSong = true, hasSong = true)) // borrar la actual con siguiente en cola
        assertFalse(closeNowPlayingAfterSongVanished(hadSong = false, hasSong = true))
    }
}
