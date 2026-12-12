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

import net.sourceforge.open_teradata_viewer.LogWindow;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;

/**
 * Shows or hides the log window.
 *
 * @author D. Campione
 *
 */
public class ViewLogAction extends CustomAction {

    private static final long serialVersionUID = 4318076295184012736L;

    private LogWindow logWindow;

    public ViewLogAction() {
        super(LanguageManager.getInstance().getString("menu.view.console"));
        setEnabled(true);
        putValue(SELECTED_KEY, Boolean.TRUE);

        // Add language change listener to update the action name when language changes
        LanguageManager.getInstance().addLanguageChangeListener((newLocale, newBundle) -> {
            putValue(NAME, newBundle.getString("menu.view.console"));
        });
    }

    /**
     * Sets the window that the action shows and hides. The state of the
     * action (shown by the check box of the menu) follows the window, that
     * can also be closed from its own menu.
     *
     * @param logWindow The log window.
     */
    public void setLogWindow(LogWindow logWindow) {
        this.logWindow = logWindow;
        putValue(SELECTED_KEY, logWindow.isActive());
        logWindow.addPropertyChangeListener(LogWindow.ACTIVE_PROPERTY, e -> {
            putValue(SELECTED_KEY, logWindow.isActive());
        });
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        // Showing or hiding a window is a quick change of the interface, so
        // it is done at once and not by a thread that may be waiting for
        // another action
        if (logWindow != null) {
            logWindow.setActive(!logWindow.isActive());
        }
    }

    @Override
    protected void performThreaded(ActionEvent e) throws Exception {
        actionPerformed(e);
    }
}
