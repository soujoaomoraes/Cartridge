/*
 * Cartridge (spec 0014): substitui uma biblioteca que o J2ME Loader usa e o Cartridge não traz.
 * Apache-2.0, como o resto deste módulo.
 */
package com.arthenica.ffmpegkit;

public final class FFmpegKit {
	private FFmpegKit() {
	}

	public static FFmpegSession execute(String command) {
		return new FFmpegSession();
	}
}
