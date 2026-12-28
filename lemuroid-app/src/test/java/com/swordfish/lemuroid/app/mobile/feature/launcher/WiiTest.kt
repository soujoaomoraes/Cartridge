package com.swordfish.lemuroid.app.mobile.feature.launcher

import android.view.KeyEvent
import com.swordfish.lemuroid.lib.library.ControllerConfigs
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.CoverArtPolicy
import com.swordfish.lemuroid.lib.library.GameSystem
import com.swordfish.lemuroid.lib.library.MetaSystemID
import com.swordfish.lemuroid.lib.library.SystemID
import com.swordfish.lemuroid.lib.library.db.entity.Game
import com.swordfish.lemuroid.lib.storage.scanner.SerialScanner
import com.swordfish.touchinput.radial.layouts.GameCubeKeys
import com.swordfish.touchinput.radial.layouts.WiiKeys
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_ANALOG_LEFT
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_L1_R1
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_L2_R2
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_Z
import com.swordfish.touchinput.radial.sensors.TiltConfiguration
import com.swordfish.touchinput.radial.settings.TouchControllerID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Wii e GameCube (spec 0012): o mesmo núcleo Dolphin; mapas tirados do Input.cpp do Dolphin libretro. */
class WiiTest {
    private val wii get() = GameSystem.findById("wii")
    private val gcn get() = GameSystem.findById("gcn")

    @Test
    fun wbfsIsOnlyFromTheWii() = assertEquals(SystemID.WII, GameSystem.findByUniqueFileExtension("wbfs")?.id)

    @Test
    fun sharedFormatsNeedTheWiiFolder() {
        // rvz/iso/gcz... também são do GameCube: só contam numa pasta "wii" (ou pelo cabeçalho do disco).
        assertEquals(listOf("wbfs"), wii.uniqueExtensions)
        assertEquals(listOf("wbfs", "rvz", "iso", "gcz", "ciso", "wia", "dol", "elf", "m3u"), wii.supportedExtensions)
        assertTrue(wii.scanOptions.scanByUniqueExtension)
        assertTrue(wii.scanOptions.scanByPathAndSupportedExtensions)
        assertNull(GameSystem.findByUniqueFileExtension("dol"))
        assertNull(GameSystem.findByUniqueFileExtension("rvz"))
    }

    @Test
    fun gameCubeAlsoOpensHomebrew() {
        assertEquals(listOf("gcm"), gcn.uniqueExtensions)
        assertEquals(listOf("gcm", "iso", "gcz", "rvz", "m3u", "dol", "elf"), gcn.supportedExtensions)
    }

    @Test
    fun homebrewFormatsBelongOnlyToTheDolphinConsoles() {
        val owners = GameSystem.all().filter { "dol" in it.supportedExtensions || "elf" in it.supportedExtensions }
        assertEquals(setOf(SystemID.GCN, SystemID.WII), owners.map { it.id }.toSet())
    }

    private fun disc(
        offset: Int,
        magic: Int,
    ): ByteArray {
        val bytes = ByteArray(0x10000)
        for (i in 0 until 4) bytes[offset + i] = (magic ushr (24 - 8 * i)).toByte()
        "RABC01".toByteArray().copyInto(bytes)
        return bytes
    }

    @Test
    fun wiiDiscIsRecognizedByItsHeader() {
        val info = SerialScanner.extractInfo("jogo.iso", disc(0x18, 0x5D1C9EA3).inputStream())
        assertEquals(SystemID.WII, info.systemID)
    }

    @Test
    fun gameCubeDiscStillGoesToTheGameCube() {
        val info = SerialScanner.extractInfo("jogo.iso", disc(0x1C, 0xC2339F3D.toInt()).inputStream())
        assertEquals(SystemID.GCN, info.systemID)
    }

    @Test
    fun usesTheSameDolphinCoreAsTheGameCube() {
        val core = wii.systemCoreConfigs.single()
        assertEquals(CoreID.DOLPHIN, core.coreID)
        assertEquals(setOf("arm64-v8a"), core.supportedOnlyArchitectures)
        assertTrue(core.supportsLibretroVFS)
    }

    @Test
    fun pointerStaysWhereTheRightStickLeftIt() {
        // Modo "relativo": no toque o analógico volta ao centro; no absoluto o ponteiro voltaria junto.
        val settings = wii.systemCoreConfigs.single().defaultSettings.associate { it.key to it.value }
        assertEquals("0", settings["dolphin_ir_mode"])
    }

    @Test
    fun threeControllersWithNunchukFirst() {
        // Tipos de controle do Dolphin: (n << 8) | RETRO_DEVICE_JOYPAD.
        val pads = wii.systemCoreConfigs.single().controllerConfigs.getValue(0)
        // Classic = CC_PRO (5): no CC (4) os gatilhos L/R são só eixos analógicos, que o LibretroDroid não manda.
        assertEquals(listOf(769, 513, 1281), pads.map { it.libretroId })
        assertEquals(
            listOf(TouchControllerID.WII_NUNCHUK, TouchControllerID.WII_SIDEWAYS, TouchControllerID.WII_CLASSIC),
            pads.map { it.touchControllerID },
        )
        assertEquals(3, pads.map { it.name }.toSet().size)
    }

