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

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Enumeration;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Cartridge (spec 0014): o 3D da Nokia (M3G, EPL-1.0) não vem no app. A pessoa põe o
 * cartridge-m3g.zip (github.com/soujoaomoraes/cartridge-m3g) na pasta bios, e aqui ele é conferido e
 * aberto para o ABI do aparelho. Este arquivo só lida com o zip: nenhum código EPL mora no motor.
 */
public final class M3gModule {
	public static final String ZIP_NAME = "cartridge-m3g.zip";
	/** A versão do zip que este motor espera (versao.txt). */
	public static final int VERSION = 1;
	public static final String DOWNLOAD_URL = "https://github.com/soujoaomoraes/cartridge-m3g/releases";
	/**
	 * Só o endereço das mensagens vira link, sem a pontuação que vem logo depois ("cartridge-m3g.zip"
	 * também pareceria um site: .zip é domínio).
	 */
	public static final Pattern LINK = Pattern.compile("https://[^\\s]*[^\\s,.;:)]");

	private static final byte[] M3G_PACKAGE = "javax/microedition/m3g/".getBytes(StandardCharsets.US_ASCII);
	private static final String DEX = "m3g.dex";
	private static final String LIBRARY = "libjavam3g.so";

	private M3gModule() {
	}

	/** O zip não é da versão que o motor espera (ou não é o zip do 3D). */
	public static final class WrongVersionException extends IOException {
		public final String found;

		WrongVersionException(String found) {
			super("cartridge-m3g.zip versão '" + found + "', esperada " + VERSION);
			this.found = found;
		}
	}

	/** O zip não tem a biblioteca para o ABI deste processo. */
	public static final class NoAbiException extends IOException {
		NoAbiException() {
			super("cartridge-m3g.zip sem a biblioteca para este aparelho");
		}
	}

	/**
	 * O ABI em que o processo roda, pela pasta das bibliotecas nativas do app (applicationInfo
	 * .nativeLibraryDir termina em lib/arm64, lib/x86_64...). Build.SUPPORTED_ABIS diz o que o aparelho
	 * aceita, não o que o processo usa (um APK só arm64 num x86_64 com tradução roda como arm64).
	 */
	public static String abiOf(String nativeLibraryDir) {
		if (nativeLibraryDir == null) {
			return null;
		}
		String name = new File(nativeLibraryDir).getName();
		switch (name) {
			case "arm64": return "arm64-v8a";
			case "arm": return "armeabi-v7a";
			case "x86_64":
			case "x86": return name;
			default: return null;
		}
	}

	/** O 3D aberto: o dex (só leitura) e a pasta com a libjavam3g.so do ABI do aparelho. */
	public static final class Installed {
		public final File dex;
		public final File libDir;

		Installed(File dex, File libDir) {
			this.dex = dex;
			this.libDir = libDir;
		}
	}

