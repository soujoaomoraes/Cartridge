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
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ScreenUsageTest {
	private static final int W = 240;
	private static final int H = 320;

	/**
	 * Uma tela screenW x screenH com a sobra parada da abertura e um retângulo do jogo, de (left, top)
	 * até (right, bottom) exclusivos, que muda a cada quadro.
	 */
	private static int[] frame(int frame, int screenW, int screenH, int left, int top, int right, int bottom) {
		int[] pixels = new int[screenW * screenH];
		for (int y = 0; y < screenH; y++) {
			for (int x = 0; x < screenW; x++) {
				// Sobra da abertura: desenho parado em toda a tela.
				pixels[y * screenW + x] = (x * 7 + y * 13) | 0xFF000000;
			}
		}
		for (int y = top; y < bottom; y++) {
			for (int x = left; x < right; x++) {
				pixels[y * screenW + x] = ((x + y + frame * 31) * 0x010101) | 0xFF000000;
			}
		}
		return pixels;
	}

	private static int[] frame(int frame, int gameW, int gameH) {
		return frame(frame, W, H, 0, 0, gameW, gameH);
	}

	private static ScreenUsage play(int screenW, int screenH, int left, int top, int right, int bottom, int frames) {
		ScreenUsage usage = new ScreenUsage(screenW, screenH);
		for (int i = 0; i <= frames; i++) {
			usage.addSample(frame(i, screenW, screenH, left, top, right, bottom));
		}
		return usage;
	}

	/** Só a amostra que muda a tela conta: o motor usa isso para não gastar o limite em telas paradas. */
	@Test
	public void addSampleDizSeATelaMudou() {
		ScreenUsage usage = new ScreenUsage(W, H);
		assertFalse(usage.addSample(frame(0, 176, 208)));
		assertFalse(usage.addSample(frame(0, 176, 208)));
		assertTrue(usage.addSample(frame(1, 176, 208)));
	}

	private static ScreenUsage play(int gameW, int gameH, int frames) {
		return play(W, H, 0, 0, gameW, gameH, frames);
	}

	@Test
	public void precisaDeUns20SegundosDeAnimacao() {
		// Uma amostra a cada meio segundo: 40 amostras com mudança são uns 20 s de animação.
		assertEquals(40, ScreenUsage.MIN_CHANGED_SAMPLES);
	}

	@Test
	public void centroAnimadoNaoSugere() {
		// Jogo de 240x320 com só o meio animado (um personagem, um menu): cabe em 176x208, mas não
		// começa no canto, então não foi feito para uma tela menor.
		ScreenUsage usage = play(W, H, 40, 60, 170, 200, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertNull(usage.suggestion());
		assertFalse("continua olhando: o jogo pode ainda chegar no canto", usage.isDecided());
	}

	@Test
	public void faixaParadaEmbaixoNaoTrocaPorUmTamanhoQuaseIgual() {
		// Tela de 176x220 com uma faixa parada embaixo: 176x208 é quase o mesmo tamanho (mais de 75%).
		ScreenUsage usage = play(176, 220, 0, 0, 176, 208, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertNull(usage.suggestion());
		assertTrue("não há tamanho bem menor em que ele caiba: fica como está", usage.isDecided());
	}

	@Test
	public void conteudoNoCantoSugere() {
		// Começa perto do canto (uma moldura de 8 px que não muda) e vai até 176x208.
		ScreenUsage usage = play(W, H, 8, 8, 176, 208, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertTrue(usage.isDecided());
		assertArrayEquals(new int[]{176, 208}, usage.suggestion());
	}

	@Test
	public void conteudoLongeDoCantoNaoSugere() {
		ScreenUsage usage = play(W, H, 16, 0, 176, 208, ScreenUsage.MIN_CHANGED_SAMPLES);
		assertNull(usage.suggestion());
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
