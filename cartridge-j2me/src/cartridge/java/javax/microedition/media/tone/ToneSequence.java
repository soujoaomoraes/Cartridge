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

import static javax.microedition.media.tone.MidiToneConstants.*;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;

import javax.microedition.media.control.ToneControl;

/**
 * Converte uma sequência de tons da JSR-135 ({@link ToneControl}) num Standard MIDI File de formato 0.
 *
 * <p>Formato aceito (BNF da especificação):
 * <pre>
 * sequência  = VERSION 1, [TEMPO t], [RESOLUTION r], {definição de bloco}, {evento}
 * bloco      = BLOCK_START id, {evento}, BLOCK_END id
 * evento     = nota duração | SILENCE duração | PLAY_BLOCK id | SET_VOLUME v | REPEAT m (nota|SILENCE) duração
 * </pre>
 * O andamento é t * 4 batidas por minuto (padrão 120) e a duração conta em 1/r de semibreve (padrão r = 64).
 * Na conversão, a divisão do MIDI é r ticks por semínima, então cada unidade de duração vale 4 ticks.
 *
 * <p>Por defesa, a sequência é rejeitada (exceção) quando está truncada, tem valores fora do intervalo,
 * toca um bloco não definido ou recursivo, ou geraria eventos demais.
 */
public class ToneSequence {
	/** Ticks do MIDI por unidade de duração: a semibreve tem 4 semínimas e a semínima tem {@code resolution} ticks. */
	private static final int TICKS_PER_UNIT = 4;
	/** Máximo de blocos tocando um dentro do outro. */
	static final int MAX_BLOCK_DEPTH = 32;
	/** Máximo de eventos de tom ou silêncio gerados (evita arquivos gigantes com REPEAT e blocos aninhados). */
	static final int MAX_EVENTS = 65_536;

	private final byte[] sequence;
	private final Map<Integer, int[]> blocks = new HashMap<>();
	private final Deque<Integer> playing = new ArrayDeque<>();
	private MidiWriter writer;
	private int events;
	private byte[] midi;

	public ToneSequence(byte[] sequence) {
		if (sequence == null) {
			throw new IllegalArgumentException("sequence is null");
		}
		this.sequence = sequence.clone();
	}

	/** Lê e converte a sequência. Lança {@link IllegalArgumentException} se ela for inválida. */
	public void process() {
		if (midi != null) {
			return;
		}
		blocks.clear();
		playing.clear();
		events = 0;

		int pos = 0;
		if (read(pos) != ToneControl.VERSION) {
			throw new IllegalArgumentException("a sequência deve começar com VERSION");
		}
		int version = read(pos + 1);
		if (version != TONE_SEQUENCE_VERSION) {
			throw new IllegalArgumentException("versão não suportada: " + version);
		}
		pos += 2;

		int tempo = TONE_DEFAULT_TEMPO_MODIFIER;
		int resolution = TONE_DEFAULT_RESOLUTION;
		boolean tempoSeen = false;
		boolean resolutionSeen = false;
		while (pos < sequence.length) {
			byte b = sequence[pos];
			if (b == ToneControl.TEMPO && !tempoSeen) {
				tempo = readInRange(pos + 1, TONE_MIN_TEMPO_MODIFIER, TONE_MAX_TEMPO_MODIFIER, "tempo");
				tempoSeen = true;
			} else if (b == ToneControl.RESOLUTION && !resolutionSeen) {
				resolution = readInRange(pos + 1, TONE_MIN_RESOLUTION, TONE_MAX_RESOLUTION, "resolution");
				resolutionSeen = true;
			} else {
				break;
			}
			pos += 2;
		}

		int bpm = tempo * TONE_TEMPO_MULTIPLIER;
		writer = new MidiWriter(resolution, MIDI_CHANNEL);
		writer.tempo(60_000_000 / bpm);
		writer.program(MIDI_PROGRAM);
		writer.volume(MidiWriter.toMidiVolume(TONE_MAX_VOLUME));

		while (pos < sequence.length) {
			if (sequence[pos] == ToneControl.BLOCK_START) {
				pos = defineBlock(pos);
			} else {
				pos = step(pos, true, -1);
			}
		}
		midi = writer.toByteArray();
		writer = null;
	}

	/** Os bytes do arquivo MIDI (formato 0). Chama {@link #process()} se ainda não foi chamado. */
	public byte[] getByteArray() {
		if (midi == null) {
			process();
		}
		return midi.clone();
	}

