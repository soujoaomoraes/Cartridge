/*
 * Cartridge (spec 0014): substitui uma biblioteca que o J2ME Loader usa e o Cartridge não traz.
 * Apache-2.0, como o resto deste módulo.
 */
package org.acra;

/** Sem relatórios de erro para o J2ME Loader: o Cartridge não envia nada. */
public final class ACRA {
	private static final ErrorReporter REPORTER = new ErrorReporter();

	private ACRA() {
	}

	public static ErrorReporter getErrorReporter() {
		return REPORTER;
	}
}
