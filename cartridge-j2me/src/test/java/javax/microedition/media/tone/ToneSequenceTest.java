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
 *
 * Implementação própria do Cartridge (spec 0014), escrita a partir da especificação JSR-135, sem o código da Nokia.
 */

package javax.microedition.media.tone;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.Test;

public class ToneSequenceTest {
	private static final byte VERSION = -2;
	private static final byte TEMPO = -3;
	private static final byte RESOLUTION = -4;
	private static final byte BLOCK_START = -5;
	private static final byte BLOCK_END = -6;
	private static final byte PLAY_BLOCK = -7;
	private static final byte SET_VOLUME = -8;
	private static final byte REPEAT = -9;
	private static final byte SILENCE = -1;
	private static final byte C4 = 60;

	// --- Leitor mínimo de MIDI (formato 0) para conferir o resultado ---

	/** Divisão (ticks por semínima) do cabeçalho. */
	private static int division(byte[] midi) {
		return ((midi[12] & 0xFF) << 8) | (midi[13] & 0xFF);
	}

	/** Eventos da trilha como texto: "t=<tick> on <nota>", "off", "vol", "prog", "tempo", "end". */
	private static List<String> events(byte[] midi) {
		assertEquals("MThd", new String(midi, 0, 4));
		assertEquals(6, readInt(midi, 4));
		assertEquals(0, ((midi[8] & 0xFF) << 8) | (midi[9] & 0xFF)); // formato 0
		assertEquals(1, ((midi[10] & 0xFF) << 8) | (midi[11] & 0xFF)); // 1 trilha
		assertEquals("MTrk", new String(midi, 14, 4));
		int length = readInt(midi, 18);
		assertEquals(midi.length, 22 + length);

		List<String> out = new ArrayList<>();
		int pos = 22;
		long time = 0;
		while (pos < midi.length) {
			long delta = 0;
			int b;
			do {
				b = midi[pos++] & 0xFF;
				delta = (delta << 7) | (b & 0x7F);
			} while ((b & 0x80) != 0);
			time += delta;
			int status = midi[pos++] & 0xFF;
			switch (status & 0xF0) {
				case 0x90 -> {
					out.add("t=" + time + " on " + midi[pos] + " v" + midi[pos + 1]);
					pos += 2;
				}
				case 0x80 -> {
					out.add("t=" + time + " off " + midi[pos]);
					pos += 2;
				}
				case 0xB0 -> {
					assertEquals(7, midi[pos]);
					out.add("t=" + time + " vol " + midi[pos + 1]);
					pos += 2;
				}
				case 0xC0 -> {
					out.add("t=" + time + " prog " + midi[pos]);
					pos += 1;
				}
				case 0xF0 -> {
					assertEquals(0xFF, status);
					int type = midi[pos++] & 0xFF;
					int len = midi[pos++] & 0xFF;
					if (type == 0x51) {
						assertEquals(3, len);
						int us = ((midi[pos] & 0xFF) << 16) | ((midi[pos + 1] & 0xFF) << 8) | (midi[pos + 2] & 0xFF);
						out.add("t=" + time + " tempo " + us);
					} else if (type == 0x2F) {
						out.add("t=" + time + " end");
					} else {
						throw new AssertionError("meta inesperado " + type);
					}
					pos += len;
				}
				default -> throw new AssertionError("status inesperado " + status);
			}
		}
		return out;
	}

	private static int readInt(byte[] b, int pos) {
		return ((b[pos] & 0xFF) << 24) | ((b[pos + 1] & 0xFF) << 16) | ((b[pos + 2] & 0xFF) << 8) | (b[pos + 3] & 0xFF);
	}

	private static List<String> convert(int... values) {
		byte[] sequence = new byte[values.length];
		for (int i = 0; i < values.length; i++) {
			sequence[i] = (byte) values[i];
		}
		ToneSequence tone = new ToneSequence(sequence);
		tone.process();
		return events(tone.getByteArray());
	}

	private static List<String> notes(List<String> events) {
		List<String> out = new ArrayList<>();
		for (String e : events) {
			if (e.contains(" on ") || e.contains(" off ") || e.contains(" vol ") || e.endsWith(" end")) {
				out.add(e);
			}
		}
		// Tira o volume inicial (sempre 127 no tick 0).
		assertEquals("t=0 vol 127", out.remove(0));
		return out;
	}

	// --- Testes ---

