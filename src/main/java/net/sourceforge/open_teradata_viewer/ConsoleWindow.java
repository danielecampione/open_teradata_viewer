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

package net.sourceforge.open_teradata_viewer;

import java.awt.BorderLayout;

import javax.swing.JScrollPane;

import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindow;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;

/**
 * The window that shows the {@link Console}. It is docked at the bottom of the
 * main window unless the user moves it.
 *
 * @author D. Campione
 *
 */
public class ConsoleWindow extends DockableWindow {

    private static final long serialVersionUID = -2874019356820471953L;

    /** The identifier of the window, the one its position is kept under. */
    public static final String ID = "console";

    private static final String TITLE_KEY = "console.window_title";

    public ConsoleWindow(Console console) {
        super(ID, LanguageManager.getInstance().getString(TITLE_KEY), new BorderLayout());
        setIcon(ImageManager.getImage("/icons/console.png"));
        setPosition(DockPosition.BOTTOM);
        add(new JScrollPane(console), BorderLayout.CENTER);
        setPrimaryComponent(console);
    }

    /** Shows the name of the window in the language that is in use. */
    public void refreshLanguage() {
        setDockableWindowName(LanguageManager.getInstance().getString(TITLE_KEY));
    }
}
