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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Cartridge: tamanho da tela virtual de um jogo Java (spec 0014). Usa o atributo do próprio jogo no
 * manifesto quando existe; senão, 240x320 (a tela do Nokia X2, a mais comum). As opções do menu ☰
 * são os tamanhos de celular mais usados, mais o do jogo, se for outro.
 */
public final class ScreenSize {
	public static final int[] DEFAULT = {240, 320};

	/** Atributos do manifesto com o tamanho da tela, na ordem de preferência. */
	static final String[] MANIFEST_KEYS = {
			"Nokia-MIDlet-Original-Display-Size",
			"Nokia-MIDlet-Target-Display-Size",
			// Jogos "MIDxlet" (6 dos 2311 do pacote de teste; nenhum usa os da Nokia).
			"MIDxlet-Application-Resolution",
	};

	static final int[][] STANDARD = {
			{128, 128}, {128, 160}, {176, 208}, {176, 220}, {240, 320}, {320, 240}, {360, 640},
	};

	private static final int MIN = 64;
	private static final int MAX = 1280;

	private ScreenSize() {
	}

	/** "240,320", "240x320", "240 X 320" ou "240*320"; null se não for um tamanho de tela. */
	public static int[] parse(String value) {
		if (value == null) {
			return null;
		}
		String[] parts = value.trim().split("\\s*[,xX*]\\s*");
		if (parts.length != 2) {
			return null;
		}
		try {
			int width = Integer.parseInt(parts[0].trim());
			int height = Integer.parseInt(parts[1].trim());
			if (width < MIN || height < MIN || width > MAX || height > MAX) {
				return null;
			}
			return new int[]{width, height};
		} catch (NumberFormatException e) {
			return null;
		}
	}

	/** O tamanho declarado pelo jogo, ou null se ele não declara. */
	public static int[] fromManifest(Map<String, String> attrs) {
		if (attrs == null) {
			return null;
		}
		for (String key : MANIFEST_KEYS) {
			int[] size = parse(attrs.get(key));
			if (size != null) {
				return size;
			}
		}
		return null;
	}

	/** O tamanho inicial do jogo: o do manifesto ou o padrão. */
	public static int[] forGame(Map<String, String> attrs) {
		int[] size = fromManifest(attrs);
		return size != null ? size : DEFAULT.clone();
	}

	/** As opções do menu: o tamanho do jogo primeiro, se não for um dos comuns, e depois os comuns. */
	public static List<int[]> options(int[] gameSize) {
		List<int[]> options = new ArrayList<>();
		for (int[] size : STANDARD) {
			options.add(size.clone());
		}
		if (gameSize != null && indexOf(options, gameSize[0], gameSize[1]) < 0) {
			options.add(0, gameSize.clone());
		}
		return options;
	}

	public static int indexOf(List<int[]> options, int width, int height) {
		for (int i = 0; i < options.size(); i++) {
			if (options.get(i)[0] == width && options.get(i)[1] == height) {
				return i;
			}
		}
		return -1;
	}

	public static String label(int[] size) {
		return size[0] + "x" + size[1];
	}
}