	@Test
	public void sequenciaSimplesComTempoEResolucaoPadrao() {
		// Padrão: 120 bpm (500000 us por semínima) e resolução 64 (divisão 64, 4 ticks por unidade).
		ToneSequence tone = new ToneSequence(new byte[]{VERSION, 1, C4, 8, 62, 16});
		tone.process();
		byte[] midi = tone.getByteArray();
		assertEquals(64, division(midi));
		List<String> ev = events(midi);
		assertEquals(Arrays.asList(
				"t=0 tempo 500000",
				"t=0 prog 80",
				"t=0 vol 127",
				"t=0 on 60 v127",
				"t=32 off 60",
				"t=32 on 62 v127",
				"t=96 off 62",
				"t=96 end"), ev);
	}

	@Test
	public void tempoEResolucaoDefinidos() {
		// TEMPO 15 = 60 bpm = 1000000 us; RESOLUTION 16 = divisão 16.
		ToneSequence tone = new ToneSequence(new byte[]{VERSION, 1, TEMPO, 15, RESOLUTION, 16, C4, 4});
		byte[] midi = tone.getByteArray(); // process() implícito
		assertEquals(16, division(midi));
		List<String> ev = events(midi);
		assertEquals("t=0 tempo 1000000", ev.get(0));
		// 4 unidades de 1/16 = uma semínima = 16 ticks.
		assertTrue(ev.contains("t=16 off 60"));
	}

	@Test
	public void blocoEPlayBlock() {
		List<String> ev = notes(convert(VERSION, 1,
				BLOCK_START, 0, C4, 1, 64, 1, BLOCK_END, 0,
				PLAY_BLOCK, 0, 67, 2, PLAY_BLOCK, 0));
		assertEquals(Arrays.asList(
				"t=0 on 60 v127", "t=4 off 60",
				"t=4 on 64 v127", "t=8 off 64",
				"t=8 on 67 v127", "t=16 off 67",
				"t=16 on 60 v127", "t=20 off 60",
				"t=20 on 64 v127", "t=24 off 64",
				"t=24 end"), ev);
	}

	@Test
	public void blocoQueTocaOutroBloco() {
		List<String> ev = notes(convert(VERSION, 1,
				BLOCK_START, 1, C4, 1, BLOCK_END, 1,
				BLOCK_START, 2, PLAY_BLOCK, 1, PLAY_BLOCK, 1, BLOCK_END, 2,
				PLAY_BLOCK, 2));
		assertEquals(Arrays.asList(
				"t=0 on 60 v127", "t=4 off 60",
				"t=4 on 60 v127", "t=8 off 60",
				"t=8 end"), ev);
	}

	@Test
	public void repeat() {
		List<String> ev = notes(convert(VERSION, 1, REPEAT, 3, C4, 2, REPEAT, 2, SILENCE, 1, 62, 1));
		assertEquals(Arrays.asList(
				"t=0 on 60 v127", "t=8 off 60",
				"t=8 on 60 v127", "t=16 off 60",
				"t=16 on 60 v127", "t=24 off 60",
				// duas pausas de 1 unidade = 8 ticks
				"t=32 on 62 v127", "t=36 off 62",
				"t=36 end"), ev);
	}

	@Test
	public void setVolume() {
		List<String> ev = notes(convert(VERSION, 1, SET_VOLUME, 50, C4, 1, SET_VOLUME, 0, C4, 1, SET_VOLUME, 100, C4, 1));
		assertEquals(Arrays.asList(
				"t=0 vol 64", "t=0 on 60 v127", "t=4 off 60",
				"t=4 vol 0", "t=4 on 60 v127", "t=8 off 60",
				"t=8 vol 127", "t=8 on 60 v127", "t=12 off 60",
				"t=12 end"), ev);
	}

	@Test
	public void silencioAvancaOTempoInclusiveNoFim() {
		List<String> ev = notes(convert(VERSION, 1, SILENCE, 4, C4, 1, SILENCE, 8));
		assertEquals(Arrays.asList("t=16 on 60 v127", "t=20 off 60", "t=52 end"), ev);
	}

