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
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.JToolBar;
import javax.swing.SwingUtilities;
import javax.swing.plaf.TabbedPaneUI;

import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;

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
    private final TitlePanel titlePanel;

    DockableWindowGroup(DockableWindowPanel owner, DockPosition position) {
        super(new BorderLayout());
        this.owner = owner;
        this.position = position;
        tabs = new DockedTabbedPane();
        titlePanel = new TitlePanel();
        tabs.addChangeListener(e -> titlePanel.refresh());
        add(tabs, BorderLayout.CENTER);
        add(titlePanel, BorderLayout.NORTH);
    }

    void addWindow(DockableWindow window) {
        tabs.addTab(nameOf(window), window.getIcon(), window);
        titlePanel.refresh();
    }

    boolean removeWindow(DockableWindow window) {
        int index = indexOf(window);
        if (index < 0) {
            return false;
        }
        tabs.removeTabAt(index);
        titlePanel.refresh();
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
            titlePanel.refresh();
        }
    }

    void refreshLanguage() {
        titlePanel.refreshLanguage();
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

    /**
     * The bar over the windows: their title and the button to minimize them.
     */
    private final class TitlePanel extends JPanel {

        private static final long serialVersionUID = -2514803776491064037L;

        private JLabel label;
        private JToolBar toolbar;
        private JButton minimizeButton;
        private Color gradientTop;
        private Color gradientBottom;

        TitlePanel() {
            super(new BorderLayout());
            setBorder(BorderFactory.createEmptyBorder(0, SwingUtil.scale(5), 0, SwingUtil.scale(5)));

            label = new JLabel();
            add(label, BorderLayout.CENTER);

            minimizeButton = new JButton(new MinimizeAction());
            minimizeButton.setText(null);
            minimizeButton.setFocusable(false);
            minimizeButton.setOpaque(false);
            minimizeButton.setContentAreaFilled(false);
            minimizeButton.setMargin(new Insets(0, 0, 0, 0));
            minimizeButton.setPreferredSize(new Dimension(SwingUtil.scale(16), SwingUtil.scale(16)));

            toolbar = new JToolBar();
            toolbar.setRollover(true);
            toolbar.setFloatable(false);
            toolbar.setOpaque(false);
            toolbar.setBorder(null);
            toolbar.add(minimizeButton);
            add(toolbar, BorderLayout.LINE_END);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    showPopup(e);
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    showPopup(e);
                }

                private void showPopup(MouseEvent e) {
                    DockableWindow selected = getSelectedWindow();
                    if (e.isPopupTrigger() && selected != null) {
                        owner.createPopupMenu(selected).show(TitlePanel.this, e.getX(), e.getY());
                    }
                }
            });

            refreshColors();
            refreshLanguage();
        }

        void refresh() {
            DockableWindow selected = getSelectedWindow();
            label.setText(selected == null || selected.getDockableWindowTitle() == null ? ""
                    : selected.getDockableWindowTitle());
        }

        void refreshLanguage() {
            minimizeButton.setToolTipText(LanguageManager.getInstance().getString("dockable.minimize"));
        }

        private void refreshColors() {
            Color[] gradient = DockColors.getTitleGradient();
            gradientTop = gradient[0];
            gradientBottom = gradient[1];
            label.setForeground(DockColors.getTitleForeground());
            minimizeButton.repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            d.height = SwingUtil.scale(20);
            return d;
        }

        @Override
        public Dimension getMinimumSize() {
            // So that the title bar does not keep the area from getting small
            Dimension d = getPreferredSize();
            d.width = SwingUtil.scale(32);
            return d;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setPaint(new GradientPaint(0, 0, gradientTop, 0, getHeight(), gradientBottom));
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setColor(DockColors.getBorderColor());
            g2.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
            g2.dispose();
        }

        @Override
        public void updateUI() {
            super.updateUI();
            // The fields are not set yet when the panel is being created
            if (label != null) {
                label.updateUI();
                if (toolbar != null) {
                    toolbar.updateUI();
                }
                refreshColors();
            }
        }

        private final class MinimizeAction extends AbstractAction {

            private static final long serialVersionUID = 5207183476910472281L;

            MinimizeAction() {
                putValue(SMALL_ICON, new MinimizeIcon());
            }

            @Override
            public void actionPerformed(ActionEvent e) {
                owner.setSideExpanded(position, false);
            }
        }

        /** A small rectangle, like the button that minimizes a window. */
        private final class MinimizeIcon implements Icon {

            private int size() {
                return SwingUtil.scale(12);
            }

            @Override
            public int getIconWidth() {
                return size();
            }

            @Override
            public int getIconHeight() {
                return size();
            }

            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                int size = size();
                int w = size - SwingUtil.scale(2);
                int h = Math.max(SwingUtil.scale(5), 5);
                int thickness = Math.max(SwingUtil.scale(2), 2);
                g.setColor(label.getForeground());
                int left = x + (size - w) / 2;
                int top = y + (size - h) / 2;
                // A frame, thicker at the top like the bar of a window
                g.fillRect(left, top, w, thickness);
                g.fillRect(left, top + h - 1, w, 1);
                g.fillRect(left, top, 1, h);
                g.fillRect(left + w - 1, top, 1, h);
            }
        }
    }
}
