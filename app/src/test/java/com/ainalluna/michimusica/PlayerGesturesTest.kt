package com.ainalluna.michimusica

import com.ainalluna.michimusica.ui.progressTarget
import com.ainalluna.michimusica.ui.swipeTrackAction
import org.junit.Assert.assertEquals
import org.junit.Test

/** Barra fluida y deslizamiento de la carátula en Ahora suena (MMA-049). */
class PlayerGesturesTest {
    @Test fun swipeLeftGoesNextAndRightGoesPreviousOnlyPastThreshold() {
        assertEquals(1, swipeTrackAction(-120f, 100f, canPrevious = true, canNext = true))
        assertEquals(-1, swipeTrackAction(120f, 100f, canPrevious = true, canNext = true))
        assertEquals(0, swipeTrackAction(-60f, 100f, canPrevious = true, canNext = true))
        assertEquals(0, swipeTrackAction(60f, 100f, canPrevious = true, canNext = true))
    }
    @Test fun swipeRespectsQueueLimitsAndInvalidInput() {
        assertEquals(0, swipeTrackAction(-300f, 100f, canPrevious = true, canNext = false))
        assertEquals(0, swipeTrackAction(300f, 100f, canPrevious = false, canNext = true))
        assertEquals(0, swipeTrackAction(Float.NaN, 100f, canPrevious = true, canNext = true))
        assertEquals(0, swipeTrackAction(-300f, 0f, canPrevious = true, canNext = true))
    }
    @Test fun progressAimsAheadOnlyWhileAdvancing() {
        assertEquals(.5f, progressTarget(50_000, 100_000, advancing = false, lookaheadMs = 500), 1e-6f)
        assertEquals(.505f, progressTarget(50_000, 100_000, advancing = true, lookaheadMs = 500), 1e-6f)
        assertEquals(1f, progressTarget(99_900, 100_000, advancing = true, lookaheadMs = 500), 1e-6f)
        assertEquals(0f, progressTarget(-10, 100_000, advancing = false, lookaheadMs = 500), 1e-6f)
        assertEquals(0f, progressTarget(50_000, 0, advancing = true, lookaheadMs = 500), 1e-6f)
    }
}