	/** Se alguma classe do jogo usa o 3D da Nokia (javax.microedition.m3g). */
	public static boolean usesM3g(File jar) throws IOException {
		try (ZipFile zip = new ZipFile(jar)) {
			Enumeration<? extends ZipEntry> entries = zip.entries();
			while (entries.hasMoreElements()) {
				ZipEntry entry = entries.nextElement();
				if (entry.isDirectory() || !entry.getName().endsWith(".class")) {
					continue;
				}
				try (InputStream in = zip.getInputStream(entry)) {
					if (contains(readAll(in), M3G_PACKAGE)) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/**
	 * Confere a versão e abre o zip em destRoot, para o primeiro ABI da lista que o zip tiver. Se o mesmo
	 * zip já foi aberto, usa o que está lá. Aberturas de zips antigos são apagadas.
	 */
	public static Installed install(File zipFile, File destRoot, String[] abis) throws IOException {
		// Lê de uma cópia: se a procura de jogos trocar o zip no meio, o hash e o conteúdo continuam do
		// mesmo arquivo.
		File parent = destRoot.getAbsoluteFile().getParentFile();
		if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
			throw new IOException("Não consegui criar " + parent);
		}
		File copy = new File(parent, destRoot.getName() + ".zip.tmp");
		try {
			copyFile(zipFile, copy);
			return installCopy(copy, destRoot, abis);
		} finally {
			//noinspection ResultOfMethodCallIgnored
			copy.delete();
		}
	}

	private static Installed installCopy(File zipFile, File destRoot, String[] abis) throws IOException {
		try (ZipFile zip = new ZipFile(zipFile)) {
			ZipEntry versionEntry = zip.getEntry("versao.txt");
			String version = "";
			if (versionEntry != null) {
				try (InputStream in = zip.getInputStream(versionEntry)) {
					version = new String(readAll(in), StandardCharsets.UTF_8).trim();
				}
			}
			if (!String.valueOf(VERSION).equals(version) || zip.getEntry(DEX) == null) {
				throw new WrongVersionException(version);
			}
			String abi = null;
			for (String candidate : abis) {
				if (zip.getEntry("lib/" + candidate + "/" + LIBRARY) != null) {
					abi = candidate;
					break;
				}
			}
			if (abi == null) {
				throw new NoAbiException();
			}
			File dir = new File(destRoot, "v" + VERSION + "-" + sha256(zipFile).substring(0, 16) + "-" + abi);
			File dex = new File(dir, DEX);
			File libDir = new File(dir, "lib");
			if (dex.isFile() && new File(libDir, LIBRARY).isFile()) {
				return new Installed(dex, libDir);
			}
			deleteRecursive(destRoot); // aberturas antigas (outro zip ou outra versão)
			File tmp = new File(destRoot, dir.getName() + ".tmp");
			File tmpLib = new File(tmp, "lib");
			if (!tmpLib.mkdirs()) {
				throw new IOException("Não consegui criar " + tmpLib);
			}
			copy(zip, zip.getEntry(DEX), new File(tmp, DEX));
			copy(zip, zip.getEntry("lib/" + abi + "/" + LIBRARY), new File(tmpLib, LIBRARY));
			// O Android 14+ recusa dex que o app pode alterar.
			if (!new File(tmp, DEX).setReadOnly() || !tmp.renameTo(dir)) {
				throw new IOException("Não consegui preparar " + dir);
			}
			return new Installed(dex, libDir);
		}
	}

	private static void copy(ZipFile zip, ZipEntry entry, File target) throws IOException {
		try (InputStream in = zip.getInputStream(entry)) {
			copyStream(in, target);
		}
	}

	private static void copyFile(File source, File target) throws IOException {
		try (InputStream in = new java.io.FileInputStream(source)) {
			copyStream(in, target);
		}
	}

	private static void copyStream(InputStream in, File target) throws IOException {
		try (OutputStream out = new FileOutputStream(target)) {
			byte[] buffer = new byte[64 * 1024];
			int n;
			while ((n = in.read(buffer)) > 0) {
				out.write(buffer, 0, n);
			}
		}
	}

	private static byte[] readAll(InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		byte[] buffer = new byte[16 * 1024];
		int n;
		while ((n = in.read(buffer)) > 0) {
			out.write(buffer, 0, n);
		}
		return out.toByteArray();
	}

	static boolean contains(byte[] data, byte[] pattern) {
		outer:
		for (int i = 0; i <= data.length - pattern.length; i++) {
			for (int j = 0; j < pattern.length; j++) {
				if (data[i + j] != pattern[j]) {
					continue outer;
				}
			}
			return true;
		}
		return false;
	}

	private static String sha256(File file) throws IOException {
		try (InputStream in = new java.io.FileInputStream(file)) {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buffer = new byte[64 * 1024];
			int n;
			while ((n = in.read(buffer)) > 0) {
				digest.update(buffer, 0, n);
			}
			StringBuilder hex = new StringBuilder();
			for (byte b : digest.digest()) {
				hex.append(String.format("%02x", b));
			}
			return hex.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IOException(e);
		}
	}

	private static void deleteRecursive(File file) {
		File[] children = file.listFiles();
		if (children != null) {
			for (File child : children) {
				deleteRecursive(child);
			}
		}
		//noinspection ResultOfMethodCallIgnored
		file.setWritable(true);
		//noinspection ResultOfMethodCallIgnored
		file.delete();
	}
}
