/*
 * Cartridge (spec 0014): substitui uma biblioteca que o J2ME Loader usa e o Cartridge não traz.
 * Apache-2.0, como o resto deste módulo.
 */
package com.arthenica.ffmpegkit;

import java.util.Collections;
import java.util.List;

public final class MediaInformation {
	public List<StreamInformation> getStreams() {
		return Collections.emptyList();
	}
}
