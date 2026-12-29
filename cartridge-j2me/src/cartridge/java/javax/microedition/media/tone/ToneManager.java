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

import java.io.ByteArrayInputStream;
import java.io.IOException;

import javax.microedition.media.Manager;
import javax.microedition.media.MediaException;
import javax.microedition.media.Player;
import javax.microedition.media.PlayerListener;

/**
 * Tons avulsos: {@code Manager.playTone} da JSR-135 e o {@code Sound} da Nokia.
 * Cada tom vira um pequeno MIDI tocado por um {@link Player} comum ("audio/midi").
 */
public final class ToneManager {
	private static final String MIDI_TYPE = "audio/midi";
	private static final ToneManager INSTANCE = new ToneManager();

	/** Fecha o player quando o tom acaba ou dá erro, para não vazar recursos. */
	private static final PlayerListener CLOSE_WHEN_DONE = (player, event, data) -> {
		if (PlayerListener.END_OF_MEDIA.equals(event) || PlayerListener.ERROR.equals(event)) {
			player.close();
		}
	};

	private ToneManager() {
	}

	public static ToneManager getInstance() {
		return INSTANCE;
	}

	/**
	 * Cria (sem tocar) um player para um tom.
	 *
	 * @param note       nota MIDI 0-127 (C4 = 60)
	 * @param durationMs duração em milissegundos, maior que 0
	 * @param volume     0-100 (valores fora do intervalo são ajustados para 0 ou 100)
	 * @throws IllegalArgumentException se a nota ou a duração estiverem fora do intervalo
	 * @throws MediaException           se não for possível criar o player
	 */
	public static Player createPlayer(int note, int durationMs, int volume) throws MediaException {
		// JSR-135: volume abaixo de 0 vira 0 e acima de 100 vira 100; nota e duração inválidas lançam exceção.
		volume = Math.max(MidiToneConstants.TONE_MIN_VOLUME, Math.min(MidiToneConstants.TONE_MAX_VOLUME, volume));
		byte[] midi = MidiWriter.singleTone(note, durationMs, volume);
		try {
			return Manager.createPlayer(new ByteArrayInputStream(midi), MIDI_TYPE);
		} catch (IOException e) {
			throw new MediaException("não foi possível criar o tom: " + e);
		}
	}

	/**
	 * Toca um tom sem bloquear, como {@code Manager.playTone}. O player se fecha sozinho ao terminar.
	 *
	 * @throws IllegalArgumentException se a nota ou a duração estiverem fora do intervalo
	 * @throws MediaException           se o tom não puder ser tocado
	 */
	public void playTone(int note, int duration, int volume) throws MediaException {
		Player player = createPlayer(note, duration, volume);
		player.addPlayerListener(CLOSE_WHEN_DONE);
		try {
			player.start();
		} catch (MediaException | RuntimeException e) {
			player.close();
			throw e;
		}
	}
}
