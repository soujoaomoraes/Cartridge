// Cartridge (spec 0012): gatilhos do GameCube no Dolphin libretro. GPLv3, como o resto do fork.
package com.swordfish.touchinput.radial.layouts

import android.view.KeyEvent

/**
 * No Dolphin libretro (desde 2022, `Input.cpp`), L e R do GameCube são L2 e R2 do RetroPad e o Z é o R.
 * O layout herdado do Lemuroid mandava L1, R1 e R2: o L não fazia nada, o R virava Z e o Z virava R.
 */
object GameCubeKeys {
    const val L = KeyEvent.KEYCODE_BUTTON_L2
    const val R = KeyEvent.KEYCODE_BUTTON_R2
    const val Z = KeyEvent.KEYCODE_BUTTON_R1
}
