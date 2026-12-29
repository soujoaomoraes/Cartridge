/*
 *  Copyright 2022 Yury Kharchenko
 *  Copyright 2023 Arman Jussupgaliyev
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package javax.microedition.lcdui.commands;

import android.content.Context;
import android.os.Build;
import android.view.KeyEvent;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.PopupWindow;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.ViewHandler;
import javax.microedition.util.ContextHolder;

import com.soujoaomoraes.cartridge.j2me.ScreenKeys;

public abstract class AbstractSoftKeysBar {
	protected final Displayable target;
	protected final List<Command> commands = new ArrayList<>();
	private PopupWindow popup;
	private ArrayAdapter<Command> adapter;
	protected boolean middleSoft;
	protected Command middle;
	protected Command right;
	protected int menuStartIndex;

	protected AbstractSoftKeysBar(Displayable target, boolean middleSoft) {
		this.target = target;
		this.middleSoft = middleSoft;
	}

	public void notifyChanged() {
		ViewHandler.postEvent(this::onCommandsChanged);
	}

	protected PopupWindow prepareMenu(int skip) {
		if (popup == null) {
			Context context = ContextHolder.getActivity();
			popup = new PopupWindow(context, null, androidx.appcompat.R.attr.actionOverflowMenuStyle);
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
				popup.setExitTransition(null);
			}
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
				// Cartridge: os toques fora do menu seguem para o controle de toque e o jogo; quem
				// fecha o menu num toque fora dos controles é a MicroActivity.
				popup.setTouchModal(false);
				popup.setOutsideTouchable(false);
			} else {
				popup.setOutsideTouchable(true);
			}
			popup.setFocusable(true);
			ListView lv = new ListView(context);
			popup.setContentView(lv);
			// Cartridge: item "ativado" para o item escolhido pelas setas aparecer também no modo de toque.
			adapter = new ArrayAdapter<>(context, android.R.layout.simple_list_item_activated_1);
			lv.setChoiceMode(ListView.CHOICE_MODE_SINGLE);
			adapter.setNotifyOnChange(true);
			lv.setAdapter(adapter);
			lv.setOnItemClickListener(this::onMenuItemClick);
			popup.setOnDismissListener(() -> adapter.clear());
		}
		adapter.addAll(skip == 0 ? commands : commands.subList(skip, commands.size()));
		menuIndex = -1;
		confirmPending = false;
		((ListView) popup.getContentView()).clearChoices();
		return popup;
	}

	protected void onCommandsChanged() {
		commands.clear();
		Command[] arr = target.getCommands();
		Arrays.sort(arr);
		commands.addAll(Arrays.asList(arr));
		middle = null;
		right = null;
		for (Command cmd: arr) {
			int type = cmd.getCommandType();
			switch(type) {
				case Command.OK:
					if (middle != null) continue;
					middle = cmd;
					commands.remove(cmd);
					break;
				case Command.BACK:
				case Command.EXIT:
					if (right != null) continue;
					right = cmd;
					commands.remove(cmd);
					break;
			}
		}
		int i = 0;
		if (middle != null) {
			commands.add(0, middle);
			if (commands.size() == 1 || !middleSoft) {
				middle = null;
			} else {
				i++;
			}
		}
		if (right != null) {
			commands.add(0, right);
			i++;
		}
		menuStartIndex = i;
	}

	// Cartridge: com o menu de comandos aberto, as teclas do controle de toque vão para ele
	// (elas chegam à tela de trás, não ao popup). Setas e 5 escolhem; soft keys e C fecham
	// ao apertar (o Canvas abre o menu ao apertar), e o soltar dessa tecla não segue adiante.
	private int closedByKey;
	// A posição fica aqui e não na lista do Android: cada toque no controle põe a janela no modo de
	// toque, e a lista perde a seleção.
	private int menuIndex = -1;
	private boolean confirmPending;

	private void selectMenuItem(ListView list, int index) {
		menuIndex = index;
		list.setItemChecked(index, true);
		list.setSelection(index);
	}

	public boolean dispatchMenuKey(KeyEvent event, int action) {
		if (event.getAction() == KeyEvent.ACTION_UP && event.getKeyCode() == closedByKey) {
			closedByKey = 0;
			return true;
		}
		if (popup == null || !popup.isShowing()) {
			return false;
		}
		ListView list = (ListView) popup.getContentView();
		int count = adapter.getCount();
		boolean down = event.getAction() == KeyEvent.ACTION_DOWN;
		if (action == ScreenKeys.MOVE && event.getKeyCode() == KeyEvent.KEYCODE_DPAD_CENTER) {
			action = ScreenKeys.CONFIRM;
		}
		switch (action) {
			case ScreenKeys.MOVE:
				if (down && count > 0) {
					// A primeira seta só marca o primeiro item.
					selectMenuItem(list, menuIndex < 0 ? 0 : ScreenKeys.menuStep(menuIndex, event.getKeyCode(), count));
				}
				return true;
			case ScreenKeys.CONFIRM:
				if (down && event.getRepeatCount() == 0 && menuIndex < 0 && count > 0) {
					selectMenuItem(list, 0);
					confirmPending = false;
				} else if (down && event.getRepeatCount() == 0) {
					confirmPending = true;
				} else if (!down && confirmPending && !event.isCanceled() && menuIndex < count) {
					confirmPending = false;
					target.fireCommandAction(adapter.getItem(menuIndex));
					popup.dismiss();
				}
				return true;
			case ScreenKeys.SOFT_LEFT:
			case ScreenKeys.SOFT_RIGHT:
				break;
			default:
				int key = event.getKeyCode();
				if (key != KeyEvent.KEYCODE_DEL && key != KeyEvent.KEYCODE_BUTTON_B) {
					return false;
				}
		}
		if (event.getAction() == KeyEvent.ACTION_DOWN && event.getRepeatCount() == 0) {
			closeMenu();
			closedByKey = event.getKeyCode();
		}
		return true;
	}

	// Cartridge
	public boolean isMenuShowing() {
		return popup != null && popup.isShowing();
	}

	public void closeMenu() {
		if (popup != null && popup.isShowing()) {
			popup.dismiss();
		}
	}

	private void onMenuItemClick(AdapterView<?> parent, View view, int position, long id) {
		Command cmd = (Command) parent.getItemAtPosition(position);
		target.fireCommandAction(cmd);
		popup.dismiss();
	}
}
