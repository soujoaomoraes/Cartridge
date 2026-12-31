package com.swordfish.lemuroid.lib.savesync

import android.app.Activity
import android.content.Context
import com.swordfish.lemuroid.lib.library.CoreID
import com.swordfish.lemuroid.lib.library.GameSystem
import kotlinx.coroutines.flow.Flow

abstract class SaveSyncManager {
    abstract fun getProvider(): String

    abstract fun getSettingsActivity(): Class<out Activity>?

    abstract fun isSupported(): Boolean

    abstract fun isConfigured(): Boolean

    abstract fun getLastSyncInfo(): String

    abstract fun getConfigInfo(): String

    abstract fun sync(cores: Set<CoreID>): Flow<Int>

    abstract fun computeSavesSpace(): String

    abstract fun computeStatesSpace(core: CoreID): String

    // Cartridge (spec 0015): só os arquivos de um jogo, antes de abri-lo. Devolve quantos foram trocados.
    open suspend fun syncGame(
        fileStem: String,
        core: CoreID,
        includeStates: Boolean,
    ): Int = 0

    fun getDisplayNameForCore(
        context: Context,
        coreID: CoreID,
    ): String {
        val systems = GameSystem.findSystemForCore(coreID)
        val systemHasMultipleCores = systems.any { it.systemCoreConfigs.size > 1 }

        val chunks =
            mutableListOf<String>().apply {
                // Cartridge (spec 0016): o núcleo do cabo link do GBA não é de nenhum console; mostra o nome dele.
                if (systems.isNotEmpty()) add(systems.joinToString(", ") { context.getString(it.shortTitleResId) })

                if (systemHasMultipleCores || systems.isEmpty()) {
                    add(coreID.coreDisplayName)
                }

                add(computeStatesSpace(coreID))
            }

        return chunks.joinToString(" - ")
    }
}
