package com.ainalluna.michimusica

import com.ainalluna.michimusica.ui.fastScrollFraction
import com.ainalluna.michimusica.ui.fastScrollTarget
import org.junit.Assert.assertEquals
import org.junit.Test

/** Agarre de desplazamiento rápido de Biblioteca (B-036). */
class FastScrollTest {
    @Test fun `arriba del todo el agarre está en cero`() = assertEquals(0f, fastScrollFraction(0, 0, 200, 8, 130), 0f)

    @Test fun `al final de la lista el agarre llega a uno`() = assertEquals(1f, fastScrollFraction(122, 0, 200, 8, 130), 0f)

    @Test fun `a media fila suma la parte proporcional`() = assertEquals(61.5f / 122f, fastScrollFraction(61, 100, 200, 8, 130), 0.0001f)

    @Test fun `una lista que cabe entera no mueve el agarre`() = assertEquals(0f, fastScrollFraction(0, 0, 200, 8, 8), 0f)

    @Test fun `arrastrar a la mitad lleva al elemento central con su desplazamiento`() = assertEquals(61 to 100, fastScrollTarget(61.5f / 122f, 8, 130, 200))

    @Test fun `arrastrar fuera de los límites se queda en los extremos`() {
        assertEquals(0 to 0, fastScrollTarget(-1f, 8, 130, 200))
        assertEquals(122 to 0, fastScrollTarget(2f, 8, 130, 200))
    }

    @Test fun `ida y vuelta entre posición y destino`() {
        val (index, offset) = fastScrollTarget(0.25f, 8, 130, 200)
        assertEquals(0.25f, fastScrollFraction(index, offset, 200, 8, 130), 0.01f)
    }
}
