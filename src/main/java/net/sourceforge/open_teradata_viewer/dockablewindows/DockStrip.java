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
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JToolBar;

import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The bar that is left at one side when the windows docked there are
 * minimized: a button with the icon of each window, that shows the window
 * again.
 *
 * @author D. Campione
 *
 */
final class DockStrip extends JPanel {

    private static final long serialVersionUID = 3095724180631258613L;

    private final DockableWindowPanel owner;
    private final JToolBar toolbar;

    DockStrip(DockableWindowPanel owner, DockPosition position) {
        super(new BorderLayout());
        this.owner = owner;
        boolean horizontal = position.isHorizontalEdge();
        toolbar = new JToolBar(horizontal ? JToolBar.HORIZONTAL : JToolBar.VERTICAL);
        toolbar.setOpaque(false);
        toolbar.setFloatable(false);
        toolbar.setBorder(null);
        int gap = SwingUtil.scale(5);
        if (horizontal) {
            add(toolbar, BorderLayout.LINE_END);
            setBorder(BorderFactory.createEmptyBorder(0, 0, 0, gap));
        } else {
            add(toolbar, BorderLayout.NORTH);
            setBorder(BorderFactory.createEmptyBorder(gap, 0, 0, 0));
        }
    }

    /**
     * Shows a button for each window.
     *
     * @param windows The windows docked at the side of the bar.
     */
    void refresh(List<DockableWindow> windows) {
        toolbar.removeAll();
        for (DockableWindow window : windows) {
            JButton button = new JButton(window.getIcon());
            button.setToolTipText(window.getDockableWindowName());
            button.setOpaque(false);
            button.setFocusable(false);
            button.addActionListener(e -> owner.selectWindow(window, true));
            button.addMouseListener(new PopupListener(window));
            toolbar.add(button);
        }
        toolbar.revalidate();
        toolbar.repaint();
    }

    @Override
    public void updateUI() {
        super.updateUI();
        // The fields are not set yet when the bar is being created
        if (toolbar != null) {
            toolbar.updateUI();
        }
    }

    /** Opens the menu to move a window. */
    private final class PopupListener extends MouseAdapter {

        private final DockableWindow window;

        PopupListener(DockableWindow window) {
            this.window = window;
        }

        @Override
        public void mousePressed(MouseEvent e) {
            maybeShowPopup(e);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            maybeShowPopup(e);
        }

        private void maybeShowPopup(MouseEvent e) {
            if (e.isPopupTrigger()) {
                owner.createPopupMenu(window).show(e.getComponent(), e.getX(), e.getY());
            }
        }
    }
}
