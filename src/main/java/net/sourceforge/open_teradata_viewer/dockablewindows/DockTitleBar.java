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
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.function.Supplier;

import javax.swing.Action;
import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JToolBar;

import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The bar over a window: its title, on a gradient, and the buttons that are at
 * the right end. It is the one of the windows that are docked and the one of
 * the windows that are not.
 * <p>
 * The right mouse button opens a menu, that the owner of the bar provides when
 * it is asked for.
 *
 * @author D. Campione
 *
 */
final class DockTitleBar extends JPanel {

    private static final long serialVersionUID = 3187460295516840237L;

    private final transient Supplier<JPopupMenu> popupMenu;
    private JLabel label;
    private JToolBar toolbar;
    private Color gradientTop;
    private Color gradientBottom;

    /**
     * Creates the bar.
     *
     * @param popupMenu Gives the menu to show with the right mouse button. It
     *        can return <code>null</code> if there is none to show.
     */
    DockTitleBar(Supplier<JPopupMenu> popupMenu) {
        super(new BorderLayout());
        this.popupMenu = popupMenu;
        setBorder(BorderFactory.createEmptyBorder(0, SwingUtil.scale(5), 0, SwingUtil.scale(5)));

        label = new JLabel();
        add(label, BorderLayout.CENTER);

        toolbar = new JToolBar();
        toolbar.setRollover(true);
        toolbar.setFloatable(false);
        toolbar.setOpaque(false);
        toolbar.setBorder(null);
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
                if (e.isPopupTrigger()) {
                    JPopupMenu menu = DockTitleBar.this.popupMenu.get();
                    if (menu != null) {
                        menu.show(DockTitleBar.this, e.getX(), e.getY());
                    }
                }
            }
        });

        refreshColors();
    }

    /**
     * Shows the title of the window.
     *
     * @param title The title, or <code>null</code> for none.
     */
    void setTitle(String title) {
        label.setText(title == null ? "" : title);
    }

    /**
     * Adds a button at the right end of the bar, after the ones that are
     * already there.
     *
     * @param action What the button does, and the icon that it shows.
     * @return The button, to set its tool tip.
     */
    JButton addButton(Action action) {
        JButton button = new JButton(action);
        button.setText(null);
        button.setFocusable(false);
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setMargin(new Insets(0, 0, 0, 0));
        button.setPreferredSize(new Dimension(SwingUtil.scale(16), SwingUtil.scale(16)));
        toolbar.add(button);
        return button;
    }

    /** @return The color of the title, the one that the icons are drawn in. */
    Color getTextColor() {
        return label.getForeground();
    }

    private void refreshColors() {
        Color[] gradient = DockColors.getTitleGradient();
        gradientTop = gradient[0];
        gradientBottom = gradient[1];
        label.setForeground(DockColors.getTitleForeground());
        repaint();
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

    /** A small rectangle, like the button that minimizes a window. */
    static final class MinimizeIcon implements Icon {

        private final Supplier<Color> color;

        /** @param color Gives the color to draw the icon in. */
        MinimizeIcon(Supplier<Color> color) {
            this.color = color;
        }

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
            g.setColor(color.get());
            int left = x + (size - w) / 2;
            int top = y + (size - h) / 2;
            // A frame, thicker at the top like the bar of a window
            g.fillRect(left, top, w, thickness);
            g.fillRect(left, top + h - 1, w, 1);
            g.fillRect(left, top, 1, h);
            g.fillRect(left + w - 1, top, 1, h);
        }
    }

    /** A small triangle that points down, like the one of a button that opens a menu. */
    static final class ArrowIcon implements Icon {

        private final Supplier<Color> color;

        /** @param color Gives the color to draw the icon in. */
        ArrowIcon(Supplier<Color> color) {
            this.color = color;
        }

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
            // An even width, so that the point is in the middle
            int w = Math.max(SwingUtil.scale(8), 8) & ~1;
            int h = w / 2;
            int left = x + (size - w) / 2;
            int top = y + (size - h) / 2;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(color.get());
            g2.fillPolygon(new int[] { left, left + w, left + w / 2 }, new int[] { top, top, top + h }, 3);
            g2.dispose();
        }
    }
}
