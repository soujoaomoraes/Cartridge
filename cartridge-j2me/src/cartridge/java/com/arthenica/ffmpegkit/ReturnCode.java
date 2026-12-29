/*
 * Cartridge (spec 0014): substitui uma biblioteca que o J2ME Loader usa e o Cartridge não traz.
 * Apache-2.0, como o resto deste módulo.
 */
package com.arthenica.ffmpegkit;

public final class ReturnCode {
	public boolean isValueSuccess() {
		return false;
	}

	public int getValue() {
		return 1;
	}
}
