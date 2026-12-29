/*
 * Cartridge (spec 0014): substitui uma biblioteca que o J2ME Loader usa e o Cartridge não traz.
 * Apache-2.0, como o resto deste módulo.
 */
package com.arthenica.ffmpegkit;

/** Sem ffmpeg: nenhum som é convertido (os WAV em ADPCM tocam só se o Android aceitar). */
public final class FFprobeKit {
	private FFprobeKit() {
	}

	public static MediaInformationSession getMediaInformation(String path) {
		return new MediaInformationSession();
	}
}
