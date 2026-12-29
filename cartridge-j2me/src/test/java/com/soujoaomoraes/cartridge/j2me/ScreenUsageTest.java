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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScreenUsageTest {
	private static final int W = 240;
	private static final int H = 320;

	/** Uma tela 240x320 com a sobra parada da abertura e um retângulo do jogo que muda a cada quadro. */
	private static int[] frame(int frame, int gameW, int gameH) {
		int[] pixels = new int[W * H];
		for (int y = 0; y < H; y++) {
			for (int x = 0; x < W; x++) {
				// Sobra da abertura: desenho parado em toda a tela.
				pixels[y * W + x] = (x * 7 + y * 13) | 0xFF000000;
			}
		}
		for (int y = 0; y < gameH; y++) {
			for (int x = 0; x < gameW; x++) {
				pixels[y * W + x] = ((x + y + frame * 31) * 0x010101) | 0xFF000000;
			}
		}
		return pixels;
	}

	private static ScreenUsage play(int gameW, int gameH, int frames) {
		ScreenUsage usage = new ScreenUsage(W, H);
		for (int i = 0; i <= frames; i++) {
			usage.addSample(frame(i, gameW, gameH));
		}
		return usage;
	}

	@Test
	public void jogoDe176x208NumaTelaDe240x320() {
		ScreenUsage usage = play(176, 208, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertTrue(usage.isDecided());
		assertArrayEquals(new int[]{176, 208}, usage.suggestion());
	}

	@Test
	public void jogoDoK750iCabeEm176x220() {
		assertArrayEquals(new int[]{176, 220}, play(176, 215, ScreenUsage.MIN_CHANGED_SAMPLES).suggestion());
	}

	@Test
	public void jogoDe128x128() {
		assertArrayEquals(new int[]{128, 128}, play(128, 128, ScreenUsage.MIN_CHANGED_SAMPLES).suggestion());
	}

	@Test
	public void jogoQueUsaATelaTodaFicaComoEsta() {
		ScreenUsage usage = play(240, 320, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertTrue("já dá para decidir: fica como está", usage.isDecided());
		assertNull(usage.suggestion());
	}

	@Test
	public void animacaoPequenaNaoDecideOTamanho() {
		// Só um enfeite de 40x40 mexendo (uma tela de carregamento, por exemplo).
		ScreenUsage usage = play(40, 40, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertNull(usage.suggestion());
		assertFalse("continua olhando até o jogo de verdade aparecer", usage.isDecided());
	}

	@Test
	public void precisaDeQuadrosQueMudam() {
		ScreenUsage usage = play(176, 208, ScreenUsage.MIN_CHANGED_SAMPLES - 1);
		assertFalse(usage.isDecided());
		// Quadros iguais não contam.
		int[] same = frame(ScreenUsage.MIN_CHANGED_SAMPLES - 1, 176, 208);
		for (int i = 0; i < 20; i++) {
			usage.addSample(same);
		}
		assertFalse(usage.isDecided());
	}

	@Test
	public void conteudoCentralizadoNaoEncolhe() {
		// Jogo que se adapta ao tamanho e desenha no meio da tela: a área usada vai até a borda.
		ScreenUsage usage = new ScreenUsage(W, H);
		for (int i = 0; i <= ScreenUsage.MIN_CHANGED_SAMPLES; i++) {
			int[] pixels = new int[W * H];
			for (int y = 40; y < 280; y++) {
				for (int x = 20; x < 220; x++) {
					pixels[y * W + x] = (x + y + i * 31) | 0xFF000000;
				}
			}
			usage.addSample(pixels);
		}
		assertTrue(usage.isDecided());
		assertNull(usage.suggestion());
	}
}
