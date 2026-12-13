/*
 * Open Teradata Viewer ( console )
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

package net.sourceforge.open_teradata_viewer.console;

import java.awt.event.ActionEvent;

import net.sourceforge.open_teradata_viewer.actions.CustomAction;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;

/**
 * Stops the currently running process, if any.
 *
 * @author D. Campione
 */
class StopAction extends CustomAction {

    private static final long serialVersionUID = 1659204388520937614L;

    /**
     * The window whose shell runs the process.
     */
    private final ConsoleWindow window;

    /**
     * Constructor.
     *
     * @param window The window whose process is stopped.
     */
    StopAction(ConsoleWindow window) {
        super(ConsoleTextArea.getString("console.stop_process"), "stop.png", null,
                ConsoleTextArea.getString("console.stop_process_desc"));
        this.window = window;
        setEnabled(false);

        // Add language change listener to update the texts when the language
        // changes
        LanguageManager.getInstance().addLanguageChangeListener((newLocale, newBundle) -> {
            putValue(NAME, newBundle.getString("console.stop_process"));
            putValue(SHORT_DESCRIPTION, newBundle.getString("console.stop_process_desc"));
        });
    }

    /**
     * Called when this action is performed.
     *
     * @param e The event.
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        // Stopping a process is not a long action: it is done at once, and not
        // by a thread that may be waiting for another action
        window.stopCurrentProcess();
    }

    @Override
    protected void performThreaded(ActionEvent e) throws Exception {
        actionPerformed(e);
    }

}
