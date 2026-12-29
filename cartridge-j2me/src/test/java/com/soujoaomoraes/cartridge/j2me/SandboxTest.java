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

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import javax.microedition.io.ConnectionNotFoundException;
import javax.microedition.media.MediaException;

import org.junit.Test;

public class SandboxTest {
	@Test
	public void arquivosERecursosDoJogoAbrem() {
		assertTrue(Sandbox.isConnectionAllowed("file:///c:/save.dat"));
		assertTrue(Sandbox.isConnectionAllowed("resource:/level1.bin"));
		assertTrue(Sandbox.isConnectionAllowed("FILE:///x"));
	}

	@Test
	public void redeSmsEBluetoothNaoAbrem() {
		for (String name : new String[] {
				"http://example.com", "https://example.com", "socket://1.2.3.4:80", "ssl://x:443",
				"datagram://:5000", "sms://+5511999999999", "btspp://0123456789AB:1", "comm:COM0",
				"", ":x", "semesquema", null}) {
			assertFalse(String.valueOf(name), Sandbox.isConnectionAllowed(name));
		}
	}

	@Test(expected = ConnectionNotFoundException.class)
	public void checkConnectionRecusaHttp() throws Exception {
		Sandbox.checkConnection("http://example.com");
	}

	@Test(expected = MediaException.class)
	public void capturaDeAudioERecusada() throws Exception {
		Sandbox.checkPlayerLocator("capture://audio");
	}

	@Test
	public void outrosPlayersPassam() throws Exception {
		Sandbox.checkPlayerLocator("device://tone");
		Sandbox.checkPlayerLocator(null);
	}
}
