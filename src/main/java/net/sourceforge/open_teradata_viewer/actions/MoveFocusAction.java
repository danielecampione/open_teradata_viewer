/*
 * Open Teradata Viewer ( kernel )
 * Copyright (C), D. Campione
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package net.sourceforge.open_teradata_viewer.actions;

import java.awt.KeyboardFocusManager;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;

import javax.swing.KeyStroke;
import javax.swing.UIManager;

import net.sourceforge.open_teradata_viewer.ApplicationFrame;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindowPanel;
import net.sourceforge.open_teradata_viewer.dockablewindows.FocusMove;
import net.sourceforge.open_teradata_viewer.editor.OTVSyntaxTextArea;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;

/**
 * Moves the focus to the windows docked at one side of the focused component,
 * or back to the editor. The keyboard shortcut is the arrow of the direction
 * with the key of the menu shortcuts (Ctrl, or Command on macOS) and Alt.
 * <p>
 * The arrow alone with the key of the menu shortcuts is not used because the
 * editor, the tables, the trees and the lists have their own commands on it, so
 * it would never reach the menu while the focus is in one of them.
 *
 * @author D. Campione
 *
 */
abstract class MoveFocusAction extends CustomAction {

    private static final long serialVersionUID = 6139905274068215825L;

    private final FocusMove.Direction direction;

    /**
     * @param i18nKey The key of the name of the action.
     * @param direction The direction where the focus goes.
     * @param arrowKey The arrow that is the shortcut, as a
     *        <code>KeyEvent</code> key code.
     */
    MoveFocusAction(String i18nKey, FocusMove.Direction direction, int arrowKey) {
        super(LanguageManager.getInstance().getString(i18nKey), null,
                KeyStroke.getKeyStroke(arrowKey,
                        Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx() | InputEvent.ALT_DOWN_MASK),
                null);
        this.direction = direction;
        setEnabled(true);

        // Add language change listener to update the action name when language changes
        LanguageManager.getInstance().addLanguageChangeListener((newLocale, newBundle) -> {
            putValue(NAME, newBundle.getString(i18nKey));
        });
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        // Moving the focus is a quick change of the interface, so it is done
        // at once and not by a thread that may be waiting for another action
        ApplicationFrame frame = ApplicationFrame.getInstance();
        DockableWindowPanel panel = frame.getDockableWindowPanel();
        if (panel == null || KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner() == null) {
            return;
        }

        FocusMove move = FocusMove.from(direction, panel.getFocusedDockableWindowGroup(),
                panel::hasDockableWindows);
        if (move.isContent()) {
            OTVSyntaxTextArea textArea = frame.getTextComponent();
            if (textArea != null) {
                textArea.requestFocusInWindow();
            }
        } else if (!move.isNone()) {
            DockPosition side = move.getSide();
            if (!panel.focusDockableWindowGroup(side)) {
                UIManager.getLookAndFeel().provideErrorFeedback(frame);
            }
        }
    }

    @Override
    protected void performThreaded(ActionEvent e) throws Exception {
        actionPerformed(e);
    }
}
