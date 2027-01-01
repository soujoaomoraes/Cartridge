package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Phase
import com.swordfish.lemuroid.app.shared.game.netplay.CartridgeNetplay.Status
import com.swordfish.lemuroid.app.shared.game.netplay.MatchSummary
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** O status da partida no ☰ (spec 0017): conectando, esperando os outros ou conectado. */
class MatchSummaryTest {
    @Test
    fun noMatchShowsNothing() {
        assertNull(MatchSummary.of(Status(), total = 2))
        assertNull(MatchSummary.of(Status(phase = Phase.FAILED), total = 2))
    }

    @Test
    fun joiningShowsConnecting() {
        assertEquals(MatchSummary.Line.Connecting, MatchSummary.of(Status(phase = Phase.CONNECTING), total = 2))
    }

    @Test
    fun hostAloneWaitsForTheOthers() {
        val status = Status(phase = Phase.WAITING, host = true, player = 0, players = 1)
        assertEquals(MatchSummary.Line.Waiting(joined = 1, total = 2), MatchSummary.of(status, total = 2))
    }

    @Test
    fun guestPlayingSeesItsOwnNumberCountingFromOne() {
        val status = Status(phase = Phase.RUNNING, host = false, player = 1, players = 2)
        assertEquals(MatchSummary.Line.Playing(me = 2, joined = 2, total = 2), MatchSummary.of(status, total = 2))
    }

    @Test
    fun hostPlayingWithRoomLeftStillSaysConnected() {
        val status = Status(phase = Phase.RUNNING, host = true, player = 0, players = 2)
        assertEquals(MatchSummary.Line.Playing(me = 1, joined = 2, total = 4), MatchSummary.of(status, total = 4))
    }
}
