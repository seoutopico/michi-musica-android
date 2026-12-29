package com.ainalluna.michimusica

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.core.net.toUri
import com.ainalluna.michimusica.podcasts.*
import com.ainalluna.michimusica.ui.MichiSkin
import com.ainalluna.michimusica.ui.MichiTheme
import com.ainalluna.michimusica.youtube.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h740dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DownloadActionTest {
    @get:Rule val rule = createComposeRule()
    private val folder = "content://test/tree/music".toUri()
    private val receipt = SavedDownload(folder.toString(), "content://test/document/exact-copy", "Luz (2).mp3")

    @Test fun searchMidnight() = search(MichiSkin.MIDNIGHT, 1f)
    @Test fun searchRoseLargeText() = search(MichiSkin.ROSE, 1.3f)
    @Test fun podcastMidnight() = podcast(MichiSkin.MIDNIGHT, 1f)
    @Test fun podcastRoseLargeText() = podcast(MichiSkin.ROSE, 1.3f)

    private fun search(skin: MichiSkin, scale: Float) {
        val result = YouTubeResult("test-video", "Luz de septiembre — una canción con título largo", "Brisa", 120, "")
        var state by mutableStateOf(SearchUiState(query = "Luz", submitted = "Luz", results = listOf(result), downloadingId = result.id, progress = 70))
        var played: String? = null
        var viewed: String? = null
        var ready by mutableStateOf(true)
        rule.setContent {
            TestTheme(skin, scale) {
                SearchContent(state, true, {}, {}, { viewed = it.id }, {}, {}, onPlayDownloaded = { played = state.savedDownloads[it.id]?.uri }, playbackReady = ready)
            }
        }
        // Fila con botón único (B-037): mientras guarda enseña el avance; al terminar, Reproducir en el mismo sitio.
        val play = "Reproducir ${result.title}"
        rule.onNodeWithContentDescription(play).assertDoesNotExist()
        rule.onNodeWithText("Guardando · 70 %").assertExists()
        rule.onNodeWithText("Buscar en YouTube").assertDoesNotExist()
        rule.runOnIdle { state = state.copy(downloadingId = null, savedDownloads = mapOf(result.id to receipt)) }
        rule.onNodeWithContentDescription(play).performScrollTo().assertIsDisplayed().assertIsEnabled()
        rule.runOnIdle { assertNull("Completion must not autoplay", played) }
        rule.onNodeWithContentDescription(play).performClick()
        rule.runOnIdle { assertEquals(receipt.uri, played); assertNull("El botón no abre el vídeo", viewed); ready = false }
        rule.onNodeWithContentDescription(play).assertIsNotEnabled()
        rule.onNodeWithText("En tu biblioteca", substring = true).assertExists()
        // Tocar la fila abre el vídeo y no reproduce el archivo (D-018).
        rule.runOnIdle { played = null }
        rule.onNodeWithText(result.title).performClick()
        rule.runOnIdle { assertEquals(result.id, viewed); assertNull(played) }
    }

    @Test fun searchRecents() {
        var state by mutableStateOf(SearchUiState(recents = listOf("isla bonita", "cirque du soleil")))
        var repeated: String? = null
        var cleared = false
        rule.setContent {
            TestTheme(MichiSkin.MIDNIGHT, 1f) {
                SearchContent(state, true, { state = state.copy(query = it) }, {}, {}, {}, {}, onRecent = { repeated = it },
                    onForgetRecent = { state = state.copy(recents = state.recents - it) }, onClearRecents = { cleared = true })
            }
        }
        // Al entrar se ven las búsquedas recientes (D-018) y el campo dice dónde busca.
        rule.onNodeWithText("Buscar en YouTube").assertExists()
        rule.onNodeWithText("Recientes").assertExists()
        rule.onNodeWithText("cirque du soleil").performClick()
        rule.runOnIdle { assertEquals("cirque du soleil", repeated) }
        rule.onNodeWithContentDescription("Quitar isla bonita de recientes").performClick()
        rule.onNodeWithText("isla bonita").assertDoesNotExist()
        rule.onNodeWithText("Borrar").performClick()
        rule.runOnIdle { assertTrue(cleared); state = state.copy(recents = emptyList()) }
        rule.onNodeWithText("Busca una canción o pega un enlace de YouTube.").assertExists()
    }

    private fun podcast(skin: MichiSkin, scale: Float) {
        val episode = PodcastEpisode("episode", "Un episodio largo para comprobar la lectura", "Descripción", "https://example.test/audio.mp3", "audio/mpeg", 1, 120_000)
        val show = PodcastShow("https://example.test/feed", "Programa de prueba", "Autora", "", listOf(episode))
        val entry = PodcastDownload("key", show.url, episode.id, episode.title, show.author, episode.audio, episode.mime, folder.toString())
        val nav = PodcastNavigation().apply { showUrl = show.url; filter = PodcastFilter.ALL }
        var state by mutableStateOf(PodcastState(shows = listOf(show), downloads = listOf(entry)))
        var played: String? = null
        rule.setContent {
            TestTheme(skin, scale) {
                LazyColumn(Modifier.fillMaxSize()) {
                    podcastItems(nav, state, emptyMap(), folder, { _, _ -> }, {}, {}, onPlayDownloaded = { played = it })
                }
            }
        }
        // Fila con botón único (B-033): sin descargar ofrece Descargar; al terminar, Reproducir en el mismo sitio.
        val play = "Reproducir ${episode.title}"
        rule.onNodeWithContentDescription(play).assertDoesNotExist()
        rule.onNodeWithContentDescription("Cancelar la descarga de ${episode.title}").assertExists()
        rule.runOnIdle { state = state.copy(downloads = listOf(entry.copy(status = "done", uri = receipt.uri))) }
        rule.onNodeWithContentDescription(play).performScrollTo().assertIsDisplayed().assertIsEnabled()
        rule.runOnIdle { assertNull("Completion must not autoplay", played) }
        rule.onNodeWithContentDescription(play).performClick()
        rule.runOnIdle {
            assertEquals(receipt.uri, played)
            assertEquals(show.url, nav.showUrl)
            assertEquals(PodcastTab.FOLLOWING, nav.tab)
            assertNull("El botón no abre la ficha", nav.detail)
            state = state.copy(downloads = listOf(entry.copy(status = "music", uri = receipt.uri)))
            played = null
        }
        rule.onNodeWithContentDescription(play).performScrollTo().assertIsEnabled().performClick()
        rule.runOnIdle { assertEquals(receipt.uri, played) }
        rule.onNodeWithText("Guardado en Música", substring = true).assertExists()
        // Tocar la fila abre la ficha y no reproduce (D-014).
        rule.runOnIdle { played = null }
        rule.onNodeWithText(episode.title).performClick()
        rule.runOnIdle { assertEquals(episode.id, nav.detail?.second?.id); assertNull(played) }
    }

    @Composable private fun TestTheme(skin: MichiSkin, scale: Float, content: @Composable () -> Unit) {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalInspectionMode provides true, LocalDensity provides Density(density.density, scale)) {
            MichiTheme(skin, content = content)
        }
    }
}
