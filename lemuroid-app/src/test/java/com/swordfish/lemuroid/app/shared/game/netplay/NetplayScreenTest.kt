package com.swordfish.lemuroid.app.shared.game.netplay

import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Error
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Phase
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Status
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayScreen.CONNECTING
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayScreen.LEFT
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayScreen.LOST
import com.swordfish.lemuroid.app.shared.game.netplay.NetplayScreen.NONE
import org.junit.Assert.assertEquals
import org.junit.Test

/** Spec 0019: a tela do convidado no "Jogar com amigos" (Conectando, A conexão caiu, Desconectado). */
class NetplayScreenTest {
    private val off = Status()
    private val connecting = Status(phase = Phase.CONNECTING)
    private val playing = Status(phase = Phase.RUNNING, player = 1, players = 2)
    private val lost = Status(phase = Phase.FAILED, error = Error.CONNECTION_LOST)
    private val notFound = Status(phase = Phase.FAILED, error = Error.NOT_FOUND)
    private val hosting = Status(phase = Phase.WAITING, host = true, players = 1)

    private fun next(
        screen: NetplayScreen,
        previous: Status,
        current: Status,
        exiting: Boolean = false,
        joinedBefore: Boolean = false,
    ) = NetplayScreen.next(screen, previous, current, exiting, joinedBefore)

    @Test
    fun enteringShowsConnectingUntilTheFriendsGameArrives() {
        assertEquals(CONNECTING, next(NONE, off, connecting))
        assertEquals(CONNECTING, next(CONNECTING, connecting, connecting))
        assertEquals(NONE, next(CONNECTING, connecting, playing))
    }

    @Test
    fun entryThatFailsOrIsCancelledGoesBackToTheGame() {
        assertEquals(NONE, next(CONNECTING, connecting, notFound))
        assertEquals(NONE, next(CONNECTING, connecting, off))
    }

    @Test
    fun connectionLostWhilePlaying() {
        assertEquals(LOST, next(NONE, playing, lost))
        assertEquals(LOST, next(LOST, lost, lost))
    }

    @Test
    fun guestThatLeavesSeesDisconnected() {
        assertEquals(LEFT, next(NONE, playing, off))
        assertEquals(LEFT, next(LEFT, off, off))
    }

    @Test
    fun closingTheGameShowsNothing() {
        assertEquals(NONE, next(NONE, playing, off, exiting = true))
        assertEquals(NONE, next(LOST, lost, lost, exiting = true))
    }

    @Test
    fun reconnectingFromLostOrLeftShowsConnecting() {
        assertEquals(CONNECTING, next(LOST, lost, connecting))
        assertEquals(CONNECTING, next(LEFT, off, connecting))
    }

    @Test
    fun reconnectThatFailsGoesBackToLost() {
        // Já jogou o jogo do amigo: sem a partida, não volta a jogar sem salvar.
        assertEquals(LOST, next(CONNECTING, connecting, notFound, joinedBefore = true))
        assertEquals(LEFT, next(CONNECTING, connecting, off, joinedBefore = true))
    }

    @Test
    fun hostNeverSeesTheseScreens() {
        assertEquals(NONE, next(NONE, off, hosting))
        assertEquals(NONE, next(NONE, hosting, off))
        assertEquals(NONE, next(NONE, hosting, Status(phase = Phase.FAILED, host = true, error = Error.PORT_BUSY)))
    }
}
