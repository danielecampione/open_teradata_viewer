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

import java.awt.AWTEvent;
import java.awt.BorderLayout;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.plaf.TabbedPaneUI;

import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;

/**
 * The windows docked at one side of the main content: a title bar with the
 * title of the selected window and the button that minimizes the area, and a
 * tab for each window along the bottom edge.
 *
 * @author D. Campione
 *
 */
final class DockableWindowGroup extends JPanel {

    private static final long serialVersionUID = -4820961550743192785L;

    private final DockableWindowPanel owner;
    private final DockPosition position;
    private final DockedTabbedPane tabs;
    private final DockTitleBar titleBar;
    private final JButton minimizeButton;

    DockableWindowGroup(DockableWindowPanel owner, DockPosition position) {
        super(new BorderLayout());
        this.owner = owner;
        this.position = position;
        tabs = new DockedTabbedPane();
        titleBar = new DockTitleBar(this::createSelectedWindowMenu);
        minimizeButton = titleBar.addButton(new MinimizeAction());
        tabs.addChangeListener(e -> refreshTitle());
        add(tabs, BorderLayout.CENTER);
        add(titleBar, BorderLayout.NORTH);
        refreshLanguage();
    }

    void addWindow(DockableWindow window) {
        tabs.addTab(nameOf(window), window.getIcon(), window);
        refreshTitle();
    }

    boolean removeWindow(DockableWindow window) {
        int index = indexOf(window);
        if (index < 0) {
            return false;
        }
        tabs.removeTabAt(index);
        refreshTitle();
        return true;
    }

    int indexOf(DockableWindow window) {
        for (int i = 0; i < tabs.getTabCount(); i++) {
            if (tabs.getComponentAt(i) == window) {
                return i;
            }
        }
        return -1;
    }

    int getWindowCount() {
        return tabs.getTabCount();
    }

    List<DockableWindow> getWindows() {
        List<DockableWindow> windows = new ArrayList<>();
        for (int i = 0; i < tabs.getTabCount(); i++) {
            windows.add(getWindowAt(i));
        }
        return windows;
    }

    DockableWindow getWindowAt(int index) {
        return (DockableWindow) tabs.getComponentAt(index);
    }

    DockableWindow getSelectedWindow() {
        int index = tabs.getSelectedIndex();
        return index < 0 ? null : getWindowAt(index);
    }

    void selectWindow(DockableWindow window) {
        int index = indexOf(window);
        if (index >= 0) {
            tabs.setSelectedIndex(index);
        }
    }

    /** Shows again the name, the icon and the title of a window. */
    void refresh(DockableWindow window) {
        int index = indexOf(window);
        if (index >= 0) {
            tabs.setTitleAt(index, nameOf(window));
            tabs.setIconAt(index, window.getIcon());
            refreshTitle();
        }
    }

    void refreshLanguage() {
        minimizeButton.setToolTipText(LanguageManager.getInstance().getString("dockable.minimize"));
    }

    /** Shows the title of the selected window on the title bar. */
    private void refreshTitle() {
        DockableWindow selected = getSelectedWindow();
        titleBar.setTitle(selected == null ? null : selected.getDockableWindowTitle());
    }

    /** @return The menu to move the selected window, if there is one. */
    private JPopupMenu createSelectedWindowMenu() {
        DockableWindow selected = getSelectedWindow();
        return selected == null ? null : owner.createPopupMenu(selected);
    }

    private static String nameOf(DockableWindow window) {
        String name = window.getDockableWindowName();
        return name != null ? name : "";
    }

    /**
     * The tabs, along the bottom edge. The right button opens the menu to
     * move the window of the tab.
     */
    private final class DockedTabbedPane extends JTabbedPane {

        private static final long serialVersionUID = 8913364170528462385L;

        DockedTabbedPane() {
            super(BOTTOM, SCROLL_TAB_LAYOUT);
            setFocusable(false);
            enableEvents(AWTEvent.MOUSE_EVENT_MASK);
        }

        @Override
        public void setUI(TabbedPaneUI ui) {
            // The tabs look the same with every Look and Feel
            super.setUI(new DockedTabbedPaneUI());
        }

        @Override
        protected void processMouseEvent(MouseEvent e) {
            if (e.isPopupTrigger()) {
                int index = indexAtLocation(e.getX(), e.getY());
                if (index != -1) {
                    setSelectedIndex(index);
                    owner.createPopupMenu(getWindowAt(index)).show(this, e.getX(), e.getY());
                }
                return;
            }
            super.processMouseEvent(e);
            if (e.getID() == MouseEvent.MOUSE_PRESSED && SwingUtilities.isLeftMouseButton(e)) {
                // The selection of the tab has been done by now
                SwingUtilities.invokeLater(() -> {
                    DockableWindow selected = getSelectedWindow();
                    if (selected != null) {
                        selected.focusPrimaryComponent();
                    }
                });
            }
        }
    }

    /** Minimizes the area of the windows to a bar. */
    private final class MinimizeAction extends AbstractAction {

        private static final long serialVersionUID = 5207183476910472281L;

        MinimizeAction() {
            putValue(SMALL_ICON, new DockTitleBar.MinimizeIcon(titleBar::getTextColor));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            owner.setSideExpanded(position, false);
        }
    }
}
