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

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * Cartridge (spec 0014): o código EPL-1.0 da Nokia (3D M3G e sequências de tons do Symbian) não combina
 * com a GPL do app e nunca pode entrar nos módulos do motor. O 3D vai à parte, como uma BIOS.
 */
public class SemCodigoEplTest {
	private static final List<String> PROIBIDOS = List.of(
			"Eclipse Public License",
			"epl-v10",
			"Nokia Corporation");

	@Test
	public void nenhumArquivoDoMotorTemLicencaEpl() throws IOException {
		Path modulo = Paths.get("").toAbsolutePath();
		List<Path> pastas = List.of(
				modulo.resolve("src"),
				modulo.resolveSibling("cartridge-j2me-dexlib").resolve("src"));
		for (Path pasta : pastas) {
			assertTrue("pasta não encontrada: " + pasta, Files.isDirectory(pasta));
		}
		List<String> achados = pastas.stream()
				.flatMap(SemCodigoEplTest::arquivos)
				.filter(arquivo -> !arquivo.endsWith("SemCodigoEplTest.java"))
				.filter(SemCodigoEplTest::temTextoProibido)
				.map(Path::toString)
				.collect(Collectors.toList());
		assertEquals("Arquivos com código EPL da Nokia", List.of(), achados);
	}

	@Test
	public void pacotesDaNokiaNaoExistem() {
		Path modulo = Paths.get("").toAbsolutePath();
		assertTrue(Files.notExists(modulo.resolve("src/main/java/javax/microedition/m3g")));
		assertTrue(Files.notExists(modulo.resolve("src/main/java/javax/microedition/media/tone")));
	}

	private static Stream<Path> arquivos(Path pasta) {
		try {
			return Files.walk(pasta).filter(Files::isRegularFile).collect(Collectors.toList()).stream();
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}

	private static boolean temTextoProibido(Path arquivo) {
		try {
			String texto = new String(Files.readAllBytes(arquivo), StandardCharsets.ISO_8859_1);
			return PROIBIDOS.stream().anyMatch(texto::contains);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}