	/** Guarda o intervalo do bloco que começa em {@code pos} e devolve a posição depois do BLOCK_END. */
	private int defineBlock(int pos) {
		int id = readInRange(pos + 1, TONE_MIN_BLOCK_ID, TONE_MAX_BLOCK_ID, "block id");
		int start = pos + 2;
		int p = start;
		while (true) {
			if (p >= sequence.length) {
				throw new IllegalArgumentException("bloco " + id + " sem BLOCK_END");
			}
			byte b = sequence[p];
			if (b == ToneControl.BLOCK_END) {
				int endId = readInRange(p + 1, TONE_MIN_BLOCK_ID, TONE_MAX_BLOCK_ID, "block id");
				if (endId != id) {
					throw new IllegalArgumentException("BLOCK_END " + endId + " não fecha o bloco " + id);
				}
				blocks.put(id, new int[]{start, p});
				return p + 2;
			}
			// Só valida: nada é tocado durante a definição.
			p = step(p, false, id);
		}
	}

	/**
	 * Lê um evento em {@code pos}; se {@code run}, escreve-o no MIDI. Devolve a posição do próximo evento.
	 *
	 * @param definingId bloco em definição (-1 fora de definição), que não pode tocar a si mesmo
	 */
	private int step(int pos, boolean run, int definingId) {
		byte b = sequence[pos];
		if (b >= 0 || b == ToneControl.SILENCE) {
			int duration = readDuration(pos + 1);
			if (run) {
				tone(b, duration);
			}
			return pos + 2;
		}
		switch (b) {
			case ToneControl.SET_VOLUME -> {
				int volume = readInRange(pos + 1, TONE_MIN_VOLUME, TONE_MAX_VOLUME, "volume");
				if (run) {
					writer.volume(MidiWriter.toMidiVolume(volume));
				}
				return pos + 2;
			}
			case ToneControl.PLAY_BLOCK -> {
				int id = readInRange(pos + 1, TONE_MIN_BLOCK_ID, TONE_MAX_BLOCK_ID, "block id");
				if (id == definingId || !blocks.containsKey(id)) {
					throw new IllegalArgumentException("PLAY_BLOCK de bloco não definido: " + id);
				}
				if (run) {
					playBlock(id);
				}
				return pos + 2;
			}
			case ToneControl.REPEAT -> {
				int times = readInRange(pos + 1, TONE_MIN_REPEAT, TONE_MAX_REPEAT, "repeat");
				byte note = read(pos + 2);
				if (note < 0 && note != ToneControl.SILENCE) {
					throw new IllegalArgumentException("REPEAT deve ser seguido de nota ou SILENCE");
				}
				int duration = readDuration(pos + 3);
				if (run) {
					for (int i = 0; i < times; i++) {
						tone(note, duration);
					}
				}
				return pos + 4;
			}
			default -> throw new IllegalArgumentException("evento inválido " + b + " na posição " + pos);
		}
	}

	private void playBlock(int id) {
		if (playing.contains(id)) {
			throw new IllegalArgumentException("bloco " + id + " toca a si mesmo");
		}
		if (playing.size() >= MAX_BLOCK_DEPTH) {
			throw new IllegalArgumentException("blocos aninhados demais");
		}
		int[] range = blocks.get(id);
		playing.push(id);
		for (int p = range[0]; p < range[1]; ) {
			p = step(p, true, -1);
		}
		playing.pop();
	}

	/** Escreve uma nota (ou silêncio, se {@code note} for SILENCE) com a duração em unidades da resolução. */
	private void tone(int note, int duration) {
		if (++events > MAX_EVENTS) {
			throw new IllegalArgumentException("sequência longa demais (mais de " + MAX_EVENTS + " eventos)");
		}
		long ticks = (long) duration * TICKS_PER_UNIT;
		if (note == ToneControl.SILENCE) {
			writer.advance(ticks);
		} else {
			writer.noteOn(note, MIDI_NOTE_VELOCITY);
			writer.advance(ticks);
			writer.noteOff(note);
		}
	}

	private int readDuration(int pos) {
		return readInRange(pos, TONE_MIN_DURATION, TONE_MAX_DURATION, "duration");
	}

	private int readInRange(int pos, int min, int max, String name) {
		int value = read(pos);
		if (value < min || value > max) {
			throw new IllegalArgumentException(name + " fora do intervalo: " + value + " (posição " + pos + ")");
		}
		return value;
	}

	private byte read(int pos) {
		if (pos >= sequence.length) {
			throw new IllegalArgumentException("sequência truncada na posição " + pos);
		}
		return sequence[pos];
	}
}
