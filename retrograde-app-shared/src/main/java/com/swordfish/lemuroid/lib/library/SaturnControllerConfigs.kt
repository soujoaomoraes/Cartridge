// Cartridge (spec 0010): controle do Sega Saturn. GPLv3, como o resto do fork.
package com.swordfish.lemuroid.lib.library

import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_CROSS
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_DISABLED
import com.swordfish.touchinput.radial.settings.TouchControllerID

object SaturnControllerConfigs {
    /** RETRO_DEVICE_JOYPAD: sem ele o Yabause deixa a porta sem controle. */
    private const val RETRO_DEVICE_JOYPAD = 1

    private fun pad(touch: TouchControllerID) =
        ControllerConfig(
            "default",
            R.string.controller_default,
            touch,
            mergeDPADAndLeftStickEvents = true,
            libretroId = RETRO_DEVICE_JOYPAD,
            tiltConfigurations = listOf(TILT_CONFIGURATION_DISABLED, TILT_CONFIGURATION_CROSS),
        )

    /** Yabause (e Beetle Saturn): R1 = C, L1 = Z. */
    val STANDARD = pad(TouchControllerID.SATURN)

    /** YabaSanshiro: C e Z trocados. */
    val YABASANSHIRO = pad(TouchControllerID.SATURN_YABASANSHIRO)
}
