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

/**
 * Constantes do formato de sequência de tons (JSR-135, ToneControl) e da conversão para MIDI.
 */
public final class MidiToneConstants {
	/** Nome completo da interface de controle de tons, usado em {@code Controllable.getControl}. */
	public static final String TONE_CONTROL_FULL_NAME = "javax.microedition.media.control.ToneControl";

	/** Volume máximo de um tom (escala 0-100 da JSR-135). */
	public static final int TONE_MAX_VOLUME = 100;
	/** Volume mínimo de um tom. */
	public static final int TONE_MIN_VOLUME = 0;

	/** Única versão de sequência definida pela especificação. */
	public static final int TONE_SEQUENCE_VERSION = 1;

	/** Nota mínima e máxima (C4 = 60). */
	public static final int TONE_MIN_NOTE = 0;
	public static final int TONE_MAX_NOTE = 127;

	/** Andamento padrão: 120 batidas por minuto (modificador 30, porque bpm = modificador * 4). */
	public static final int TONE_DEFAULT_TEMPO_MODIFIER = 30;
	public static final int TONE_MIN_TEMPO_MODIFIER = 5;
	public static final int TONE_MAX_TEMPO_MODIFIER = 127;
	public static final int TONE_TEMPO_MULTIPLIER = 4;

	/** Resolução padrão: a semibreve dividida em 64 unidades. */
	public static final int TONE_DEFAULT_RESOLUTION = 64;
	public static final int TONE_MIN_RESOLUTION = 1;
	public static final int TONE_MAX_RESOLUTION = 127;

	/** Limites de duração, bloco e repetição (valores de 1 byte positivo). */
	public static final int TONE_MIN_DURATION = 1;
	public static final int TONE_MAX_DURATION = 127;
	public static final int TONE_MIN_BLOCK_ID = 0;
	public static final int TONE_MAX_BLOCK_ID = 127;
	public static final int TONE_MIN_REPEAT = 1;
	public static final int TONE_MAX_REPEAT = 127;

	/** Canal e instrumento MIDI fixos (canal 0, programa 80 = "Lead 1 (square)", parecido com o bipe dos celulares). */
	public static final int MIDI_CHANNEL = 0;
	public static final int MIDI_PROGRAM = 80;
	public static final int MIDI_MAX_VOLUME = 127;
	public static final int MIDI_NOTE_VELOCITY = 127;

	private MidiToneConstants() {
	}
}
