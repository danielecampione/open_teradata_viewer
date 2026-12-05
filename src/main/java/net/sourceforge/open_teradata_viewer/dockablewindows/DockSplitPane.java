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

import java.awt.Component;
import java.awt.Graphics;
import java.awt.event.MouseEvent;

import javax.swing.JSplitPane;
import javax.swing.plaf.SplitPaneUI;
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;

import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The split pane between the main content and the area of the windows docked
 * at one side. Its divider is a plain strip, whatever the Look and Feel is, and
 * it tells when it is moved by the user: a change of the divider caused by the
 * layout, when the window is resized, must not be taken for a choice of the
 * user about the size of the windows.
 *
 * @author D. Campione
 *
 */
final class DockSplitPane extends JSplitPane {

    private static final long serialVersionUID = -1946308157236470281L;

    private final transient Runnable beforeLayout;
    private final transient Runnable userResized;

    /**
     * @param orientation {@link JSplitPane#HORIZONTAL_SPLIT} or
     *        {@link JSplitPane#VERTICAL_SPLIT}.
     * @param first The component at the top or at the left.
     * @param second The component at the bottom or at the right.
     * @param beforeLayout Run each time the pane is going to be laid out.
     * @param userResized Run each time the user drags the divider.
     */
    DockSplitPane(int orientation, Component first, Component second, Runnable beforeLayout, Runnable userResized) {
        super(orientation, true, first, second);
        this.beforeLayout = beforeLayout;
        this.userResized = userResized;
        setDividerSize(SwingUtil.scale(4));
    }

    @Override
    public void setUI(SplitPaneUI ui) {
        // The look of the divider is the same with every Look and Feel
        super.setUI(new DockSplitPaneUI());
    }

    @Override
    public void doLayout() {
        if (beforeLayout != null) {
            beforeLayout.run();
        }
        super.doLayout();
    }

    void fireUserResized() {
        if (userResized != null) {
            userResized.run();
        }
    }

    /**
     * The UI of the split pane: no border and a flat divider.
     */
    private static final class DockSplitPaneUI extends BasicSplitPaneUI {

        @Override
        public BasicSplitPaneDivider createDefaultDivider() {
            return new DockDivider(this);
        }

        @Override
        protected void installDefaults() {
            super.installDefaults();
            splitPane.setBorder(null);
        }
    }

    private static final class DockDivider extends BasicSplitPaneDivider {

        private static final long serialVersionUID = 6283750692415387290L;

        DockDivider(BasicSplitPaneUI ui) {
            super(ui);
        }

        @Override
        public void paint(Graphics g) {
            g.setColor(getBackground());
            g.fillRect(0, 0, getWidth(), getHeight());
        }

        @Override
        protected void processMouseMotionEvent(MouseEvent e) {
            super.processMouseMotionEvent(e);
            if (e.getID() == MouseEvent.MOUSE_DRAGGED && getParent() instanceof DockSplitPane) {
                ((DockSplitPane) getParent()).fireUserResized();
            }
        }
    }
}