    @Test
    fun nunchukButtonsFollowDolphin() {
        val expected =
            mapOf(
                "A" to KeyEvent.KEYCODE_BUTTON_A,
                "B" to KeyEvent.KEYCODE_BUTTON_B,
                "C" to KeyEvent.KEYCODE_BUTTON_X,
                "Z" to KeyEvent.KEYCODE_BUTTON_Y,
                "1" to KeyEvent.KEYCODE_BUTTON_START,
                "2" to KeyEvent.KEYCODE_BUTTON_SELECT,
                "−" to KeyEvent.KEYCODE_BUTTON_L1,
                "+" to KeyEvent.KEYCODE_BUTTON_R1,
                "Home" to KeyEvent.KEYCODE_BUTTON_THUMBR,
                "Shake" to KeyEvent.KEYCODE_BUTTON_R2,
                "ShakeN" to KeyEvent.KEYCODE_BUTTON_L2,
            )
        assertEquals(expected, WiiKeys.NUNCHUK)
    }

    @Test
    fun sidewaysButtonsFollowDolphin() {
        val expected =
            mapOf(
                "1" to KeyEvent.KEYCODE_BUTTON_B,
                "2" to KeyEvent.KEYCODE_BUTTON_A,
                "A" to KeyEvent.KEYCODE_BUTTON_X,
                "B" to KeyEvent.KEYCODE_BUTTON_Y,
                "−" to KeyEvent.KEYCODE_BUTTON_SELECT,
                "+" to KeyEvent.KEYCODE_BUTTON_START,
                "Home" to KeyEvent.KEYCODE_BUTTON_THUMBR,
                "Shake" to KeyEvent.KEYCODE_BUTTON_R2,
            )
        assertEquals(expected, WiiKeys.SIDEWAYS)
    }

    @Test
    fun classicButtonsFollowDolphin() {
        val expected =
            mapOf(
                "a" to KeyEvent.KEYCODE_BUTTON_A,
                "b" to KeyEvent.KEYCODE_BUTTON_B,
                "x" to KeyEvent.KEYCODE_BUTTON_X,
                "y" to KeyEvent.KEYCODE_BUTTON_Y,
                "L" to KeyEvent.KEYCODE_BUTTON_L1,
                "R" to KeyEvent.KEYCODE_BUTTON_R1,
                "ZL" to KeyEvent.KEYCODE_BUTTON_L2,
                "ZR" to KeyEvent.KEYCODE_BUTTON_R2,
                "−" to KeyEvent.KEYCODE_BUTTON_SELECT,
                "+" to KeyEvent.KEYCODE_BUTTON_START,
                "Home" to KeyEvent.KEYCODE_BUTTON_THUMBR,
            )
        assertEquals(expected, WiiKeys.CLASSIC)
    }

    @Test
    fun gameCubeTriggersFollowDolphin() {
        // Dolphin libretro (desde 2022): L = L2, R = R2, Z = R (R1). O layout herdado mandava L1, R1 e R2.
        assertEquals(KeyEvent.KEYCODE_BUTTON_L2, GameCubeKeys.L)
        assertEquals(KeyEvent.KEYCODE_BUTTON_R2, GameCubeKeys.R)
        assertEquals(KeyEvent.KEYCODE_BUTTON_R1, GameCubeKeys.Z)
    }

    @Test
    fun sidewaysWiimoteTiltsWithTheLeftStick() {
        // Sem Nunchuk, o Dolphin liga a inclinação do Wiimote ao analógico esquerdo (X0/Y0).
        val sideways = wii.systemCoreConfigs.single().controllerConfigs.getValue(0)[1]
        assertTrue(TILT_CONFIGURATION_ANALOG_LEFT in sideways.tiltConfigurations)
    }

    @Test
    fun gameCubeTiltUsesTheRealTriggers() {
        val tilts = ControllerConfigs.GCN.tiltConfigurations
        assertTrue(TILT_CONFIGURATION_L2_R2 in tilts)
        assertTrue(TILT_CONFIGURATION_L1_R1 !in tilts)
        assertEquals(TiltConfiguration.RightButton(GameCubeKeys.Z), TILT_CONFIGURATION_Z)
    }

    @Test
    fun wiiCoversUseTheDvdCase() {
        val game =
            Game(fileName = "a.iso", fileUri = "x", title = "A", systemId = "wii", developer = null,
                coverFrontUrl = null, lastIndexedAt = 0)
        assertEquals(0.7052f, CoverArtPolicy.aspectRatio(game), 0.0001f)
    }

    @Test
    fun gameProcessAsksForALargeHeap() {
        // O estado salvo do Wii tem ~109 MB e é criado de uma vez na memória Java: com o limite normal
        // (192 MB no emulador) o app caía ao sair do jogo pelo menu (salvar estado automático).
        val manifest = java.io.File("src/main/AndroidManifest.xml").readText()
        val application = Regex("<application[^>]*>").find(manifest)!!.value
        assertTrue(application.contains("android:largeHeap=\"true\""))
    }

    @Test
    fun appearsAsItsOwnConsole() = assertEquals(MetaSystemID.WII, MetaSystemID.fromSystemID(SystemID.WII))

    @Test
    fun launcherKnowsMakerAndYear() {
        val info = LauncherSystems.info(MetaSystemID.WII)!!
        assertEquals("Nintendo", info.manufacturer)
        assertEquals(2006, info.year)
    }

    @Test
    fun usesArtBookNextAndEpicNoirName() {
        assertEquals("wii", ArtPack.name(LauncherBlock.System(MetaSystemID.WII, "x", emptyList())))
        assertTrue(Wallpapers.downloads().any { it.first == "wii" })
    }
}
