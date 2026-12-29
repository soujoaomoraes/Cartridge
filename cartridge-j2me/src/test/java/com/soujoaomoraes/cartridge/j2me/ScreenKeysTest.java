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

import static org.junit.Assert.assertEquals;

import android.view.KeyEvent;

import org.junit.Test;

public class ScreenKeysTest {
	private static final int DOWN = KeyEvent.ACTION_DOWN;
	private static final int UP = KeyEvent.ACTION_UP;

	@Test
	public void soltarMandaOMesmoQueApertarMesmoComTroca() {
		ScreenKeys.DpadDigits keys = new ScreenKeys.DpadDigits();
		// Apertou com o modo desligado e soltou com ele ligado: solta a seta, não o 6.
		assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, keys.map(KeyEvent.KEYCODE_DPAD_RIGHT, DOWN, 0, false));
		assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, keys.map(KeyEvent.KEYCODE_DPAD_RIGHT, DOWN, 3, true));
		assertEquals(KeyEvent.KEYCODE_DPAD_RIGHT, keys.map(KeyEvent.KEYCODE_DPAD_RIGHT, UP, 0, true));
		// E o contrário: apertou ligado, soltou desligado: solta o 6.
		assertEquals(KeyEvent.KEYCODE_6, keys.map(KeyEvent.KEYCODE_DPAD_RIGHT, DOWN, 0, true));
		assertEquals(KeyEvent.KEYCODE_6, keys.map(KeyEvent.KEYCODE_DPAD_RIGHT, UP, 0, false));
		// Sem aperto guardado, vale o modo atual.
		assertEquals(KeyEvent.KEYCODE_8, keys.map(KeyEvent.KEYCODE_DPAD_DOWN, UP, 0, true));
	}

	@Test
	public void outrasTeclasPassamIguais() {
		ScreenKeys.DpadDigits keys = new ScreenKeys.DpadDigits();
		assertEquals(KeyEvent.KEYCODE_5, keys.map(KeyEvent.KEYCODE_5, DOWN, 0, true));
		assertEquals(KeyEvent.KEYCODE_5, keys.map(KeyEvent.KEYCODE_5, UP, 0, true));
	}

	@Test
	public void direcionalVira2468() {
		assertEquals(KeyEvent.KEYCODE_2, ScreenKeys.digitFor(KeyEvent.KEYCODE_DPAD_UP));
		assertEquals(KeyEvent.KEYCODE_4, ScreenKeys.digitFor(KeyEvent.KEYCODE_DPAD_LEFT));
		assertEquals(KeyEvent.KEYCODE_6, ScreenKeys.digitFor(KeyEvent.KEYCODE_DPAD_RIGHT));
		assertEquals(KeyEvent.KEYCODE_8, ScreenKeys.digitFor(KeyEvent.KEYCODE_DPAD_DOWN));
		assertEquals(-1, ScreenKeys.digitFor(KeyEvent.KEYCODE_5));
		assertEquals(-1, ScreenKeys.digitFor(KeyEvent.KEYCODE_DPAD_CENTER));
	}

	@Test
	public void cincoEABotaoAConfirmam() {
		assertEquals(ScreenKeys.CONFIRM, ScreenKeys.action(KeyEvent.KEYCODE_5, false));
		assertEquals(ScreenKeys.CONFIRM, ScreenKeys.action(KeyEvent.KEYCODE_NUMPAD_5, false));
		assertEquals(ScreenKeys.CONFIRM, ScreenKeys.action(KeyEvent.KEYCODE_BUTTON_A, false));
	}

	@Test
	public void cincoEscreveNoCampoDeTexto() {
		assertEquals(ScreenKeys.PASS, ScreenKeys.action(KeyEvent.KEYCODE_5, true));
		assertEquals(ScreenKeys.PASS, ScreenKeys.action(KeyEvent.KEYCODE_NUMPAD_5, true));
		assertEquals(ScreenKeys.CONFIRM, ScreenKeys.action(KeyEvent.KEYCODE_BUTTON_A, true));
	}

	@Test
	public void softKeysDoToqueEDoControle() {
		assertEquals(ScreenKeys.SOFT_LEFT, ScreenKeys.action(KeyEvent.KEYCODE_SOFT_LEFT, false));
		assertEquals(ScreenKeys.SOFT_LEFT, ScreenKeys.action(KeyEvent.KEYCODE_BUTTON_X, false));
		assertEquals(ScreenKeys.SOFT_RIGHT, ScreenKeys.action(KeyEvent.KEYCODE_SOFT_RIGHT, false));
		assertEquals(ScreenKeys.SOFT_RIGHT, ScreenKeys.action(KeyEvent.KEYCODE_BUTTON_Y, false));
		assertEquals(ScreenKeys.SOFT_RIGHT, ScreenKeys.action(KeyEvent.KEYCODE_BUTTON_START, false));
		assertEquals(ScreenKeys.SOFT_RIGHT, ScreenKeys.action(KeyEvent.KEYCODE_BUTTON_Y, true));
	}

	@Test
	public void setasMovemOFoco() {
		for (int key : new int[] {KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN,
				KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_CENTER}) {
			assertEquals(ScreenKeys.MOVE, ScreenKeys.action(key, false));
		}
	}

	@Test
	public void setasAndamNoMenuEParamNasPontas() {
		assertEquals(1, ScreenKeys.menuStep(0, KeyEvent.KEYCODE_DPAD_DOWN, 4));
		assertEquals(3, ScreenKeys.menuStep(3, KeyEvent.KEYCODE_DPAD_DOWN, 4));
		assertEquals(1, ScreenKeys.menuStep(2, KeyEvent.KEYCODE_DPAD_UP, 4));
		assertEquals(0, ScreenKeys.menuStep(0, KeyEvent.KEYCODE_DPAD_UP, 4));
		assertEquals(2, ScreenKeys.menuStep(2, KeyEvent.KEYCODE_DPAD_LEFT, 4));
		assertEquals(0, ScreenKeys.menuStep(5, KeyEvent.KEYCODE_DPAD_RIGHT, 1));
	}

	@Test
	public void soEngoleOSoltarDaTeclaQueOMenuUsou() {
		ScreenKeys.Pairs pairs = new ScreenKeys.Pairs();
		pairs.downUsed(KeyEvent.KEYCODE_SOFT_LEFT);
		// A seta foi apertada antes de o menu abrir: o soltar vai para o jogo.
		assertEquals(false, pairs.upUsed(KeyEvent.KEYCODE_DPAD_RIGHT));
		assertEquals(true, pairs.upUsed(KeyEvent.KEYCODE_SOFT_LEFT));
		// Cada apertar vale um soltar só.
		assertEquals(false, pairs.upUsed(KeyEvent.KEYCODE_SOFT_LEFT));
	}

	@Test
	public void outrasTeclasSeguemComoAntes() {
		for (int key : new int[] {KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_DEL,
				KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BUTTON_SELECT,
				KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_STAR}) {
			assertEquals(ScreenKeys.PASS, ScreenKeys.action(key, false));
		}
	}
}
