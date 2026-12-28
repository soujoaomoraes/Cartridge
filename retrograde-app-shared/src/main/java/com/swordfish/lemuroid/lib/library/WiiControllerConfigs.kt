// Cartridge (spec 0012): controles do Nintendo Wii no Dolphin. GPLv3, como o resto do fork.
package com.swordfish.lemuroid.lib.library

import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_ANALOG_LEFT
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_CROSS
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_DISABLED
import com.swordfish.touchinput.radial.settings.TouchControllerID

/**
 * Tipos de controle do Dolphin libretro (`Input.cpp`): `(n << 8) | RETRO_DEVICE_JOYPAD`.
 * O app informa o tipo à porta pelo [ControllerConfig.libretroId].
 */
object WiiControllerConfigs {
    private const val RETRO_DEVICE_JOYPAD = 1

    private fun device(n: Int) = (n shl 8) or RETRO_DEVICE_JOYPAD

    val NUNCHUK =
        ControllerConfig(
            "wii_nunchuk",
            R.string.controller_wii_nunchuk,
            TouchControllerID.WII_NUNCHUK,
            allowTouchRotation = true,
            libretroId = device(3),
            tiltConfigurations = listOf(TILT_CONFIGURATION_DISABLED, TILT_CONFIGURATION_ANALOG_LEFT),
        )

    val SIDEWAYS =
        ControllerConfig(
            "wii_sideways",
            R.string.controller_wii_sideways,
            TouchControllerID.WII_SIDEWAYS,
            libretroId = device(2),
            // Sem Nunchuk, a inclinação do Wiimote vem do analógico esquerdo (ex.: corrida com o Wiimote deitado).
            tiltConfigurations = listOf(TILT_CONFIGURATION_DISABLED, TILT_CONFIGURATION_ANALOG_LEFT, TILT_CONFIGURATION_CROSS),
        )

    val CLASSIC =
        ControllerConfig(
            "wii_classic",
            R.string.controller_wii_classic,
            TouchControllerID.WII_CLASSIC,
            allowTouchRotation = true,
            // CC_PRO: tudo digital (ZL/ZR = L2/R2, L/R = L1/R1). No CC (4) os gatilhos L/R são eixos
            // analógicos que o LibretroDroid não manda, então L e R não funcionariam.
            libretroId = device(5),
            tiltConfigurations = listOf(TILT_CONFIGURATION_DISABLED, TILT_CONFIGURATION_CROSS, TILT_CONFIGURATION_ANALOG_LEFT),
        )

    /** O primeiro é o padrão. */
    val ALL = arrayListOf(NUNCHUK, SIDEWAYS, CLASSIC)
}
