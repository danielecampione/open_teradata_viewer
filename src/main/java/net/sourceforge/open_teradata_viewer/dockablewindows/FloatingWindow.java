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

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;

import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The window that holds a {@link DockableWindow} that is not docked. Over the
 * window there is a title bar, the same that the docked windows have: its right
 * mouse button opens the menu to move the window and its button shows the
 * places where the window can be docked, so that it can be put back.
 *
 * @author D. Campione
 *
 */
final class FloatingWindow extends JDialog {

    private static final long serialVersionUID = -5638149270351802684L;

    private final transient DockableWindow window;
    private final transient DockableWindowPanel panel;
    private final transient JPanel content = new JPanel(new BorderLayout());
    private final transient DockTitleBar titleBar;
    private final transient JButton locationButton;
    private final transient Rectangle initialBounds;
    private final transient Rectangle[] screens;
    private final transient Consumer<Rectangle> boundsListener;
    private boolean released;

    /**
     * Creates the window, that is not shown until {@link #open()}.
     *
     * @param owner The window that owns this one.
     * @param panel The panel that manages the window, the one that makes the
     *        menus to move it.
     * @param window The window that it holds.
     * @param bounds Where the window was the last time, or <code>null</code>
     *        if it was never shown.
     * @param screens The bounds of the screens, to know if the window can be
     *        shown where it was.
     * @param boundsListener Told where the window is, each time it is moved
     *        or resized.
     */
    FloatingWindow(Window owner, DockableWindowPanel panel, DockableWindow window, Rectangle bounds,
                   Rectangle[] screens, Consumer<Rectangle> boundsListener) {
        super(owner);
        this.panel = panel;
        this.window = window;
        this.initialBounds = bounds;
        this.screens = screens;
        this.boundsListener = boundsListener;
        titleBar = new DockTitleBar(() -> panel.createPopupMenu(window));
        locationButton = titleBar.addButton(new LocationAction());
        content.add(titleBar, BorderLayout.NORTH);
        content.add(window, BorderLayout.CENTER);
        setContentPane(content);
        setTitle(window.getDockableWindowTitle());
        titleBar.setTitle(window.getDockableWindowTitle());
        refreshLanguage();
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                // The window is hidden, and the host takes it away from here
                window.setActive(false);
            }
        });
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                remember();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                remember();
            }
        });
    }

    /**
     * Shows the window, where it was the last time or, if it was never shown
     * or that place is not on a screen anymore, next to its owner. It does
     * nothing if the window was released.
     */
    void open() {
        if (released) {
            return;
        }
        pack();
        Dimension size = getSize();
        if (initialBounds != null && DockLayoutSettings.isOnScreen(initialBounds, screens)) {
            setBounds(initialBounds);
        } else {
            setSize(Math.max(size.width, SwingUtil.scale(420)), Math.max(size.height, SwingUtil.scale(240)));
            setLocationRelativeTo(getOwner());
        }
        setVisible(true);
    }

    /** Tells where the window is, if it is shown: the one to keep. */
    private void remember() {
        if (isShowing()) {
            boundsListener.accept(getBounds());
        }
    }

    DockableWindow getDockableWindow() {
        return window;
    }

    /** Shows again the title, that may have changed. */
    void refreshTitle() {
        String title = window.getDockableWindowTitle();
        if (!Objects.equals(title, getTitle())) {
            setTitle(title);
        }
        titleBar.setTitle(title);
    }

    /** Shows again the texts that depend on the language. */
    void refreshLanguage() {
        locationButton.setToolTipText(LanguageManager.getInstance().getString("dockable.dock_location"));
    }

    /** Hides the window and leaves the dockable window free to be moved. */
    void release() {
        released = true;
        setVisible(false);
        content.remove(window);
        setContentPane(new JPanel());
        dispose();
    }

    /** Shows the places where the window can be docked. */
    private final class LocationAction extends AbstractAction {

        private static final long serialVersionUID = -7314095268350213547L;

        LocationAction() {
            putValue(SMALL_ICON, new DockTitleBar.ArrowIcon(titleBar::getTextColor));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            JPopupMenu menu = panel.createLocationPopupMenu(window);
            // The menu is under the button and ends where the button ends,
            // because the button is at the right end of the window
            menu.show(locationButton, locationButton.getWidth() - menu.getPreferredSize().width,
                    locationButton.getHeight());
        }
    }
}
