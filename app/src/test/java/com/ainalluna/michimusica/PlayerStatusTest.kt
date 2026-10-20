package com.ainalluna.michimusica

import com.ainalluna.michimusica.ui.PlayerStatus
import com.ainalluna.michimusica.ui.playerStatus
import org.junit.Assert.assertEquals
import org.junit.Test

/** Ranura de estado de Ahora suena (MMA-048): nada parpadea en un cambio de pista normal y el error siempre se ve. */
class PlayerStatusTest {
    @Test fun normalTrackChangeShowsNothing() {
        assertEquals(PlayerStatus.NONE, playerStatus(failed = false, preparing = true, preparingLongEnough = false))
        assertEquals(PlayerStatus.NONE, playerStatus(failed = false, preparing = false, preparingLongEnough = false))
        assertEquals(PlayerStatus.NONE, playerStatus(failed = false, preparing = false, preparingLongEnough = true))
    }
    @Test fun longPreparationIsAnnounced() {
        assertEquals(PlayerStatus.PREPARING, playerStatus(failed = false, preparing = true, preparingLongEnough = true))
    }
    @Test fun failureWinsImmediately() {
        assertEquals(PlayerStatus.FAILED, playerStatus(failed = true, preparing = true, preparingLongEnough = false))
        assertEquals(PlayerStatus.FAILED, playerStatus(failed = true, preparing = false, preparingLongEnough = false))
    }
}
