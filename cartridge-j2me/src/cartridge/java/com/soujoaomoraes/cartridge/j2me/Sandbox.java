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

import java.util.Locale;
import java.util.Set;

import javax.microedition.io.ConnectionNotFoundException;
import javax.microedition.media.MediaException;

/**
 * Cartridge (spec 0014): os jogos Java rodam como num celular sem rede. Só abrem arquivos e recursos do
 * próprio jogo; internet, SMS, Bluetooth, portas e captura de som, foto ou vídeo são recusados, mesmo que o
 * app tenha essas permissões para outras coisas.
 */
public final class Sandbox {
	private static final Set<String> ALLOWED_SCHEMES = Set.of("file", "resource");

	private Sandbox() {
	}

	/** Lança ConnectionNotFoundException se o endereço não for de arquivo ou recurso do jogo. */
	public static String checkConnection(String name) throws ConnectionNotFoundException {
		if (!isConnectionAllowed(name)) {
			throw new ConnectionNotFoundException("Sem conexão: " + name);
		}
		return name;
	}

	/** Lança MediaException para captura (câmera e microfone). */
	public static void checkPlayerLocator(String locator) throws MediaException {
		if (locator != null && locator.toLowerCase(Locale.ROOT).startsWith("capture:")) {
			throw new MediaException("Captura desativada: " + locator);
		}
	}

	public static boolean isConnectionAllowed(String name) {
		if (name == null) {
			return false;
		}
		int colon = name.indexOf(':');
		if (colon <= 0) {
			return false;
		}
		return ALLOWED_SCHEMES.contains(name.substring(0, colon).trim().toLowerCase(Locale.ROOT));
	}
}
