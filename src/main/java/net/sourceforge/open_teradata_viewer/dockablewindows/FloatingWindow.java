/*
 * Open Teradata Viewer ( dockable windows )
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

package net.sourceforge.open_teradata_viewer.dockablewindows;

import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;

import javax.swing.JDialog;
import javax.swing.JPanel;

import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The window that holds a {@link DockableWindow} that is not docked.
 *
 * @author D. Campione
 *
 */
final class FloatingWindow extends JDialog {

    private static final long serialVersionUID = -5638149270351802684L;

    FloatingWindow(Window owner, DockableWindow window) {
        super(owner);
        setContentPane(window);
        setTitle(window.getDockableWindowTitle());
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                // The window is hidden, and the host takes it away from here
                window.setActive(false);
            }
        });
    }

    /** Shows the window the first time, next to its owner. */
    void open() {
        pack();
        Dimension size = getSize();
        setSize(Math.max(size.width, SwingUtil.scale(420)), Math.max(size.height, SwingUtil.scale(240)));
        setLocationRelativeTo(getOwner());
        setVisible(true);
    }

    DockableWindow getDockableWindow() {
        return (DockableWindow) getContentPane();
    }

    /** Shows again the title, that may have changed. */
    void refreshTitle() {
        String title = getDockableWindow().getDockableWindowTitle();
        if (!Objects.equals(title, getTitle())) {
            setTitle(title);
        }
    }

    /** Hides the window and leaves the dockable window free to be moved. */
    void release() {
        setVisible(false);
        setContentPane(new JPanel());
        dispose();
    }
}
