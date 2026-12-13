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

import java.awt.event.ActionEvent;

import net.sourceforge.open_teradata_viewer.console.ConsoleWindow;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;

/**
 * Shows or hides the console window.
 *
 * @author D. Campione
 *
 */
public class ViewConsoleAction extends CustomAction {

    private static final long serialVersionUID = -6503814927351046258L;

    private ConsoleWindow consoleWindow;

    public ViewConsoleAction() {
        super(LanguageManager.getInstance().getString("menu.view.console"));
        setEnabled(true);
        putValue(SELECTED_KEY, Boolean.FALSE);

        // Add language change listener to update the action name when language changes
        LanguageManager.getInstance().addLanguageChangeListener((newLocale, newBundle) -> {
            putValue(NAME, newBundle.getString("menu.view.console"));
        });
    }

    /**
     * Sets the window that the action shows and hides. The state of the action
     * (shown by the check box of the menu) follows the window, that can also
     * be closed from its own menu.
     *
     * @param consoleWindow The console window.
     */
    public void setConsoleWindow(ConsoleWindow consoleWindow) {
        this.consoleWindow = consoleWindow;
        putValue(SELECTED_KEY, consoleWindow.isActive());
        consoleWindow.addPropertyChangeListener(ConsoleWindow.ACTIVE_PROPERTY, e -> {
            putValue(SELECTED_KEY, consoleWindow.isActive());
        });
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        // Showing or hiding a window is a quick change of the interface, so
        // it is done at once and not by a thread that may be waiting for
        // another action
        if (consoleWindow != null) {
            consoleWindow.setActive(!consoleWindow.isActive());
        }
    }

    @Override
    protected void performThreaded(ActionEvent e) throws Exception {
        actionPerformed(e);
    }

}
