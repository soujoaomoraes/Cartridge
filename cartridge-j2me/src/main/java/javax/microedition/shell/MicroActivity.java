/*
 * Copyright 2015-2016 Nickolay Savchenko
 * Copyright 2017-2021 Nikita Shakarun
 * Copyright 2019-2023 Yury Kharchenko
 * Copyright 2022-2024 Arman Jussupgaliyev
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

package javax.microedition.shell;

import static ru.playsoftware.j2meloader.util.Constants.*;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Rect;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.IBinder;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.method.DigitsKeyListener;
import android.util.TypedValue;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.SystemBarStyle;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.AppCompatCheckBox;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.preference.PreferenceManager;

import org.acra.ACRA;
import org.acra.ErrorReporter;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Objects;

import javax.microedition.lcdui.Alert;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Form;
import javax.microedition.lcdui.Screen;
import javax.microedition.lcdui.ViewHandler;
import javax.microedition.lcdui.event.SimpleEvent;
import javax.microedition.lcdui.keyboard.VirtualKeyboard;
import javax.microedition.location.LocationProviderImpl;
import javax.microedition.util.ContextHolder;

import com.soujoaomoraes.cartridge.j2me.ScreenKeys;
import com.soujoaomoraes.cartridge.j2me.ScreenUsage;

import io.reactivex.SingleObserver;
import io.reactivex.disposables.Disposable;
import ru.playsoftware.j2meloader.BuildConfig;
import ru.playsoftware.j2meloader.R;
import ru.playsoftware.j2meloader.config.Config;
import ru.playsoftware.j2meloader.databinding.ActivityMicroBinding;
import ru.playsoftware.j2meloader.util.Constants;
import ru.playsoftware.j2meloader.util.LogUtils;

public class MicroActivity extends AppCompatActivity {
	// Cartridge: públicas para o menu ☰ do Cartridge ("Girar a tela").
	public static final int ORIENTATION_DEFAULT = 0;
	public static final int ORIENTATION_AUTO = 1;
	public static final int ORIENTATION_PORTRAIT = 2;
	public static final int ORIENTATION_LANDSCAPE = 3;

	private Displayable current;
	private boolean visible;
	private boolean pauseSuppressed;
	private boolean pauseDisabled;
	private boolean actionBarEnabled;
	private boolean statusBarEnabled;
	private boolean cutoutsEnabled;
	private MicroLoader microLoader;
	private String appName;
	private InputMethodManager inputMethodManager;
	private boolean imeVisible;
	private int statusBarInset;
	private int toolbarHeight;
	private int menuKey;
	private String appPath;
	// Cartridge: menu ☰ do app (no lugar do menu do motor) e espaço do controle de toque.
	private Runnable cartridgeMenu;
	private boolean menuPaused; // o jogo só volta quando o menu ☰ fecha, mesmo depois de sair e voltar ao app
	private final Rect controlsArea = new Rect();

	public ActivityMicroBinding binding;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		SharedPreferences sp = PreferenceManager.getDefaultSharedPreferences(getApplicationContext());
		if (sp.getBoolean(PREF_BLACK_BACKGROUND, false)) {
			getTheme().applyStyle(R.style.ThemeOverlay_App_Dark, true);
		}
		lockNightMode();

		super.onCreate(savedInstanceState);
		ContextHolder.setCurrentActivity(this);

		binding = ActivityMicroBinding.inflate(getLayoutInflater());
		View view = binding.getRoot();
		setContentView(view);
		setSupportActionBar(binding.toolbar);

		actionBarEnabled = sp.getBoolean(PREF_TOOLBAR, false);
		statusBarEnabled = sp.getBoolean(PREF_STATUSBAR, false);
		cutoutsEnabled = sp.getBoolean(PREF_ADD_CUTOUT_AREA, false) &&
				Build.VERSION.SDK_INT >= Build.VERSION_CODES.P;
		setupInsets();
		if (sp.getBoolean(PREF_KEEP_SCREEN, false)) {
			getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
		}
		ContextHolder.setVibration(sp.getBoolean(PREF_VIBRATION, true));
		Canvas.setScreenshotRawMode(sp.getBoolean(PREF_SCREENSHOT_SWITCH, false));
		Intent intent = getIntent();
		if (BuildConfig.FULL_EMULATOR) {
			appName = intent.getStringExtra(KEY_MIDLET_NAME);
			Uri data = intent.getData();
			if (data == null) {
				showErrorDialog("Invalid intent: app path is null");
				return;
			}
			appPath = data.toString();
		} else {
			appName = getTitle().toString();
			appPath = getApplicationInfo().dataDir + "/files/converted/midlet";
			File dir = new File(appPath);
			if (!dir.exists() && !dir.mkdirs()) {
				throw new RuntimeException("Can't access file system");
			}
		}
		String arguments = intent.getStringExtra(KEY_START_ARGUMENTS);
		if (arguments != null) {
			MidletSystem.setProperty("com.nokia.mid.cmdline", arguments);
			String[] arr = arguments.split(";");
			for (String s: arr) {
				if (s.length() == 0) {
					continue;
				}
				if (s.contains("=")) {
					int i = s.indexOf('=');
					String k = s.substring(0, i);
					String v = s.substring(i + 1);
					MidletSystem.setProperty(k, v);
				} else {
					MidletSystem.setProperty(s, "");
				}
			}
		}
		MidletSystem.setProperty("com.nokia.mid.cmdline.instance", "1");
		microLoader = new MicroLoader(this, appPath);
		if (!microLoader.init()) {
			// Cartridge: sem a tela de configurações do J2ME Loader. Configuração ilegível: apaga e fecha
			// (a próxima abertura cria a padrão). Reabrir aqui virava um laço sem fim.
			File config = new File(Config.getConfigsDir(), new File(appPath).getName() + Config.MIDLET_CONFIG_FILE);
			android.util.Log.e("MicroActivity", "Cartridge: configuração ilegível, apagada: " + config + " " + config.delete());
			finish();
			android.os.Process.killProcess(android.os.Process.myPid());
			return;
		}
		microLoader.applyConfiguration();
		VirtualKeyboard vk = ContextHolder.getVk();
		int orientation = microLoader.getOrientation();
		if (vk != null) {
			vk.setView(binding.overlayView);
			binding.overlayView.addLayer(vk);
			if (vk.isPhone()) {
				orientation = ORIENTATION_PORTRAIT;
			}
		}
		setOrientation(orientation);
		pauseDisabled = microLoader.isPauseDisabled();
		menuKey = microLoader.getMenuKeyCode();
		inputMethodManager = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);

		try {
			loadMIDlet();
		} catch (Exception e) {
			e.printStackTrace();
			showErrorDialog(e.toString());
		}
	}

	public void lockNightMode() {
		int current = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
		if (current == Configuration.UI_MODE_NIGHT_YES) {
			AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
		} else {
			AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
		}
	}

	@Override
	public void onResume() {
		super.onResume();
		visible = true;
		if (!pauseSuppressed && !menuPaused) { // Cartridge: com o menu ☰ aberto, o jogo segue pausado
			MidletThread.resumeApp();
		}
	}

	@Override
	public void onPause() {
		hideSoftInput();
		if (!pauseSuppressed && !pauseDisabled) {
			visible = false;
			MidletThread.pauseApp();
		}
		super.onPause();
	}

	private void hideSoftInput() {
		if (inputMethodManager != null) {
			IBinder windowToken = binding.displayableContainer.getWindowToken();
			inputMethodManager.hideSoftInputFromWindow(windowToken, 0);
		}
	}

	@Override
	public void onWindowFocusChanged(boolean hasFocus) {
		super.onWindowFocusChanged(hasFocus);
		// Cartridge: as barras do sistema ficam escondidas também nas telas nativas.
		if (hasFocus && current != null) {
			hideSystemUI();
		}
	}

	@SuppressLint("SourceLockedOrientationActivity")
	private void setOrientation(int orientation) {
		switch (orientation) {
			case ORIENTATION_AUTO:
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR);
				break;
			case ORIENTATION_PORTRAIT:
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
				break;
			case ORIENTATION_LANDSCAPE:
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
				break;
			case ORIENTATION_DEFAULT:
			default:
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
				break;
		}
	}

	private void loadMIDlet() throws Exception {
		LinkedHashMap<String, String> midlets = microLoader.loadMIDletList();
		int size = midlets.size();
		String[] midletsNameArray = midlets.values().toArray(new String[0]);
		String[] midletsClassArray = midlets.keySet().toArray(new String[0]);
		if (size == 0) {
			throw new Exception("No MIDlets found");
		} else if (size == 1) {
			MidletThread.create(microLoader, midletsClassArray[0]);
		} else {
			showMidletDialog(midletsNameArray, midletsClassArray);
		}
	}

	private void showMidletDialog(String[] names, final String[] classes) {
		AlertDialog.Builder builder = new AlertDialog.Builder(this)
				.setTitle(R.string.select_dialog_title)
				.setItems(names, (d, n) -> {
					String clazz = classes[n];
					ErrorReporter errorReporter = ACRA.getErrorReporter();
					String report = errorReporter.getCustomData(Constants.KEY_APPCENTER_ATTACHMENT);
					StringBuilder sb = new StringBuilder();
					if (report != null) {
						sb.append(report).append("\n");
					}
					sb.append("Begin app: ").append(names[n]).append(", ").append(clazz);
					errorReporter.putCustomData(Constants.KEY_APPCENTER_ATTACHMENT, sb.toString());
					MidletThread.create(microLoader, clazz);
					MidletThread.resumeApp();
				})
				.setOnCancelListener(d -> {
					d.dismiss();
					MidletThread.notifyDestroyed();
				});
		builder.show();
	}

	void showErrorDialog(String message) {
		AlertDialog.Builder builder = new AlertDialog.Builder(this)
				.setIcon(android.R.drawable.ic_dialog_alert)
				.setTitle(R.string.error)
				.setMessage(message)
				.setPositiveButton(android.R.string.ok, (d, w) -> MidletThread.notifyDestroyed());
		builder.setOnCancelListener(dialogInterface -> MidletThread.notifyDestroyed());
		builder.show();
	}

	private int getToolBarHeight() {
		int[] attrs = new int[]{androidx.appcompat.R.attr.actionBarSize};
		TypedArray ta = obtainStyledAttributes(attrs);
		int toolBarHeight = ta.getDimensionPixelSize(0, -1);
		ta.recycle();
		return toolBarHeight;
	}

	private void setupInsets() {
		EdgeToEdge.enable(
				this,
				SystemBarStyle.dark(ContextCompat.getColor(this, R.color.primary)),
				SystemBarStyle.dark(Color.BLACK)
		);

		ViewCompat.setOnApplyWindowInsetsListener(binding.midletFrame, (v, windowInsets) -> {
			int typeMask = WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime();
			if (!cutoutsEnabled) {
				typeMask |= WindowInsetsCompat.Type.displayCutout();
			}
			Insets insets = windowInsets.getInsets(typeMask);
			statusBarInset = insets.top;

			ViewGroup.LayoutParams params = binding.statusbarView.getLayoutParams();
			params.height = insets.top;
			binding.statusbarView.setLayoutParams(params);

			v.setPadding(insets.left, 0, insets.right, insets.bottom);
			updateOverlayLocation();
			return WindowInsetsCompat.CONSUMED;
		});

		// On API < 30 the IME insets are not dispatched
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
			getWindow().getDecorView().getViewTreeObserver().addOnGlobalLayoutListener(() -> {
				WindowInsetsCompat rootInsets = ViewCompat.getRootWindowInsets(binding.midletFrame);
				boolean visible = rootInsets != null
						&& rootInsets.isVisible(WindowInsetsCompat.Type.ime());
				if (visible == imeVisible) {
					return;
				}
				imeVisible = visible;
				if (current instanceof Canvas) {
					if (visible) {
						showSystemUI();
					} else {
						hideSystemUI();
					}
				} else { ViewCompat.requestApplyInsets(binding.midletFrame); }
			});
		}
	}

	private void updateOverlayLocation() {
		binding.overlayView.setLocation(0, statusBarInset + toolbarHeight);
	}

	private WindowInsetsControllerCompat getWindowInsetsController() {
		Window window = getWindow();
		return WindowCompat.getInsetsController(window, window.getDecorView());
	}

	private void hideSystemUI() {
		int typeMask = WindowInsetsCompat.Type.navigationBars();
		if (!statusBarEnabled) {
			typeMask |= WindowInsetsCompat.Type.statusBars();
		}

		WindowInsetsControllerCompat windowInsetsController = getWindowInsetsController();
		windowInsetsController.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
		windowInsetsController.hide(typeMask);
		// For API < 30
		ViewCompat.requestApplyInsets(binding.midletFrame);
	}

	private void showSystemUI() {
		WindowInsetsControllerCompat windowInsetsController = getWindowInsetsController();
		windowInsetsController.show(WindowInsetsCompat.Type.systemBars());
		// For API < 30
		ViewCompat.requestApplyInsets(binding.midletFrame);
	}

	public void setCurrent(Displayable displayable) {
		ViewHandler.postEvent(new SetCurrentEvent(current, displayable));
		current = displayable;
	}

	public Displayable getCurrent() {
		return current;
	}

	public boolean isVisible() {
		return visible;
	}

	public void setPauseSuppressed(boolean pauseSuppressed) {
		this.pauseSuppressed = pauseSuppressed;
	}

	public void showExitConfirmation() {
		AlertDialog.Builder alertBuilder = new AlertDialog.Builder(this);
		alertBuilder.setTitle(R.string.CONFIRMATION_REQUIRED)
				.setMessage(R.string.FORCE_CLOSE_CONFIRMATION)
				.setPositiveButton(android.R.string.ok, (d, w) -> {
					hideSoftInput();
					MidletThread.destroyApp();
				})
				// Cartridge: sem o botão "Configurações" (a tela do J2ME Loader não existe aqui).
				.setNegativeButton(android.R.string.cancel, null);
		alertBuilder.create().show();
	}

	// Cartridge: com o menu de comandos aberto, um toque fora do controle de toque fecha o menu
	// (como o Android faz) e um toque no controle segue para ele.
	@Override
	public boolean dispatchTouchEvent(MotionEvent event) {
		if (event.getActionMasked() == MotionEvent.ACTION_DOWN && current != null
				&& Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q
				&& !ScreenKeys.isOnTouchControls(getWindow().getDecorView(), event.getX(), event.getY())
				&& current.closeMenuIfShowing()) {
			return true;
		}
		return super.dispatchTouchEvent(event);
	}

	@Override
	public boolean dispatchKeyEvent(KeyEvent event) {
		// Cartridge: com o menu de comandos aberto, as teclas do controle vão para ele.
		if (current != null && current.dispatchMenuKey(event,
				ScreenKeys.action(event.getKeyCode(), false))) {
			return true;
		}
		// Cartridge: botão "2468": na tela de jogo, as setas viram 2, 4, 6 e 8 (as listas seguem com setas).
		// O soltar manda o mesmo código do apertar, mesmo que o modo mude no meio (DpadDigits).
		int digit = dpadDigits.map(event.getKeyCode(), event.getAction(), event.getRepeatCount(),
				dpadAsDigits && current instanceof Canvas);
		if (digit != event.getKeyCode()) {
			event = new KeyEvent(event.getDownTime(), event.getEventTime(), event.getAction(), digit,
					event.getRepeatCount(), event.getMetaState(), event.getDeviceId(), event.getScanCode(),
					event.getFlags(), event.getSource());
		}
		// Cartridge: nas telas nativas (listas, formulários), 5 confirma e as soft keys clicam a barra.
		if (current instanceof Screen) {
			Boolean handled = dispatchScreenKey((Screen) current, event);
			if (handled != null) {
				return handled;
			}
		}
		if (event.getKeyCode() == KeyEvent.KEYCODE_MENU)
			if (current instanceof Canvas && binding.displayableContainer.dispatchKeyEvent(event)) {
				return true;
			} else if (event.getAction() == KeyEvent.ACTION_DOWN) {
				if (event.getRepeatCount() == 0) {
					event.startTracking();
					return true;
				} else if (event.isLongPress()) {
					return onKeyLongPress(event.getKeyCode(), event);
				}
			} else if (event.getAction() == KeyEvent.ACTION_UP) {
				return onKeyUp(event.getKeyCode(), event);
			}
		return super.dispatchKeyEvent(event);
	}

	// Cartridge: devolve null quando a tecla segue o caminho normal.
	private Boolean dispatchScreenKey(Screen screen, KeyEvent event) {
		View focus = getCurrentFocus();
		boolean textEditor = focus != null && focus.onCheckIsTextEditor();
		int action = ScreenKeys.action(event.getKeyCode(), textEditor);
		boolean up = event.getAction() == KeyEvent.ACTION_UP;
		if (screen instanceof Alert) {
			if (action == ScreenKeys.CONFIRM || action == ScreenKeys.SOFT_LEFT || action == ScreenKeys.SOFT_RIGHT) {
				if (up && !event.isCanceled()) {
					((Alert) screen).clickDialogButton(action == ScreenKeys.SOFT_RIGHT);
				}
				return true;
			}
			return null;
		}
		switch (action) {
			case ScreenKeys.SOFT_LEFT:
			case ScreenKeys.SOFT_RIGHT:
				if (up && !event.isCanceled()) {
					screen.clickSoftKey(action == ScreenKeys.SOFT_LEFT);
				}
				return true;
			case ScreenKeys.CONFIRM:
				leaveTouchMode(focus, up);
				return super.dispatchKeyEvent(ScreenKeys.asConfirm(event));
			case ScreenKeys.MOVE:
				leaveTouchMode(focus, up);
				if (super.dispatchKeyEvent(event)) {
					return true;
				}
				// Ninguém usou a seta (ex.: formulário): move o foco, como o Android faz com as teclas
				// de verdade (as do controle de toque não passam por essa parte do Android).
				return !up && moveFocus(event.getKeyCode());
			default:
				return null;
		}
	}

	// Cada toque no controle põe a janela no modo de toque, em que a lista esconde o item escolhido;
	// a primeira tecla depois disso só o mostra de novo. Para a tecla do toque valer, a janela sai do
	// modo de toque e a seleção da lista volta antes de a tecla seguir.
	private void leaveTouchMode(View focus, boolean up) {
		if (up || !getWindow().getDecorView().isInTouchMode()) {
			return;
		}
		if (focus != null) {
			focus.requestFocusFromTouch();
		} else {
			binding.displayableContainer.requestFocusFromTouch();
		}
		View now = getCurrentFocus();
		if (now instanceof AbsListView) {
			AbsListView list = (AbsListView) now;
			if (list.getSelectedItemPosition() == AdapterView.INVALID_POSITION && list.getCount() > 0) {
				long time = SystemClock.uptimeMillis();
				list.dispatchKeyEvent(new KeyEvent(time, time, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER, 0));
				list.dispatchKeyEvent(new KeyEvent(time, time, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER, 0));
			}
		}
	}

	private boolean moveFocus(int keyCode) {
		int direction;
		switch (keyCode) {
			case KeyEvent.KEYCODE_DPAD_UP: direction = View.FOCUS_UP; break;
			case KeyEvent.KEYCODE_DPAD_DOWN: direction = View.FOCUS_DOWN; break;
			case KeyEvent.KEYCODE_DPAD_LEFT: direction = View.FOCUS_LEFT; break;
			case KeyEvent.KEYCODE_DPAD_RIGHT: direction = View.FOCUS_RIGHT; break;
			default: return false;
		}
		View focus = getCurrentFocus();
		View next = focus != null ? focus.focusSearch(direction) : null;
		return next != null && next != focus && next.requestFocus(direction);
	}

	@Override
	public void openOptionsMenu() {
		// Cartridge: o menu do motor não abre por cima do menu de comandos do jogo.
		if (current != null) {
			current.closeMenuIfShowing();
		}
		// Cartridge: o ☰ abre o menu do Cartridge, quando o app deu um.
		if (cartridgeMenu != null) {
			cartridgeMenu.run();
			return;
		}
		if (!actionBarEnabled && current instanceof Canvas) {
			showSystemUI();
		}
		super.openOptionsMenu();
	}

	@Override
	public boolean onKeyLongPress(int keyCode, KeyEvent event) {
		if (keyCode == menuKey || keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU) {
			showExitConfirmation();
			return true;
		}
		return super.onKeyLongPress(keyCode, event);
	}

	@Override
	public boolean onKeyDown(int keyCode, KeyEvent event) {
		if (keyCode == KeyEvent.KEYCODE_MENU) {
			return false;
		}
		return super.onKeyDown(keyCode, event);
	}

	@Override
	public boolean onKeyUp(int keyCode, KeyEvent event) {
		if ((keyCode == menuKey || keyCode == KeyEvent.KEYCODE_BACK || keyCode == KeyEvent.KEYCODE_MENU
				// Cartridge: no controle físico, Select e Guide abrem o menu (o B virou a tecla C).
				|| keyCode == KeyEvent.KEYCODE_BUTTON_SELECT || keyCode == KeyEvent.KEYCODE_BUTTON_MODE)
				&& (event.getFlags() & (KeyEvent.FLAG_LONG_PRESS | KeyEvent.FLAG_CANCELED)) == 0) {
			openOptionsMenu();
			return true;
		}
		return super.onKeyUp(keyCode, event);
	}

	@Override
	public void onBackPressed() {
		// Intentionally overridden by empty due to support for back-key remapping.
	}

	@Override
	public boolean onCreateOptionsMenu(Menu menu) {
		// Cartridge: com o menu do Cartridge, a barra de título não mostra o menu do motor.
		if (cartridgeMenu != null) {
			return false;
		}
		MenuInflater inflater = getMenuInflater();
		inflater.inflate(R.menu.midlet_displayable, menu);
		menu.findItem(R.id.action_lock_orientation).setVisible(true);
		if (actionBarEnabled) {
			menu.findItem(R.id.action_ime_keyboard).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
			menu.findItem(R.id.action_take_screenshot).setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
		}
		if (inputMethodManager == null) {
			menu.findItem(R.id.action_ime_keyboard).setVisible(false);
		}
		if (ContextHolder.getVk() == null) {
			menu.findItem(R.id.action_submenu_vk).setVisible(false);
		}
		return true;
	}

	@Override
	public boolean onPrepareOptionsMenu(Menu menu) {
		if (current instanceof Canvas) {
			menu.setGroupVisible(R.id.action_group_canvas, true);
			VirtualKeyboard vk = ContextHolder.getVk();
			if (vk != null) {
				boolean visible = vk.getLayoutEditMode() != VirtualKeyboard.LAYOUT_EOF;
				menu.findItem(R.id.action_layout_edit_finish).setVisible(visible);
			}
		} else {
			menu.setGroupVisible(R.id.action_group_canvas, false);
		}
		return true;
	}

	@Override
	public boolean onOptionsItemSelected(@NonNull MenuItem item) {
		int id = item.getItemId();
		if (id == R.id.action_exit_midlet) {
			showExitConfirmation();
		} else if (id == R.id.action_save_log) {
			saveLog();
		} else if (id == R.id.action_lock_orientation) {
			if (item.isChecked()) {
				VirtualKeyboard vk = ContextHolder.getVk();
				int orientation = vk != null && vk.isPhone() ? ORIENTATION_PORTRAIT : microLoader.getOrientation();
				setOrientation(orientation);
				item.setChecked(false);
			} else {
				item.setChecked(true);
				setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LOCKED);
			}
		} else if (id == R.id.action_ime_keyboard) {
			inputMethodManager.toggleSoftInputFromWindow(binding.displayableContainer.getWindowToken(),
					InputMethodManager.SHOW_FORCED, 0);
		} else if (id == R.id.action_take_screenshot) {
			takeScreenshot();
		} else if (id == R.id.action_limit_fps) {
			showLimitFpsDialog();
		} else if (ContextHolder.getVk() != null) {
			// Handled only when virtual keyboard is enabled
			handleVkOptions(id);
		}
		return true;
	}

	private void handleVkOptions(int id) {
		VirtualKeyboard vk = ContextHolder.getVk();
		if (id == R.id.action_layout_edit_mode) {
			vk.setLayoutEditMode(VirtualKeyboard.LAYOUT_KEYS);
			Toast.makeText(this, R.string.layout_edit_mode, Toast.LENGTH_SHORT).show();
		} else if (id == R.id.action_layout_scale_mode) {
			vk.setLayoutEditMode(VirtualKeyboard.LAYOUT_SCALES);
			Toast.makeText(this, R.string.layout_scale_mode, Toast.LENGTH_SHORT).show();
		} else if (id == R.id.action_layout_edit_finish) {
			vk.setLayoutEditMode(VirtualKeyboard.LAYOUT_EOF);
			Toast.makeText(this, R.string.layout_edit_finished, Toast.LENGTH_SHORT).show();
			showSaveVkAlert(false);
		} else if (id == R.id.action_layout_switch) {
			showSetLayoutDialog();
		} else if (id == R.id.action_hide_buttons) {
			showHideButtonDialog();
		}
	}

	@SuppressLint("CheckResult")
	private void takeScreenshot() {
		microLoader.takeScreenshot((Canvas) current, new SingleObserver<String>() {
			@Override
			public void onSubscribe(@NonNull Disposable d) {
			}

			@Override
			public void onSuccess(@NonNull String s) {
				Toast.makeText(MicroActivity.this, getString(R.string.screenshot_saved)
						+ " " + s, Toast.LENGTH_LONG).show();
				MediaScannerConnection.scanFile(MicroActivity.this, new String[]{s}, null, null);
			}

			@Override
			public void onError(@NonNull Throwable e) {
				e.printStackTrace();
				Toast.makeText(MicroActivity.this, R.string.error, Toast.LENGTH_SHORT).show();
			}
		});
	}

	private void saveLog() {
		try {
			LogUtils.writeLog();
			Toast.makeText(this, R.string.log_saved, Toast.LENGTH_SHORT).show();
		} catch (IOException e) {
			e.printStackTrace();
			Toast.makeText(this, R.string.error, Toast.LENGTH_SHORT).show();
		}
	}

	private void showHideButtonDialog() {
		final VirtualKeyboard vk = ContextHolder.getVk();
		boolean[] states = vk.getKeysVisibility();
		boolean[] changed = states.clone();
		new AlertDialog.Builder(this)
				.setTitle(R.string.hide_buttons)
				.setMultiChoiceItems(vk.getKeyNames(), changed, (dialog, which, isChecked) -> {})
				.setPositiveButton(android.R.string.ok, (dialog, which) -> {
					if (!Arrays.equals(states, changed)) {
						vk.setKeysVisibility(changed);
						showSaveVkAlert(true);
					}
				}).show();
	}

	private void showSaveVkAlert(boolean keepScreenPreferred) {
		AlertDialog.Builder builder = new AlertDialog.Builder(this);
		builder.setTitle(R.string.CONFIRMATION_REQUIRED);
		builder.setMessage(R.string.pref_vk_save_alert);
		builder.setNegativeButton(android.R.string.no, null);
		AlertDialog dialog = builder.create();

		final VirtualKeyboard vk = ContextHolder.getVk();
		if (vk.isPhone()) {
			AppCompatCheckBox cb = new AppCompatCheckBox(this);
			cb.setText(R.string.opt_save_screen_params);
			cb.setChecked(keepScreenPreferred);

			TypedValue out = new TypedValue();
			getTheme().resolveAttribute(androidx.appcompat.R.attr.dialogPreferredPadding, out, true);
			int paddingH = getResources().getDimensionPixelOffset(out.resourceId);
			int paddingT = getResources().getDimensionPixelOffset(androidx.appcompat.R.dimen.abc_dialog_padding_top_material);
			dialog.setView(cb, paddingH, paddingT, paddingH, 0);

			dialog.setButton(dialog.BUTTON_POSITIVE, getText(android.R.string.yes), (d, w) -> {
				if (cb.isChecked()) {
					vk.saveScreenParams();
				}
				vk.onLayoutChanged(VirtualKeyboard.TYPE_CUSTOM);
			});
		} else {
			dialog.setButton(dialog.BUTTON_POSITIVE, getText(android.R.string.yes), (d, w) ->
					ContextHolder.getVk().onLayoutChanged(VirtualKeyboard.TYPE_CUSTOM));
		}
		dialog.show();
	}

	private void showSetLayoutDialog() {
		final VirtualKeyboard vk = ContextHolder.getVk();
		AlertDialog.Builder builder = new AlertDialog.Builder(this)
				.setTitle(R.string.layout_switch)
				.setSingleChoiceItems(R.array.PREF_VK_TYPE_ENTRIES, vk.getLayout(), null)
				.setPositiveButton(android.R.string.ok, (d, w) -> {
					vk.setLayout(((AlertDialog) d).getListView().getCheckedItemPosition());
					if (vk.isPhone()) {
						setOrientation(ORIENTATION_PORTRAIT);
					} else {
						setOrientation(microLoader.getOrientation());
					}
				});
		builder.show();
	}

	private void showLimitFpsDialog() {
		EditText editText = new EditText(this);
		editText.setHint(R.string.unlimited);
		editText.setInputType(InputType.TYPE_CLASS_NUMBER);
		editText.setKeyListener(DigitsKeyListener.getInstance("0123456789"));
		editText.setMaxLines(1);
		editText.setSingleLine(true);
		float density = getResources().getDisplayMetrics().density;
		LinearLayout linearLayout = new LinearLayout(this);
		LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
				ViewGroup.LayoutParams.WRAP_CONTENT);
		int margin = (int) (density * 20);
		params.setMargins(margin, 0, margin, 0);
		linearLayout.addView(editText, params);
		int paddingVertical = (int) (density * 16);
		int paddingHorizontal = (int) (density * 8);
		editText.setPadding(paddingHorizontal, paddingVertical, paddingHorizontal, paddingVertical);
		new AlertDialog.Builder(this)
				.setTitle(R.string.PREF_LIMIT_FPS)
				.setView(linearLayout)
				.setPositiveButton(android.R.string.ok, (d, w) -> {
					Editable text = editText.getText();
					int fps = 0;
					try {
						fps = TextUtils.isEmpty(text) ? 0 : Integer.parseInt(text.toString().trim());
					} catch (NumberFormatException ignored) {
					}
					microLoader.setLimitFps(fps);
				})
				.setNegativeButton(android.R.string.cancel, null)
				.setNeutralButton(R.string.reset, ((d, which) -> microLoader.setLimitFps(-1)))
				.show();
	}

	@Override
	public boolean onContextItemSelected(@NonNull MenuItem item) {
		if (current instanceof Form) {
			((Form) current).contextMenuItemSelected(item);
		}

		return super.onContextItemSelected(item);
	}

	public void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		ContextHolder.notifyOnActivityResult(requestCode, resultCode, data);
	}

	public String getAppName() {
		return appName;
	}

	public void toast(@StringRes int message) {
		runOnUiThread(() -> Toast.makeText(this, message, Toast.LENGTH_LONG).show());
	}

	private class SetCurrentEvent extends SimpleEvent {
		private final Displayable current;
		private final Displayable next;

		private SetCurrentEvent(Displayable current, Displayable next) {
			this.current = current;
			this.next = next;
		}

		@Override
		public void process() {
			closeOptionsMenu();
			if (current != null) {
				current.clearDisplayableView();
			}
			if (next instanceof Alert) {
				return;
			}
			binding.displayableContainer.removeAllViews();
			ActionBar actionBar = Objects.requireNonNull(getSupportActionBar());
			LinearLayout.LayoutParams layoutParams = (LinearLayout.LayoutParams) binding.toolbar.getLayoutParams();
			int toolbarPadding = binding.toolbar.getPaddingTop();
			toolbarHeight = 0;
			if (next instanceof Canvas) {
				hideSystemUI();
				if (!actionBarEnabled) {
					actionBar.hide();
				} else {
					final String title = next.getTitle();
					actionBar.setTitle(title == null ? appName : title);
					toolbarHeight = (int) (getToolBarHeight() / 1.5);
					layoutParams.height = toolbarHeight;
				}
			} else {
				hideSystemUI(); // Cartridge: antes showSystemUI(); a tela do jogo fica inteira, como no Canvas.
				actionBar.show();
				final String title = next != null ? next.getTitle() : null;
				actionBar.setTitle(title == null ? appName : title);
				toolbarHeight = getToolBarHeight();
				layoutParams.height = toolbarHeight;
			}
			updateOverlayLocation();
			binding.toolbar.setLayoutParams(layoutParams);
			binding.toolbar.setPadding(0, toolbarPadding, 0, 0);
			invalidateOptionsMenu();
			if (next != null) {
				View view = next.getDisplayableView();
				// Cartridge: atrás do controle o fundo é preto (setControlsArea); a tela nativa leva o fundo
				// claro do tema, senão o texto escuro dela some no preto.
				if (!(next instanceof Canvas) && view.getBackground() == null) {
					view.setBackgroundColor(screenBackground());
				}
				binding.displayableContainer.addView(view);
			}
		}
	}

	// Cartridge: o menu ☰ do app. Com ele, o menu do motor não aparece mais.
	public void setCartridgeMenu(Runnable menu) {
		cartridgeMenu = menu;
		invalidateOptionsMenu();
	}

	/** Cartridge: o resultado de watchScreenUsage (null: o tamanho atual serve). */
	public interface ScreenUsageListener {
		void onScreenUsage(int[] suggestion);
	}

	private static final long SCREEN_SAMPLE_MS = 500;
	// Desiste depois de 240 amostras em que a tela mudou, sem decidir (tenta de novo na próxima vez):
	// 2 minutos de animação com um Canvas em tela cheia. Telas paradas (abertura, menus, histórias que
	// esperam uma tecla), o menu ☰, as telas nativas e o app em segundo plano não gastam esse limite.
	private static final int SCREEN_MAX_SAMPLES = 240;
	private final Handler screenHandler = new Handler(Looper.getMainLooper());
	private boolean dpadAsDigits; // Cartridge: botão "2468"
	private final ScreenKeys.DpadDigits dpadDigits = new ScreenKeys.DpadDigits(); // Cartridge

	/** Cartridge: liga ou desliga o direcional como 2, 4, 6 e 8 na tela de jogo. */
	public void setDpadAsDigits(boolean on) {
		dpadAsDigits = on;
	}

	private final Runnable screenSampler = this::sampleScreen;
	private ScreenUsageListener screenUsageListener;
	private ScreenUsage screenUsage;
	private int[] screenPixels;
	private int screenWidth;
	private int screenHeight;
	private int screenSamples;

	/**
	 * Cartridge: olha a tela do jogo a cada meio segundo (só com um Canvas em tela cheia na tela, fora
	 * do menu ☰) e avisa uma vez se ele cabe num tamanho menor (ScreenUsage). Muitos jogos foram feitos
	 * para telas menores e não dizem isso no manifesto.
	 */
	public void watchScreenUsage(ScreenUsageListener listener) {
		screenUsageListener = listener;
		screenUsage = null;
		screenSamples = 0;
		screenHandler.removeCallbacks(screenSampler);
		screenHandler.postDelayed(screenSampler, SCREEN_SAMPLE_MS);
	}

	private void sampleScreen() {
		ScreenUsageListener listener = screenUsageListener;
		if (listener == null || isFinishing()) {
			return;
		}
		// Fora da tela cheia a barra das soft keys come parte da altura: a amostra não conta.
		if (!menuPaused && hasWindowFocus() && current instanceof Canvas
				&& ((Canvas) current).isFullScreenMode()) {
			Canvas canvas = (Canvas) current;
			int size = canvas.getWidth() * canvas.getHeight();
			if (screenUsage == null || screenWidth != canvas.getWidth() || screenHeight != canvas.getHeight()) {
				screenWidth = canvas.getWidth();
				screenHeight = canvas.getHeight();
				screenUsage = new ScreenUsage(screenWidth, screenHeight);
				screenPixels = new int[size];
			}
			if (size > 0 && canvas.copyScreen(screenPixels)) {
				if (screenUsage.addSample(screenPixels)) {
					screenSamples++;
				}
			}
			if (screenUsage.isDecided()) {
				screenUsageListener = null;
				listener.onScreenUsage(screenUsage.suggestion());
				return;
			}
			if (screenSamples >= SCREEN_MAX_SAMPLES) {
				screenUsageListener = null;
				return;
			}
		}
		screenHandler.postDelayed(screenSampler, SCREEN_SAMPLE_MS);
	}

	// Cartridge: pasta do jogo convertido (o nome dela é a chave da configuração do jogo).
	public String getAppPath() {
		return appPath;
	}

	// Cartridge: o menu ☰ pausa o jogo enquanto está aberto, como nos outros consoles.
	public void pauseGame() {
		menuPaused = true;
		MidletThread.pauseApp();
	}

	public void resumeGame() {
		menuPaused = false;
		MidletThread.resumeApp();
	}

	// Cartridge: "Sair" e "Reiniciar" do menu ☰ (sem a pergunta de confirmação do motor).
	public void exitGame() {
		hideSoftInput();
		MidletThread.destroyApp();
	}

	// Cartridge: gira a tela sem reabrir o jogo (o menu ☰ guarda a escolha na configuração do jogo).
	public void setScreenOrientation(int orientation) {
		setOrientation(orientation);
	}

	/**
	 * Cartridge: espaço que o controle de toque ocupa, medido de cada borda da janela. A tela do jogo
	 * (Canvas ou tela nativa) fica fora dele, então o controle nunca cobre a imagem nem os botões
	 * "OK"/"Voltar" das telas nativas.
	 */
	public void setControlsArea(int left, int top, int right, int bottom) {
		controlsArea.set(left, top, right, bottom);
		if (binding == null) {
			return;
		}
		View container = binding.displayableContainer;
		if (container.getTag(R.id.displayable_container) == null) {
			container.setTag(R.id.displayable_container, Boolean.TRUE);
			// Atrás do controle fica preto, como nos outros consoles (o fundo do tema é claro).
			binding.midletFrame.setBackgroundColor(Color.BLACK);
			// A faixa da barra de status (a altura da câmera) também: era cinza com a barra escondida.
			binding.statusbarView.setBackgroundColor(Color.BLACK);
			container.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> applyControlsArea());
		}
		applyControlsArea();
	}

	private int screenBackground() {
		TypedArray ta = obtainStyledAttributes(new int[]{android.R.attr.colorBackground});
		int color = ta.getColor(0, Color.WHITE);
		ta.recycle();
		return color;
	}

	private void applyControlsArea() {
		if (binding == null) {
			return;
		}
		View container = binding.displayableContainer;
		View root = getWindow().getDecorView();
		if (container.getWidth() == 0 || root.getWidth() == 0) {
			return;
		}
		int[] pos = new int[2];
		container.getLocationInWindow(pos);
		int left = Math.max(0, controlsArea.left - pos[0]);
		int top = Math.max(0, controlsArea.top - pos[1]);
		int right = Math.max(0, controlsArea.right - (root.getWidth() - pos[0] - container.getWidth()));
		int bottom = Math.max(0, controlsArea.bottom - (root.getHeight() - pos[1] - container.getHeight()));
		if (left != container.getPaddingLeft() || top != container.getPaddingTop()
				|| right != container.getPaddingRight() || bottom != container.getPaddingBottom()) {
			container.setPadding(left, top, right, bottom);
		}
	}

	@Override
	protected void onDestroy() {
		screenHandler.removeCallbacks(screenSampler); // Cartridge
		// Stop the MIDlet thread explicitly (fixes stuck audio)
		MidletThread.destroyApp();
		binding = null;
		super.onDestroy();
	}

	@Override
	public void onPanelClosed(int featureId, Menu menu) {
		if (menu == null) {
			// Some HyperOS devices send null menu when closing the options menu
			return;
		}
		super.onPanelClosed(featureId, menu);
	}

	@Override
	public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
		super.onRequestPermissionsResult(requestCode, permissions, grantResults);
		if (requestCode == 1) {
			synchronized (LocationProviderImpl.permissionLock) {
				LocationProviderImpl.permissionLock.notify();
			}
			LocationProviderImpl.permissionResult = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
		}
	}
}
