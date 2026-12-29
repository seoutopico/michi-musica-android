package com.ainalluna.michimusica

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.height
import androidx.core.net.toUri
import com.ainalluna.michimusica.library.Song
import com.ainalluna.michimusica.ui.HomeNavigation
import com.ainalluna.michimusica.ui.MichiSkin
import com.ainalluna.michimusica.ui.MichiTheme
import com.ainalluna.michimusica.ui.PlayerHome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Ahora suena debe caber entera en un móvil de 360×640 dp sin desplazamiento y nada debe moverse al cambiar el título (MMA-048/050).
 * Fallo real que detecta: en la 1.16.4 una fila extra de 40 dp empujó Azar · Repetir · Letra fuera de la pantalla.
 * Solo se ejecuta en `testDebugUnitTest` (Robolectric vive en `testDebug`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xxhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PlayerLayoutTest {
    @get:Rule val rule = createComposeRule()

    private val shortTitle = "Luz de septiembre"
    private val longTitle = "Luz de septiembre — una noche junto al mar"

    @Test fun musicFitsAt1_0() = assertFitsWithoutScroll(podcast = false, fontScale = 1f)
    @Test fun podcastFitsAt1_0() = assertFitsWithoutScroll(podcast = true, fontScale = 1f)
    @Test fun musicControlsStableAt1_3() = assertControlsStableWhenScrollable(podcast = false, fontScale = 1.3f)
    @Test fun podcastControlsStableAt1_3() = assertControlsStableWhenScrollable(podcast = true, fontScale = 1.3f)

    /** Escala 1.0: todo cabe en la ventana (nada recortado por el desplazamiento) y Reproducir no cambia de altura entre títulos. */
    private fun assertFitsWithoutScroll(podcast: Boolean, fontScale: Float) {
        var title by mutableStateOf(shortTitle)
        rule.setContent { PlayerUnderTest(title, podcast, fontScale) }

        val playTopShort = assertEverythingVisible(podcast)
        rule.runOnIdle { title = longTitle }
        rule.waitForIdle()
        val playTopLong = assertEverythingVisible(podcast)
        assertSameHeight(playTopShort, playTopLong)
    }

    /** Escala 1.3: la ficha admite desplazamiento; solo se exige que Reproducir no se mueva y que Dormir exista. */
    private fun assertControlsStableWhenScrollable(podcast: Boolean, fontScale: Float) {
        var title by mutableStateOf(shortTitle)
        rule.setContent { PlayerUnderTest(title, podcast, fontScale) }

        rule.onNodeWithText("Dormir").assertExists()
        val playTopShort = playButtonTop()
        rule.runOnIdle { title = longTitle }
        rule.waitForIdle()
        rule.onNodeWithText("Dormir").assertExists()
        assertSameHeight(playTopShort, playButtonTop())
    }

    private fun assertEverythingVisible(podcast: Boolean): Dp {
        val rootBottom = rule.onRoot().getBoundsInRoot().bottom
        // Con un pódcast la fila es Velocidad · Notas · Dormir y debajo va «Después» (D-014).
        (if (podcast) listOf("Velocidad", "Notas", "Dormir", "Después") else listOf("Azar", "Letra", "Dormir")).forEach { label ->
            val node = rule.onNodeWithText(label)
            node.assertIsDisplayed()
            val unclipped = node.getUnclippedBoundsInRoot()
            val clipped = node.getBoundsInRoot()
            assertTrue("«$label» acaba en ${unclipped.bottom} y la ventana en $rootBottom", unclipped.bottom <= rootBottom)
            // La columna desplazable recorta lo que no cabe: si los límites visibles son menores que los reales, la fila está cortada.
            assertEquals("«$label» queda recortada por el desplazamiento", unclipped.bottom.value, clipped.bottom.value, 0.5f)
            assertEquals("«$label» queda recortada por el desplazamiento", unclipped.top.value, clipped.top.value, 0.5f)
        }
        // Recorrido de desplazamiento que queda: solo se tolera lo que cabe en el relleno inferior de 8 dp de la columna,
        // porque ahí no hay contenido que ocultar. Una fila de más (40 dp en la 1.16.4) supera ese margen con claridad.
        rule.onAllNodes(hasScrollAction()).fetchSemanticsNodes().forEach { node ->
            val range = node.config.getOrNull(SemanticsProperties.VerticalScrollAxisRange) ?: return@forEach
            val overflowDp = range.maxValue() / rule.density.density
            println("PlayerLayoutTest: ventana ${rule.onRoot().getBoundsInRoot().height}, nodo desplazable ${node.boundsInRoot.height / rule.density.density} dp, sobrante ${overflowDp} dp")
            assertTrue("La pantalla se desplaza ${overflowDp} dp; debería caber entera", overflowDp <= 8f)
        }
        return playButtonTop()
    }

    private fun playButtonTop(): Dp = rule.onNodeWithContentDescription("Reproducir").getUnclippedBoundsInRoot().top

    private fun assertSameHeight(short: Dp, long: Dp) =
        assertEquals("Reproducir se mueve al cambiar el título", short.value, long.value, 0.5f)

    @Composable
    private fun PlayerUnderTest(title: String, podcast: Boolean, fontScale: Float) {
        val song = Song("test", "Luz.mp3", title, "Brisa", durationMs = 248_000, uri = "content://test/luz".toUri())
        // Modo inspección: SongArtwork no lee carátulas. Densidad fijada para controlar la escala de texto.
        CompositionLocalProvider(LocalInspectionMode provides true,
            LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
            MichiTheme(MichiSkin.MIDNIGHT) {
                Scaffold(bottomBar = { HomeNavigation(0) {} }) { padding ->
                    PlayerHome(song, false, 84_000, 248_000, false, false, true, true, true, false, false,
                        "Noches tranquilas", 0, {}, {}, {}, {}, {}, {}, {}, {}, {}, Modifier.padding(padding),
                        podcast = podcast, onDelete = {}, onClassify = {}, onSpeed = {}, onNotes = {},
                        nextTitle = "Realidad virtual: cuando el cerebro dice basta".takeIf { podcast })
                }
            }
        }
    }
}
