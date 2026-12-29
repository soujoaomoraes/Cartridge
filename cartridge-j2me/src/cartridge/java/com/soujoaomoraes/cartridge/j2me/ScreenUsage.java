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

/**
 * Cartridge (spec 0014): descobre que parte da tela o jogo usa de verdade. Muitos jogos foram feitos
 * para um celular de tela menor (176x208, 128x128...) e não dizem isso no manifesto: desenham num
 * canto da tela de 240x320 e deixam o resto vazio ou com a sobra da abertura. Aqui só contam os pixels
 * que mudam entre uma amostra e a próxima (a sobra parada não conta). Com amostras suficientes, sugere
 * o menor tamanho comum que contém essa área, só se: a área começa perto do canto de cima à esquerda
 * (menos de 16 px; quem só anima o meio da tela não foi feito para uma tela menor) e o tamanho sugerido
 * tem no máximo 3/4 da área da tela atual (uma faixa parada embaixo não troca 176x220 por 176x208).
 * Quem chama decide quando não observar (ex.: o tamanho veio do manifesto do jogo).
 */
public final class ScreenUsage {
	/** Amostras com mudança necessárias para decidir (uma a cada meio segundo: uns 20 s de animação). */
	public static final int MIN_CHANGED_SAMPLES = 40;

	/** A área usada precisa começar a menos disto do canto de cima à esquerda. */
	static final int CORNER = 16;

	private final int width;
	private final int height;
	private int[] previous;
	private int minX = Integer.MAX_VALUE;
	private int minY = Integer.MAX_VALUE;
	private int maxX = -1;
	private int maxY = -1;
	private int changedSamples;

	public ScreenUsage(int width, int height) {
		this.width = width;
		this.height = height;
	}

	/** Uma amostra da tela (width * height pixels, linha a linha). Diz se ela mudou desde a anterior. */
	public boolean addSample(int[] pixels) {
		if (pixels.length != width * height) {
			throw new IllegalArgumentException("amostra de " + pixels.length + " pixels");
		}
		boolean changed = false;
		if (previous != null) {
			for (int y = 0; y < height; y++) {
				int row = y * width;
				for (int x = 0; x < width; x++) {
					if (pixels[row + x] != previous[row + x]) {
						changed = true;
						if (x < minX) minX = x;
						if (y < minY) minY = y;
						if (x > maxX) maxX = x;
						if (y > maxY) maxY = y;
					}
				}
			}
			if (changed) {
				changedSamples++;
			}
		} else {
			previous = new int[pixels.length];
		}
		System.arraycopy(pixels, 0, previous, 0, pixels.length);
		return changed;
	}

	private boolean isReady() {
		return changedSamples >= MIN_CHANGED_SAMPLES;
	}

	/**
	 * Se já dá para decidir: há um tamanho menor em que o jogo cabe, ou ele usa mais do que qualquer
	 * tamanho menor (fica como está). Só uma animação pequena mexendo ainda não decide nada.
	 */
	public boolean isDecided() {
		return isReady() && (suggestion() != null || !fitsSmallerSize());
	}

	/** Um tamanho comum menor que a tela e com no máximo 3/4 da área dela. */
	private boolean isMuchSmaller(int[] size) {
		int w = size[0];
		int h = size[1];
		boolean smaller = w <= width && h <= height && (w < width || h < height);
		return smaller && (long) w * h * 4 <= (long) width * height * 3;
	}

	private boolean fitsSmallerSize() {
		for (int[] size : ScreenSize.STANDARD) {
			if (isMuchSmaller(size) && maxX < size[0] && maxY < size[1]) {
				return true;
			}
		}
		return false;
	}

	/**
	 * O tamanho menor em que o jogo cabe, ou null para ficar como está (ainda sem amostras suficientes,
	 * jogo que usa a tela toda, área que não começa no canto, tamanho quase igual ao atual, ou só uma
	 * animação pequena mexendo, que não diz o tamanho do jogo).
	 */
	public int[] suggestion() {
		if (!isReady() || minX >= CORNER || minY >= CORNER) {
			return null;
		}
		int usedWidth = maxX + 1;
		int usedHeight = maxY + 1;
		int[] best = null;
		for (int[] size : ScreenSize.STANDARD) {
			int w = size[0];
			int h = size[1];
			boolean fits = usedWidth <= w && usedHeight <= h;
			// O jogo precisa ocupar boa parte do tamanho (3/4 da largura e metade da altura).
			boolean fills = usedWidth * 4 >= w * 3 && usedHeight * 2 >= h;
			if (isMuchSmaller(size) && fits && fills && (best == null || w * h < best[0] * best[1])) {
				best = size;
			}
		}
		return best == null ? null : best.clone();
	}
}
