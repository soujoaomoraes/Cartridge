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

import android.util.Log;

import com.android.dx.command.dexer.Main;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.jar.JarFile;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.util.FileUtils;
import ru.playsoftware.j2meloader.util.IOUtils;
import ru.playsoftware.j2meloader.util.ZipUtils;
import ru.woesss.j2me.jar.Descriptor;

/**
 * Cartridge (spec 0014): prepara um .jar para o motor do J2ME Loader, como o AppInstaller dele faz,
 * mas sem a lista de jogos, sem rede e sem .jad. O resultado fica em files/java/converted/&lt;chave&gt;:
 * converted.dex, res.jar, o manifesto (converted.dex.conf) e o ícone, se houver. Os saves do jogo
 * (files/java/data/&lt;chave&gt;) e a configuração (files/java/configs/&lt;chave&gt;) não são tocados.
 * Converter de novo só acontece quando o .jar muda (SHA-256 guardado em cartridge-source.sha256).
 */
public final class JavaGameInstaller {
	private static final String TAG = "JavaGameInstaller";
	static final String SOURCE_HASH_FILE = "cartridge-source.sha256";

	private JavaGameInstaller() {
	}

	/** Pasta do jogo convertido para a chave dada (pode ainda não existir). */
	public static File appDir(String key) {
		return new File(Config.getAppDir(), checkKey(key));
	}

	/** True se o jogo já está convertido a partir deste mesmo .jar. */
	public static boolean isInstalled(File jar, String key) throws IOException {
		File dir = appDir(key);
		File hashFile = new File(dir, SOURCE_HASH_FILE);
		if (!new File(dir, Config.MIDLET_DEX_FILE).isFile() || !hashFile.isFile()) {
			return false;
		}
		String saved = new String(FileUtils.getBytes(hashFile), StandardCharsets.UTF_8).trim();
		return saved.equals(sha256(jar));
	}

	/**
	 * Converte o .jar (se ainda não estiver convertido) e devolve a pasta do jogo.
	 * Lança IOException se o arquivo não for um jogo Java válido.
	 */
	public static File install(File jar, String key) throws IOException {
		File target = appDir(key);
		String hash = sha256(jar);
		if (isInstalled(jar, key)) {
			return target;
		}
		File appsDir = target.getParentFile();
		if (appsDir == null || (!appsDir.isDirectory() && !appsDir.mkdirs())) {
			throw new IOException("Não consegui criar " + appsDir);
		}
		File tmp = new File(appsDir, "." + key + ".tmp");
		FileUtils.deleteDirectory(tmp);
		if (!tmp.mkdirs()) {
			throw new IOException("Não consegui criar " + tmp);
		}
		try {
			Descriptor manifest = readManifest(jar);
			try {
				Main.main(new String[]{"--no-optimize", "--core-library",
						"--output=" + tmp + Config.MIDLET_DEX_FILE, jar.getAbsolutePath()});
			} catch (Throwable e) {
				throw new IOException("Não consegui converter o jogo", e);
			}
			if (!new File(tmp, Config.MIDLET_DEX_FILE).isFile()) {
				throw new IOException("A conversão não gerou " + Config.MIDLET_DEX_FILE);
			}
			File resJar = new File(tmp, Config.MIDLET_RES_FILE);
			FileUtils.copyFileUsingChannel(jar, resJar);
			extractIcon(manifest, resJar, new File(tmp, Config.MIDLET_ICON_FILE));
			manifest.writeTo(new File(tmp, Config.MIDLET_MANIFEST_FILE));
			java.nio.file.Files.write(new File(tmp, SOURCE_HASH_FILE).toPath(), hash.getBytes(StandardCharsets.UTF_8));
			FileUtils.deleteDirectory(target);
			if (!tmp.renameTo(target)) {
				throw new IOException("Não consegui mover " + tmp + " para " + target);
			}
			return target;
		} finally {
			FileUtils.deleteDirectory(tmp);
		}
	}

	/** Lê o META-INF/MANIFEST.MF do .jar. */
	public static Descriptor readManifest(File jar) throws IOException {
		try (ZipFile zip = new ZipFile(jar)) {
			ZipEntry entry = zip.getEntry(JarFile.MANIFEST_NAME);
			if (entry == null) {
				throw new IOException("O .jar não tem " + JarFile.MANIFEST_NAME);
			}
			try (InputStream is = zip.getInputStream(entry)) {
				return new Descriptor(new String(IOUtils.toByteArray(is)), false);
			}
		}
	}

	private static void extractIcon(Descriptor manifest, File resJar, File iconFile) {
		try {
			String icon = manifest.getIcon();
			if (icon != null) {
				ZipUtils.unzipEntry(resJar, icon, iconFile);
			}
		} catch (Exception e) {
			Log.w(TAG, "Jogo sem ícone utilizável", e);
			//noinspection ResultOfMethodCallIgnored
			iconFile.delete();
		}
	}

	static String checkKey(String key) {
		if (key == null || !key.matches("[A-Za-z0-9_-]{1,64}")) {
			throw new IllegalArgumentException("Chave de jogo inválida: " + key);
		}
		return key;
	}

	static String sha256(File file) throws IOException {
		try (InputStream in = new FileInputStream(file)) {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buffer = new byte[64 * 1024];
			int read;
			while ((read = in.read(buffer)) != -1) {
				digest.update(buffer, 0, read);
			}
			StringBuilder hex = new StringBuilder();
			for (byte b : digest.digest()) {
				hex.append(String.format("%02x", b));
			}
			return hex.toString();
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}
}
