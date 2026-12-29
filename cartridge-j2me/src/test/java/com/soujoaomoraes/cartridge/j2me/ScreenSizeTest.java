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
import static org.junit.Assert.assertNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

public class ScreenSizeTest {
	@Test
	public void leOTamanhoOriginalDaNokia() {
		Map<String, String> attrs = new HashMap<>();
		attrs.put("Nokia-MIDlet-Original-Display-Size", "176,208");
		assertArrayEquals(new int[]{176, 208}, ScreenSize.fromManifest(attrs));
	}

	@Test
	public void aceitaOutrosSeparadoresEEspacos() {
		assertArrayEquals(new int[]{240, 320}, ScreenSize.parse(" 240 x 320 "));
		assertArrayEquals(new int[]{128, 160}, ScreenSize.parse("128X160"));
		assertArrayEquals(new int[]{320, 240}, ScreenSize.parse("320*240"));
		assertArrayEquals(new int[]{360, 640}, ScreenSize.parse("360, 640"));
	}

	@Test
	public void recusaTamanhoEstranho() {
		assertNull(ScreenSize.parse("240"));
		assertNull(ScreenSize.parse("abc,def"));
		assertNull(ScreenSize.parse("0,320"));
		assertNull(ScreenSize.parse("5000,320"));
		assertNull(ScreenSize.parse(null));
	}

	@Test
	public void oOriginalVemAntesDoAlvo() {
		Map<String, String> attrs = new HashMap<>();
		attrs.put("Nokia-MIDlet-Target-Display-Size", "240,320");
		assertArrayEquals(new int[]{240, 320}, ScreenSize.fromManifest(attrs));
		attrs.put("Nokia-MIDlet-Original-Display-Size", "128,128");
		assertArrayEquals(new int[]{128, 128}, ScreenSize.fromManifest(attrs));
	}

	@Test
	public void leOsJogosMidxlet() {
		Map<String, String> attrs = new HashMap<>();
		attrs.put("MIDxlet-Application-Resolution", "176,183");
		assertArrayEquals(new int[]{176, 183}, ScreenSize.fromManifest(attrs));
		attrs.put("Nokia-MIDlet-Original-Display-Size", "240,320");
		assertArrayEquals(new int[]{240, 320}, ScreenSize.fromManifest(attrs));
	}

	@Test
	public void semAtributoNaoInventa() {
		Map<String, String> attrs = new HashMap<>();
		attrs.put("MIDlet-Name", "Bounce");
		assertNull(ScreenSize.fromManifest(attrs));
		assertNull(ScreenSize.fromManifest(null));
	}

	@Test
	public void padraoEOX2() {
		assertArrayEquals(new int[]{240, 320}, ScreenSize.forGame(new HashMap<>()));
		Map<String, String> attrs = new HashMap<>();
		attrs.put("Nokia-MIDlet-Original-Display-Size", "176,220");
		assertArrayEquals(new int[]{176, 220}, ScreenSize.forGame(attrs));
	}

	@Test
	public void opcoesDoMenu() {
		List<int[]> options = ScreenSize.options(null);
		assertEquals(7, options.size());
		assertEquals("128x128", ScreenSize.label(options.get(0)));
		assertEquals("128x160", ScreenSize.label(options.get(1)));
		assertEquals("176x208", ScreenSize.label(options.get(2)));
		assertEquals("176x220", ScreenSize.label(options.get(3)));
		assertEquals("240x320", ScreenSize.label(options.get(4)));
		assertEquals("320x240", ScreenSize.label(options.get(5)));
		assertEquals("360x640", ScreenSize.label(options.get(6)));
	}

	@Test
	public void oTamanhoDoJogoEntraNasOpcoes() {
		assertEquals(7, ScreenSize.options(new int[]{240, 320}).size());
		List<int[]> options = ScreenSize.options(new int[]{132, 176});
		assertEquals(8, options.size());
		assertArrayEquals(new int[]{132, 176}, options.get(0));
	}

	@Test
	public void achaAOpcaoAtual() {
		List<int[]> options = ScreenSize.options(null);
		assertEquals(4, ScreenSize.indexOf(options, 240, 320));
		assertEquals(-1, ScreenSize.indexOf(options, 200, 200));
	}
}
