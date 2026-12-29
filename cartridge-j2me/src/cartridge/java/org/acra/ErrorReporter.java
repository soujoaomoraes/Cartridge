/*
 * Cartridge (spec 0014): substitui uma biblioteca que o J2ME Loader usa e o Cartridge não traz.
 * Apache-2.0, como o resto deste módulo.
 */
package org.acra;

import java.util.HashMap;
import java.util.Map;

/** Guarda os dados só na memória, para o motor funcionar igual; nada é enviado. */
public final class ErrorReporter {
	private final Map<String, String> data = new HashMap<>();

	public synchronized String getCustomData(String key) {
		return data.get(key);
	}

	public synchronized String putCustomData(String key, String value) {
		return data.put(key, value);
	}
}