	@Test
	public void sequenciasInvalidasLancamExcecao() {
		byte[][] invalid = {
				{},                                            // vazia
				{C4, 8},                                       // sem VERSION
				{VERSION, 2, C4, 8},                           // versão errada
				{VERSION, 1, C4},                              // truncada (sem duração)
				{VERSION, 1, C4, 0},                           // duração 0
				{VERSION, 1, C4, -10},                         // duração negativa
				{VERSION, 1, TEMPO, 4, C4, 8},                 // tempo abaixo de 5
				{VERSION, 1, RESOLUTION, 0, C4, 8},            // resolução 0
				{VERSION, 1, SET_VOLUME, 101},                 // volume acima de 100
				{VERSION, 1, PLAY_BLOCK, 3},                   // bloco não definido
				{VERSION, 1, BLOCK_START, 0, C4, 1},           // bloco sem BLOCK_END
				{VERSION, 1, BLOCK_START, 0, C4, 1, BLOCK_END, 1}, // BLOCK_END de outro bloco
				{VERSION, 1, BLOCK_START, 0, PLAY_BLOCK, 0, BLOCK_END, 0}, // bloco toca a si mesmo
				{VERSION, 1, BLOCK_START, 0, BLOCK_START, 1, BLOCK_END, 1, BLOCK_END, 0}, // definição aninhada
				{VERSION, 1, REPEAT, 2, PLAY_BLOCK, 0},        // REPEAT sem nota
				{VERSION, 1, REPEAT, 0, C4, 1},                // REPEAT 0
				{VERSION, 1, C4, 1, TEMPO, 30},                // TEMPO no meio da sequência
				{VERSION, 1, -20, 1},                          // comando desconhecido
		};
		for (byte[] seq : invalid) {
			assertThrows(Arrays.toString(seq), IllegalArgumentException.class, () -> new ToneSequence(seq).process());
		}
		assertThrows(IllegalArgumentException.class, () -> new ToneSequence(null));
	}

	@Test
	public void blocoRedefinidoQueViraRecursaoLancaExcecao() {
		// B toca A; depois A é redefinido para tocar B: tocar A entraria em laço sem fim.
		byte[] seq = {VERSION, 1,
				BLOCK_START, 0, C4, 1, BLOCK_END, 0,
				BLOCK_START, 1, PLAY_BLOCK, 0, BLOCK_END, 1,
				BLOCK_START, 0, PLAY_BLOCK, 1, BLOCK_END, 0,
				PLAY_BLOCK, 0};
		assertThrows(IllegalArgumentException.class, () -> new ToneSequence(seq).process());
	}

	@Test
	public void sequenciaQueExplodeComBlocosAninhadosELimitada() {
		// Cada bloco toca o anterior duas vezes: 2^20 notas no fim, acima do limite.
		List<Byte> seq = new ArrayList<>(Arrays.asList(VERSION, (byte) 1, BLOCK_START, (byte) 0, REPEAT, (byte) 127, C4, (byte) 1, BLOCK_END, (byte) 0));
		for (int i = 1; i <= 20; i++) {
			seq.addAll(Arrays.asList(BLOCK_START, (byte) i, PLAY_BLOCK, (byte) (i - 1), PLAY_BLOCK, (byte) (i - 1), BLOCK_END, (byte) i));
		}
		seq.addAll(Arrays.asList(PLAY_BLOCK, (byte) 20));
		byte[] bytes = new byte[seq.size()];
		for (int i = 0; i < bytes.length; i++) {
			bytes[i] = seq.get(i);
		}
		assertThrows(IllegalArgumentException.class, () -> new ToneSequence(bytes).process());
	}

	@Test
	public void tomAvulsoComoPlayTone() {
		byte[] midi = MidiWriter.singleTone(69, 250, 100);
		assertEquals(1000, division(midi));
		assertEquals(Arrays.asList(
				"t=0 tempo 1000000", "t=0 prog 80", "t=0 vol 127",
				"t=0 on 69 v127", "t=250 off 69", "t=250 end"), events(midi));
		// Duração longa usa delta de vários bytes.
		assertTrue(events(MidiWriter.singleTone(60, 3_000_000, 50)).contains("t=3000000 off 60"));
		assertThrows(IllegalArgumentException.class, () -> MidiWriter.singleTone(128, 100, 100));
		assertThrows(IllegalArgumentException.class, () -> MidiWriter.singleTone(-1, 100, 100));
		assertThrows(IllegalArgumentException.class, () -> MidiWriter.singleTone(60, 0, 100));
	}

	@Test
	public void constantes() {
		assertEquals("javax.microedition.media.control.ToneControl", MidiToneConstants.TONE_CONTROL_FULL_NAME);
		assertEquals(100, MidiToneConstants.TONE_MAX_VOLUME);
	}
}
