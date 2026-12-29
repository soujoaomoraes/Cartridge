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

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class M3gModuleTest {
	@Rule
	public TemporaryFolder tmp = new TemporaryFolder();

	private File zip(String name, String... entries) throws IOException {
		File file = tmp.newFile(name);
		try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(file))) {
			for (int i = 0; i < entries.length; i += 2) {
				out.putNextEntry(new ZipEntry(entries[i]));
				out.write(entries[i + 1].getBytes(StandardCharsets.ISO_8859_1));
				out.closeEntry();
			}
		}
		return file;
	}

	private File module(String version) throws IOException {
		return zip("cartridge-m3g.zip",
				"versao.txt", version + "\n",
				"m3g.dex", "dex",
				"lib/arm64-v8a/libjavam3g.so", "arm",
				"lib/x86_64/libjavam3g.so", "x86",
				"LICENSE", "EPL");
	}

	@Test
	public void jogoQueChamaO3dDaNokia() throws IOException {
		File jar = zip("a.jar",
				"META-INF/MANIFEST.MF", "MIDlet-Name: A",
				"a.class", "\u00ca\u00fe\u00ba\u00be..Ljavax/microedition/m3g/Graphics3D;..");
		assertTrue(M3gModule.usesM3g(jar));
	}

	@Test
	public void jogo2dNaoPedeO3d() throws IOException {
		File jar = zip("b.jar",
				"a.class", "..javax/microedition/lcdui/Canvas..",
				"m3g/leia.txt", "javax/microedition/m3g/ fora de uma classe não conta");
		assertFalse(M3gModule.usesM3g(jar));
	}

	@Test
	public void instalaOAbiDoAparelho() throws IOException {
		File root = tmp.newFolder("m3g");
		M3gModule.Installed installed = M3gModule.install(module("1"), root, new String[]{"x86_64", "x86", "arm64-v8a"});
		assertEquals("dex", new String(Files.readAllBytes(installed.dex.toPath()), StandardCharsets.ISO_8859_1));
		assertFalse("o Android 14+ exige dex só de leitura", installed.dex.canWrite());
		assertArrayEquals("x86".getBytes(StandardCharsets.ISO_8859_1),
				Files.readAllBytes(new File(installed.libDir, "libjavam3g.so").toPath()));
	}

	@Test
	public void segundaVezUsaOQueJaFoiInstalado() throws IOException {
		File root = tmp.newFolder("m3g");
		File zip = module("1");
		M3gModule.Installed first = M3gModule.install(zip, root, new String[]{"arm64-v8a"});
		long modified = first.dex.lastModified();
		M3gModule.Installed second = M3gModule.install(zip, root, new String[]{"arm64-v8a"});
		assertEquals(first.dex, second.dex);
		assertEquals(modified, second.dex.lastModified());
	}

	@Test
	public void versaoErradaPedeOZipNovo() throws IOException {
		try {
			M3gModule.install(module("2"), tmp.newFolder("m3g"), new String[]{"arm64-v8a"});
			fail();
		} catch (M3gModule.WrongVersionException e) {
			assertEquals("2", e.found);
		}
	}

	@Test
	public void semOAbiDoAparelhoFalha() throws IOException {
		try {
			M3gModule.install(module("1"), tmp.newFolder("m3g"), new String[]{"armeabi-v7a"});
			fail();
		} catch (M3gModule.NoAbiException expected) {
			// sem o ABI do aparelho no zip
		}
	}

	@Test
	public void abiDoProcessoPelaPastaDeBibliotecas() {
		assertEquals("arm64-v8a", M3gModule.abiOf("/data/app/~~x/com.a-1/lib/arm64"));
		assertEquals("x86_64", M3gModule.abiOf("/data/app/com.a-1/lib/x86_64/"));
		assertEquals("armeabi-v7a", M3gModule.abiOf("/data/app/com.a-1/lib/arm"));
		assertEquals("x86", M3gModule.abiOf("/data/app/com.a-1/lib/x86"));
		assertEquals(null, M3gModule.abiOf("/data/app/com.a-1/lib"));
		assertEquals(null, M3gModule.abiOf(null));
	}

	@Test
	public void linkDaMensagemParaAntesDaPontuacao() {
		String url = M3gModule.DOWNLOAD_URL;
		for (String text : new String[]{
				"Baixe o mais novo em " + url + ", troque o da pasta bios.",
				"Baixe em " + url + " e ponha.",
				"Veja " + url + "."}) {
			java.util.regex.Matcher m = M3gModule.LINK.matcher(text);
			assertTrue(text, m.find());
			assertEquals(text, url, m.group());
			assertFalse(text, m.find());
		}
	}

	@Test
	public void zipTrocadoDepoisNaoMexeNoQueFoiAberto() throws IOException {
		File root = tmp.newFolder("m3g");
		File zip = module("1");
		M3gModule.Installed installed = M3gModule.install(zip, root, new String[]{"x86_64"});
		assertTrue("a cópia temporária do zip é apagada", new File(root.getParentFile(), root.getName() + ".zip.tmp").exists() == false);
		assertTrue(installed.dex.getParentFile().getName().startsWith("v1-"));
	}

	@Test
	public void zipQualquerNaoEOModulo() throws IOException {
		try {
			M3gModule.install(zip("cartridge-m3g.zip", "leia.txt", "oi"), tmp.newFolder("m3g"), new String[]{"arm64-v8a"});
			fail();
		} catch (M3gModule.WrongVersionException e) {
			assertEquals("", e.found);
		}
	}
}
