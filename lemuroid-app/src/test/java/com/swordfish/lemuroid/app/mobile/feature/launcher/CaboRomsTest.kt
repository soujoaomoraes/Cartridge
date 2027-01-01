package com.swordfish.lemuroid.app.mobile.feature.launcher

import com.swordfish.lemuroid.app.shared.game.netplay.CaboMatchInfo
import com.swordfish.lemuroid.app.shared.game.netplay.RomFingerprint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.zip.CRC32

/** Cabo com jogos diferentes (spec 0017, passo 4): a identidade da ROM e o texto da partida. */
class CaboRomsTest {
    private fun rom(
        title: String,
        code: String,
        filler: Byte = 7,
    ): ByteArray {
        val data = ByteArray(0x200) { filler }
        title.toByteArray().copyInto(data, 0xA0)
        for (i in title.length until 12) data[0xA0 + i] = 0
        code.toByteArray().copyInto(data, 0xAC)
        return data
    }

    @Test
    fun fingerprintHasCrcCodeAndTitle() {
        val data = rom("POKEMON FIRE", "BPRE")
        val crc = CRC32().apply { update(data) }.value
        val id = RomFingerprint.of(data)!!
        assertEquals("%08x:BPRE:POKEMON FIRE".format(crc), id.text)
        assertEquals("BPRE", id.code)
        assertEquals("POKEMON FIRE", id.title)
    }

    @Test
    fun translationsOfTheSameGameAreDifferentRoms() {
        val original = RomFingerprint.of(rom("POKEMON FIRE", "BPRE", filler = 1))!!
        val translated = RomFingerprint.of(rom("POKEMON FIRE", "BPRE", filler = 2))!!
        assertFalse(original == translated)
        assertTrue(RomFingerprint.sameHeader(original, translated))
    }

    @Test
    fun shortTitleAndStrangeCharactersAreCleaned() {
        val data = rom("MARIO|KART", "AMKE")
        data[0xA5] = 0x01
        val id = RomFingerprint.of(data)!!
        assertEquals("MARIO KART", id.title.replace("  ", " "))
        assertFalse(id.text.contains('|'))
        assertEquals(id, RomFingerprint.parse(id.text))
    }

    @Test
    fun tooSmallFileIsNotAGbaRom() {
        assertNull(RomFingerprint.of(ByteArray(0x20)))
        assertNull(RomFingerprint.parse("qualquer coisa"))
    }

    @Test
    fun headerIsReadFromTheBeginningAlone() {
        val data = rom("POKEMON LEAF", "BPGE")
        val header = RomFingerprint.header(data.copyOf(RomFingerprint.HEADER_SIZE))!!
        assertEquals("BPGE" to "POKEMON LEAF", header)
    }

    @Test
    fun matchInfoRoundTrip() {
        val info = CaboMatchInfo(base = "a:BPRE:POKEMON FIRE", ready = setOf("a:BPRE:POKEMON FIRE", "b:BPGE:POKEMON LEAF"), missing = setOf("c:AXVE:POKEMON RUBY"))
        assertEquals(info, CaboMatchInfo.parse(info.text()))
        assertNull(CaboMatchInfo.parse(""))
    }

    @Test
    fun askerLearnsIfTheHostHasItsGame() {
        val info = CaboMatchInfo(base = "a:X:Y", ready = setOf("a:X:Y", "b:X:Z"), missing = setOf("c:X:W"))
        assertEquals(CaboMatchInfo.Answer.READY, info.answerFor("b:X:Z"))
        assertEquals(CaboMatchInfo.Answer.READY, info.answerFor("a:X:Y"))
        assertEquals(CaboMatchInfo.Answer.MISSING, info.answerFor("c:X:W"))
        assertEquals(CaboMatchInfo.Answer.PENDING, info.answerFor("d:X:V"))
    }

    @Test
    fun hostRegistersEachRomOnce() {
        val info = CaboMatchInfo(base = "a:X:Y", ready = setOf("a:X:Y"))
        val withReady = info.withAnswer("b:X:Z", found = true)
        val withMissing = withReady.withAnswer("c:X:W", found = false)
        assertEquals(setOf("a:X:Y", "b:X:Z"), withMissing.ready)
        assertEquals(setOf("c:X:W"), withMissing.missing)
        assertEquals(withMissing, withMissing.withAnswer("b:X:Z", found = false))
    }
}
