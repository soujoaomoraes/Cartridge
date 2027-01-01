// Cartridge (GPLv3): cabo link com o jogo de cada um (spec 0017, passo 2).
package com.swordfish.lemuroid.app.shared.game.netplay

import java.io.File

/**
 * No cabo link, cada um entra de onde estava e sai com o próprio jogo:
 * - o dono carrega o próprio estado automático do mGBA normal no GBA 1;
 * - o convidado manda o dele ([entry]) no pedido de entrada e o dono o põe no GBA do convidado;
 * - ao sair, cada celular grava só o próprio GBA ([ownGba]) no jogo normal (estado e save).
 * Antes de começar, o jogo normal é copiado para [backup] (sair no meio de uma troca pode estragar
 * o save, como num GBA de verdade).
 */
object CaboSaves {
    /** Os mesmos tipos do núcleo (cartridge_splitscreen_load): estado do mGBA normal ou só o save. */
    const val KIND_STATE = 0
    const val KIND_SAVE = 1

    const val BACKUP_FOLDER = "cabo-antes"

    class Entry(
        val kind: Int,
        val data: ByteArray,
    )

    /**
     * O estado, se houver; sem ele, o save (o GBA recomeça da tela inicial); sem nenhum, um save em
     * branco: o GBA começa do zero, nunca com o jogo de quem usou a vaga antes.
     */
    fun entry(
        state: ByteArray?,
        sram: ByteArray?,
    ): Entry =
        when {
            state != null && state.isNotEmpty() -> Entry(KIND_STATE, state)
            sram != null && sram.isNotEmpty() -> Entry(KIND_SAVE, sram)
            else -> Entry(KIND_SAVE, byteArrayOf(0xFF.toByte()))
        }

    /**
     * O estado automático só vale com as regras do jogo normal (GameLoader): a versão de estados do
     * mGBA e nenhum save mais novo que ele ([newerSave], do SavesCoherencyEngine). Senão, o estado
     * antigo levaria um save velho por cima de um progresso salvo depois.
     */
    fun usableState(
        state: ByteArray?,
        stateVersion: Int,
        expectedVersion: Int,
        newerSave: Boolean,
    ): ByteArray? = state?.takeIf { it.isNotEmpty() && stateVersion == expectedVersion && !newerSave }

    /**
     * O GBA deste celular (contado de 1): o dono é o 1; o convidado, o que o dono deu ao aceitá-lo.
     * Quem nunca entrou numa partida não tem GBA próprio e não grava nada.
     */
    fun ownGba(
        host: Boolean,
        joinedAs: Int?,
    ): Int? = if (host) 1 else joinedAs

    /**
     * Copia o jogo normal como estava antes da partida (`<arquivo do jogo>.state` e `.srm`). A cópia
     * da vez anterior fica como `.anterior`: se uma partida estragar o jogo, abrir o cabo de novo não
     * apaga a última cópia boa.
     */
    fun backup(
        dir: File,
        gameFileName: String,
        state: ByteArray?,
        sram: ByteArray?,
    ) {
        dir.mkdirs()
        for (name in listOf("$gameFileName.state", "$gameFileName.srm")) {
            val current = File(dir, name)
            val previous = File(dir, "$name.anterior")
            if (current.exists()) {
                previous.delete()
                current.renameTo(previous)
            }
        }
        write(File(dir, "$gameFileName.state"), state)
        write(File(dir, "$gameFileName.srm"), sram)
    }

    private fun write(
        file: File,
        data: ByteArray?,
    ) {
        if (data == null || data.isEmpty()) {
            file.delete()
            return
        }
        val temporary = File(file.parentFile, "${file.name}.tmp")
        temporary.writeBytes(data)
        if (!temporary.renameTo(file)) {
            file.delete()
            temporary.renameTo(file)
        }
    }
}
