// Cartridge (spec 0013): controle do Dreamcast. GPLv3, como o resto do fork.
package com.swordfish.lemuroid.lib.library

import com.swordfish.lemuroid.lib.R
import com.swordfish.lemuroid.lib.controller.ControllerConfig
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_DISABLED
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_L2_R2
import com.swordfish.touchinput.radial.sensors.TILT_CONFIGURATION_ANALOG_LEFT
import com.swordfish.touchinput.radial.settings.TouchControllerID

object DreamcastControllerConfigs {
    /** RETRO_DEVICE_JOYPAD: o Flycast liga o "Sega Controller" na porta. */
    private const val RETRO_DEVICE_JOYPAD = 1

    val PAD =
        ControllerConfig(
            "default",
            R.string.controller_default,
            TouchControllerID.DREAMCAST,
            libretroId = RETRO_DEVICE_JOYPAD,
            tiltConfigurations =
                listOf(TILT_CONFIGURATION_DISABLED, TILT_CONFIGURATION_ANALOG_LEFT, TILT_CONFIGURATION_L2_R2),
        )
}
