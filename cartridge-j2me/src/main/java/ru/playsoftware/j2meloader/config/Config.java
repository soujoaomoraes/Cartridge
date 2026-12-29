/*
 * Copyright 2018-2019 Nikita Shakarun
 * Copyright 2020-2023 Yury Kharchenko
 * Copyright 2022 Arman Jussupgaliyev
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

package ru.playsoftware.j2meloader.config;

import static ru.playsoftware.j2meloader.util.Constants.ACTION_EDIT;
import static ru.playsoftware.j2meloader.util.Constants.KEY_MIDLET_NAME;
import static ru.playsoftware.j2meloader.util.Constants.PREF_EMULATOR_DIR;

import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Environment;

import androidx.annotation.Keep;
import androidx.preference.PreferenceManager;

import java.io.File;
import java.util.Collections;
import java.util.Map;

import com.soujoaomoraes.cartridge.j2me.ScreenSize;
import ru.woesss.j2me.jar.Descriptor;

import javax.microedition.shell.MicroActivity;
import javax.microedition.util.ContextHolder;

import ru.playsoftware.j2meloader.BuildConfig;
import ru.playsoftware.j2meloader.R;

import static ru.playsoftware.j2meloader.util.Constants.*;

import ru.playsoftware.j2meloader.util.FileUtils;

public class Config {
	public static final String DEX_OPT_CACHE_DIR = "dex_opt";
	public static final String FS_DIR = "/fs/";
	public static final String MIDLET_CONFIG_FILE = "/config.json";
	public static final String MIDLET_CONFIGS_DIR = "/configs/";
	public static final String MIDLET_DATA_DIR = "/data/";
	public static final String MIDLET_DEX_FILE = "/converted.dex";
	public static final String MIDLET_ICON_FILE = "/icon.png";
	public static final String MIDLET_KEY_LAYOUT_FILE = "/VirtualKeyboardLayout";
	public static final String MIDLET_MANIFEST_FILE = MIDLET_DEX_FILE + ".conf";
	public static final String MIDLET_RES_DIR = "/res";
	public static final String MIDLET_RES_FILE = "/res.jar";
	public static final String SCREENSHOTS_DIR;
	public static final String SHADERS_DIR = "/shaders/";
	public static final String SOUNDBANKS_DIR = "/soundbanks/";
	public static final String APPS_DB_NAME = "/J2ME-apps.db";

	private static String emulatorDir;
	private static String dataDir;
	private static String configsDir;
	private static String profilesDir;
	private static String appDir;

	@Keep
	private static final SharedPreferences.OnSharedPreferenceChangeListener sPrefListener =
			(sharedPreferences, key) -> {
				if (PREF_EMULATOR_DIR.equals(key)) {
					initDirs(sharedPreferences.getString(key, emulatorDir));
				}
			};

	static {
		Context context = ContextHolder.getAppContext();
		String appName = "J2ME-Loader";
		if (!BuildConfig.FULL_EMULATOR) {
			appName = context.getString(R.string.app_name);
		}
		SCREENSHOTS_DIR = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
				+ "/" + appName;
		SharedPreferences preferences = PreferenceManager.getDefaultSharedPreferences(context);
		// Cartridge: tudo dos jogos Java (convertidos, saves, configurações) fica na pasta privada files/java,
		// em qualquer versão do Android, sem pedir acesso ao armazenamento (spec 0014).
		String path = new java.io.File(context.getFilesDir(), "java").getPath();
		initDirs(path);
		preferences.registerOnSharedPreferenceChangeListener(sPrefListener);
	}

	public static String getEmulatorDir() {
		return emulatorDir;
	}

	public static String getDataDir() {
		return dataDir;
	}

	public static String getConfigsDir() {
		return configsDir;
	}

	public static String getProfilesDir() {
		return profilesDir;
	}

	public static String getAppDir() {
		return appDir;
	}

	public static String getShadersDir() {
		return emulatorDir + SHADERS_DIR;
	}

	public static String getSoundbanksDir() {
		return emulatorDir + SOUNDBANKS_DIR;
	}

	public static String getFsInternalDir() {
		return emulatorDir + FS_DIR + "c/";
	}

	public static String getFsExternalDir() {
		// Cartridge: o "cartão de memória" do jogo também fica em files/java, nunca no armazenamento do aparelho.
		return emulatorDir + FS_DIR + "e/";
	}

	public static boolean startApp(Context context, String name, String path, boolean showSettings) {
		return startApp(context, name, path, showSettings, null);
	}

	public static boolean startApp(Context context, String name, String path, boolean showSettings, String arguments) {
		File appDir = new File(path);
		String workDir = appDir.getParentFile().getParent();
		File file = new File(workDir + Config.MIDLET_CONFIGS_DIR + appDir.getName());
		// Cartridge: sem a tela de configurações do J2ME Loader. Se o jogo ainda não tem configuração,
		// cria a padrão; a que já existe (tamanho de tela escolhido etc.) nunca é apagada.
		// Devolve false se não abriu o jogo.
		if (!new File(file, MIDLET_CONFIG_FILE).exists()) {
			//noinspection ResultOfMethodCallIgnored
			file.mkdirs();
			ProfileModel params = new ProfileModel(file);
			params.showKeyboard = false; // Cartridge: o controle de toque é o do Cartridge (A + "123")
			params.screenBackgroundColor = 0x000000; // Cartridge: fundo preto, como nos outros consoles
			// Cartridge: tamanho de tela do manifesto do jogo (senão 240x320); o menu ☰ troca depois.
			int[] size = ScreenSize.forGame(readManifest(appDir));
			params.screenWidth = size[0];
			params.screenHeight = size[1];
			if (!ProfilesManager.saveConfig(params)) {
				Log.e("Config", "Cartridge: não consegui criar a configuração em " + file);
				return false;
			}
		}
		{
			Intent intent = new Intent(Intent.ACTION_DEFAULT, Uri.parse(path),
					context, MicroActivity.class);
			intent.putExtra(KEY_MIDLET_NAME, name);
			intent.putExtra(KEY_START_ARGUMENTS, arguments);
			context.startActivity(intent);
		}
		return true;
	}

	// Cartridge: atributos do manifesto do jogo já convertido; vazio se não der para ler.
	public static Map<String, String> readManifest(File appDir) {
		try {
			return new Descriptor(new File(appDir, MIDLET_MANIFEST_FILE), false).getAttrs();
		} catch (Exception e) {
			Log.w("Config", "Cartridge: não li o manifesto de " + appDir, e);
			return Collections.emptyMap();
		}
	}

	private static void initDirs(String path) {
		emulatorDir = path;
		dataDir = emulatorDir + MIDLET_DATA_DIR;
		configsDir = emulatorDir + MIDLET_CONFIGS_DIR;
		profilesDir = emulatorDir + "/templates/";
		appDir = emulatorDir + "/converted/";
	}
}
