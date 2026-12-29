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

import java.io.ByteArrayOutputStream;

/**
 * Monta um Standard MIDI File de formato 0 (uma trilha só), com os eventos escritos em ordem de tempo.
 * O tempo avança com {@link #advance(long)}; cada evento seguinte leva esse intervalo como delta-time.
 */
final class MidiWriter {
	/** Maior valor que cabe numa quantidade de tamanho variável do MIDI (4 bytes). */
	static final long MAX_DELTA = 0x0FFFFFFFL;

	private static final int META = 0xFF;
	private static final int META_TEMPO = 0x51;
	private static final int META_END_OF_TRACK = 0x2F;
	private static final int NOTE_OFF = 0x80;
	private static final int NOTE_ON = 0x90;
	private static final int CONTROL_CHANGE = 0xB0;
	private static final int PROGRAM_CHANGE = 0xC0;
	private static final int CC_VOLUME = 7;

	private final ByteArrayOutputStream track = new ByteArrayOutputStream();
	private final int division;
	private final int channel;
	private long pendingDelta;
	private boolean finished;

	/**
	 * @param division pulsos (ticks) por semínima, 1-32767
	 * @param channel  canal MIDI, 0-15
	 */
	MidiWriter(int division, int channel) {
		if (division < 1 || division > 0x7FFF) {
			throw new IllegalArgumentException("division = " + division);
		}
		if (channel < 0 || channel > 15) {
			throw new IllegalArgumentException("channel = " + channel);
		}
		this.division = division;
		this.channel = channel;
	}

	/** Avança o relógio da trilha em {@code ticks}. */
	void advance(long ticks) {
		if (ticks < 0) {
			throw new IllegalArgumentException("ticks = " + ticks);
		}
		pendingDelta += ticks;
		if (pendingDelta > MAX_DELTA) {
			throw new IllegalArgumentException("intervalo grande demais para o MIDI: " + pendingDelta);
		}
	}

	/** Meta-evento de andamento, em microssegundos por semínima (1-16777215). */
	void tempo(int microsPerQuarter) {
		if (microsPerQuarter < 1 || microsPerQuarter > 0xFFFFFF) {
			throw new IllegalArgumentException("tempo = " + microsPerQuarter);
		}
		writeDelta();
		track.write(META);
		track.write(META_TEMPO);
		track.write(3);
		track.write((microsPerQuarter >> 16) & 0xFF);
		track.write((microsPerQuarter >> 8) & 0xFF);
		track.write(microsPerQuarter & 0xFF);
	}

	void program(int program) {
		writeDelta();
		track.write(PROGRAM_CHANGE | channel);
		track.write(check7(program, "program"));
	}

	/** Volume do canal (controlador 7), 0-127. */
	void volume(int volume) {
		writeDelta();
		track.write(CONTROL_CHANGE | channel);
		track.write(CC_VOLUME);
		track.write(check7(volume, "volume"));
	}

	void noteOn(int note, int velocity) {
		writeDelta();
		track.write(NOTE_ON | channel);
		track.write(check7(note, "note"));
		track.write(check7(velocity, "velocity"));
	}

	void noteOff(int note) {
		writeDelta();
		track.write(NOTE_OFF | channel);
		track.write(check7(note, "note"));
		track.write(0);
	}

	/** Fecha a trilha (o intervalo pendente vira o delta do fim de trilha) e devolve o arquivo inteiro. */
	byte[] toByteArray() {
		if (!finished) {
			writeDelta();
			track.write(META);
			track.write(META_END_OF_TRACK);
			track.write(0);
			finished = true;
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream(track.size() + 22);
		// Cabeçalho: "MThd", tamanho 6, formato 0, 1 trilha, divisão.
		writeAscii(out, "MThd");
		writeInt32(out, 6);
		writeInt16(out, 0);
		writeInt16(out, 1);
		writeInt16(out, division);
		// Trilha: "MTrk", tamanho, eventos.
		writeAscii(out, "MTrk");
		writeInt32(out, track.size());
		byte[] events = track.toByteArray();
		out.write(events, 0, events.length);
		return out.toByteArray();
	}

	/** Tamanho atual dos eventos da trilha, para limitar arquivos gigantes. */
	int trackSize() {
		return track.size();
	}

	private void writeDelta() {
		if (finished) {
			throw new IllegalStateException("trilha já encerrada");
		}
		writeVarLen(track, pendingDelta);
		pendingDelta = 0;
	}

	static void writeVarLen(ByteArrayOutputStream out, long value) {
		if (value < 0 || value > MAX_DELTA) {
			throw new IllegalArgumentException("value = " + value);
		}
		// Grupos de 7 bits, do mais significativo para o menos; bit 7 = "continua".
		int shift = 21;
		while (shift > 0 && (value >> shift) == 0) {
			shift -= 7;
		}
		for (; shift > 0; shift -= 7) {
			out.write((int) (((value >> shift) & 0x7F) | 0x80));
		}
		out.write((int) (value & 0x7F));
	}

	private static int check7(int value, String name) {
		if (value < 0 || value > 127) {
			throw new IllegalArgumentException(name + " = " + value);
		}
		return value;
	}

	private static void writeAscii(ByteArrayOutputStream out, String s) {
		for (int i = 0; i < s.length(); i++) {
			out.write(s.charAt(i));
		}
	}

	private static void writeInt32(ByteArrayOutputStream out, int v) {
		out.write((v >>> 24) & 0xFF);
		out.write((v >>> 16) & 0xFF);
		out.write((v >>> 8) & 0xFF);
		out.write(v & 0xFF);
	}

	private static void writeInt16(ByteArrayOutputStream out, int v) {
		out.write((v >>> 8) & 0xFF);
		out.write(v & 0xFF);
	}

	/**
	 * MIDI de um tom só, como {@code Manager.playTone}: 1 tick = 1 ms (60 bpm, 1000 ticks por semínima).
	 *
	 * @param note       0-127
	 * @param durationMs maior que 0
	 * @param volume     0-100
	 */
	static byte[] singleTone(int note, int durationMs, int volume) {
		if (note < MidiToneConstants.TONE_MIN_NOTE || note > MidiToneConstants.TONE_MAX_NOTE) {
			throw new IllegalArgumentException("note = " + note);
		}
		if (durationMs <= 0 || durationMs > MAX_DELTA) {
			throw new IllegalArgumentException("duration = " + durationMs);
		}
		if (volume < MidiToneConstants.TONE_MIN_VOLUME || volume > MidiToneConstants.TONE_MAX_VOLUME) {
			throw new IllegalArgumentException("volume = " + volume);
		}
		MidiWriter writer = new MidiWriter(1000, MidiToneConstants.MIDI_CHANNEL);
		writer.tempo(1_000_000);
		writer.program(MidiToneConstants.MIDI_PROGRAM);
		writer.volume(toMidiVolume(volume));
		writer.noteOn(note, MidiToneConstants.MIDI_NOTE_VELOCITY);
		writer.advance(durationMs);
		writer.noteOff(note);
		return writer.toByteArray();
	}

	/** Converte o volume 0-100 da JSR-135 para o 0-127 do MIDI (arredondado). */
	static int toMidiVolume(int volume) {
		return (volume * MidiToneConstants.MIDI_MAX_VOLUME + MidiToneConstants.TONE_MAX_VOLUME / 2)
				/ MidiToneConstants.TONE_MAX_VOLUME;
	}
}
