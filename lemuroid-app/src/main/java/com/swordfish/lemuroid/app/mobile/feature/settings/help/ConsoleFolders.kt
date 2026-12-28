// Cartridge (spec 0013): lista "Console → pasta" do Guia de uso, gerada dos consoles do app. GPLv3.
package com.swordfish.lemuroid.app.mobile.feature.settings.help

import com.swordfish.lemuroid.lib.library.GameSystem

data class ConsoleFolder(val titleResId: Int, val folder: String)

object ConsoleFolders {
    fun all(): List<ConsoleFolder> = GameSystem.all().map { ConsoleFolder(it.titleResId, it.id.dbname) }
}
