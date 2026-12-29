package com.swordfish.lemuroid.app.mobile.feature.java

/**
 * Cartridge (spec 0014): o ☰ do controle de toque dos Jogos Java abre o menu só depois de segurado,
 * como nos outros consoles (GameViewModelTouchControls), para não abrir sem querer no meio do jogo.
 */
class JavaMenuHold(
    private val post: (Runnable) -> Unit,
    private val remove: (Runnable) -> Unit,
    private val open: () -> Unit,
) {
    private val openTask = Runnable { open() }

    fun pressed(pressed: Boolean) {
        remove(openTask)
        if (pressed) post(openTask)
    }
}
