/*
 * Copyright 2026 Cartridge contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.soujoaomoraes.cartridge.j2me;

import android.graphics.Rect;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;

/**
 * Cartridge: teclas nas telas nativas do jogo (listas, formulários, alertas).
 * O 5 e o A confirmam, as soft keys clicam os botões da barra de comandos e as setas
 * movem o foco. Na tela de desenho (Canvas) nada muda: o jogo recebe as teclas como antes.
 */
public final class ScreenKeys {
	public static final int PASS = 0;
	public static final int CONFIRM = 1;
	public static final int SOFT_LEFT = 2;
	public static final int SOFT_RIGHT = 3;
	public static final int MOVE = 4;

	/** Marca (tag) das camadas do controle de toque que o app põe por cima do jogo. */
	public static final String TOUCH_CONTROLS_TAG = "cartridge.touch-controls";

	private ScreenKeys() {
	}

	/**
	 * Teclas cujo apertar o menu de comandos usou: só o soltar delas fica com o menu. As outras
	 * (apertadas antes de o menu abrir) soltam no jogo, senão ficariam presas.
	 */
	public static final class Pairs {
		private final java.util.Set<Integer> used = new java.util.HashSet<>();

		public void downUsed(int keyCode) {
			used.add(keyCode);
		}

		public boolean upUsed(int keyCode) {
			return used.remove(keyCode);
		}
	}

	/**
	 * Botão "2468": muitos jogos de Nokia andam com 2, 4, 6 e 8 em vez das setas. Devolve o número
	 * que substitui a seta, ou -1 para as outras teclas.
	 */
	public static int digitFor(int keyCode) {
		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_UP:
				return KeyEvent.KEYCODE_2;
			case KeyEvent.KEYCODE_DPAD_LEFT:
				return KeyEvent.KEYCODE_4;
			case KeyEvent.KEYCODE_DPAD_RIGHT:
				return KeyEvent.KEYCODE_6;
			case KeyEvent.KEYCODE_DPAD_DOWN:
				return KeyEvent.KEYCODE_8;
			default:
				return -1;
		}
	}

	/**
	 * Botão "2468" sem tecla presa: o soltar (e a repetição) de uma seta manda o mesmo código que o
	 * apertar mandou, mesmo que o modo tenha mudado no meio (ex.: seta do controle físico segurada
	 * enquanto a pessoa toca em "2468").
	 */
	public static final class DpadDigits {
		private final java.util.Map<Integer, Integer> held = new java.util.HashMap<>();

		/** Código a mandar para o motor. {@code active}: modo "2468" ligado e um Canvas na tela. */
		public int map(int keyCode, int action, int repeatCount, boolean active) {
			int digit = digitFor(keyCode);
			if (digit < 0) {
				return keyCode;
			}
			int now = active ? digit : keyCode;
			if (action == KeyEvent.ACTION_DOWN) {
				if (repeatCount == 0) {
					held.put(keyCode, now);
					return now;
				}
				Integer first = held.get(keyCode);
				return first != null ? first : now;
			}
			if (action == KeyEvent.ACTION_UP) {
				Integer first = held.remove(keyCode);
				return first != null ? first : now;
			}
			return now;
		}
	}

	/** O que a tecla faz numa tela nativa. Com um campo de texto em foco, o 5 escreve "5". */
	public static int action(int keyCode, boolean textEditor) {
		switch (keyCode) {
			case KeyEvent.KEYCODE_5:
			case KeyEvent.KEYCODE_NUMPAD_5:
				return textEditor ? PASS : CONFIRM;
			case KeyEvent.KEYCODE_BUTTON_A:
				return CONFIRM;
			case KeyEvent.KEYCODE_SOFT_LEFT:
			case KeyEvent.KEYCODE_BUTTON_X:
				return SOFT_LEFT;
			case KeyEvent.KEYCODE_SOFT_RIGHT:
			case KeyEvent.KEYCODE_BUTTON_Y:
			case KeyEvent.KEYCODE_BUTTON_START:
				return SOFT_RIGHT;
			case KeyEvent.KEYCODE_DPAD_UP:
			case KeyEvent.KEYCODE_DPAD_DOWN:
			case KeyEvent.KEYCODE_DPAD_LEFT:
			case KeyEvent.KEYCODE_DPAD_RIGHT:
			case KeyEvent.KEYCODE_DPAD_CENTER:
				return MOVE;
			default:
				return PASS;
		}
	}

	/** Nova posição no menu de comandos: ▲ sobe, ▼ desce, parando no primeiro e no último item. */
	public static int menuStep(int index, int keyCode, int count) {
		if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
			index--;
		} else if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
			index++;
		}
		return Math.max(0, Math.min(index, count - 1));
	}

	/** Se o ponto (coordenadas da janela) cai numa camada do controle de toque. */
	public static boolean isOnTouchControls(View view, float x, float y) {
		if (view == null || view.getVisibility() != View.VISIBLE) {
			return false;
		}
		if (TOUCH_CONTROLS_TAG.equals(view.getTag())) {
			Rect rect = new Rect();
			return view.getGlobalVisibleRect(rect) && rect.contains((int) x, (int) y);
		}
		if (view instanceof ViewGroup) {
			ViewGroup group = (ViewGroup) view;
			for (int i = 0; i < group.getChildCount(); i++) {
				if (isOnTouchControls(group.getChildAt(i), x, y)) {
					return true;
				}
			}
		}
		return false;
	}

	/** A mesma tecla como "confirmar" do Android, para a lista escolher o item em foco. */
	public static KeyEvent asConfirm(KeyEvent event) {
		return new KeyEvent(event.getDownTime(), event.getEventTime(), event.getAction(),
				KeyEvent.KEYCODE_DPAD_CENTER, event.getRepeatCount(), event.getMetaState(),
				event.getDeviceId(), 0, event.getFlags(), event.getSource());
	}
}
