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

import java.awt.Color;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Paint;
import java.awt.Rectangle;
import java.awt.geom.AffineTransform;

import javax.swing.JComponent;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The UI of the tabs of a group of docked windows. The tabs are along the
 * bottom edge, and they look the same with every Look and Feel: the selected
 * one is light and it is joined to the content, the others have a soft
 * gradient.
 *
 * @author D. Campione
 *
 */
final class DockedTabbedPaneUI extends BasicTabbedPaneUI {

    /** The height of the band between the content and the tabs. */
    private static final int BAND = 3;

    /** The unselected tabs are painted again when the colors change. */
    private Paint unselectedTabPaint;

    @Override
    protected void installDefaults() {
        super.installDefaults();
        int gap = SwingUtil.scale(2);
        tabInsets = new Insets(gap, gap, gap, gap);
        selectedTabPadInsets = new Insets(0, 0, 0, 0);
        tabAreaInsets = new Insets(gap, SwingUtil.scale(4), 0, SwingUtil.scale(4));
        // The insets are given as if the tabs were at the top: the band is
        // between the content and the tabs, so it is "above" the content
        contentBorderInsets = new Insets(SwingUtil.scale(BAND) + 1, 1, 1, 1);
        unselectedTabPaint = null;
    }

    @Override
    protected void uninstallDefaults() {
        super.uninstallDefaults();
        unselectedTabPaint = null;
    }

    @Override
    public Dimension getMinimumSize(JComponent c) {
        return new Dimension(SwingUtil.scale(60), SwingUtil.scale(64));
    }

    private Color highlight() {
        Color c = UIManager.getColor("TabbedPane.highlight");
        if (c == null) {
            c = UIManager.getColor("controlLtHighlight");
        }
        return c != null ? c : tabPane.getBackground().brighter();
    }

    private Color border() {
        return DockColors.getBorderColor();
    }

    @Override
    protected void paintTab(Graphics g, int tabPlacement, Rectangle[] rects, int tabIndex, Rectangle iconRect,
                            Rectangle textRect) {
        // Some Look and Feels ask for tabs that are not opaque, so the base
        // class would not paint their background: it is done here instead
        Rectangle r = rects[tabIndex];
        paintTabBackground(g, tabPlacement, tabIndex, r.x, r.y, r.width, r.height,
                tabIndex == tabPane.getSelectedIndex());
        super.paintTab(g, tabPlacement, rects, tabIndex, iconRect, textRect);
    }

    @Override
    protected void paintTabBackground(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h,
                                      boolean isSelected) {
        Color light = highlight();
        if (isSelected) {
            g.setColor(light);
            g.fillRect(x, y, w, h);
        } else {
            Graphics2D g2 = (Graphics2D) g;
            Paint old = g2.getPaint();
            if (unselectedTabPaint == null) {
                unselectedTabPaint = new GradientPaint(0, 0, Color.LIGHT_GRAY, 0, Math.max(h / 2f, 1f), light);
            }
            g2.setPaint(unselectedTabPaint);
            // The gradient is defined from the top of the tab
            AffineTransform transform = g2.getTransform();
            g2.translate(0, y);
            g2.fillRect(x, 0, w, h);
            g2.setTransform(transform);
            g2.setPaint(old);
        }
    }

    @Override
    protected void paintTabBorder(Graphics g, int tabPlacement, int tabIndex, int x, int y, int w, int h,
                                  boolean isSelected) {
        int right = x + w - 1;
        int bottom = y + h - 1;
        g.setColor(border());
        // Bottom and right sides
        g.drawLine(x, bottom, right, bottom);
        g.drawLine(right, bottom, right, y);
        // Only the first tab draws its left side: the others share it
        if (tabIndex == 0) {
            g.drawLine(x, y, x, bottom);
        }
        if (!isSelected) {
            // A light line beside the tab, so that it looks a bit raised
            g.setColor(highlight());
            int lx = tabIndex < tabPane.getSelectedIndex() ? right - 1 : (tabIndex == 0 ? x + 1 : x);
            g.drawLine(lx, y, lx, bottom - 1);
        }
    }

    @Override
    protected void paintContentBorderTopEdge(Graphics g, int tabPlacement, int selectedIndex, int x, int y, int w,
                                             int h) {
        // The title bar of the group is above the tabs
    }

    @Override
    protected void paintContentBorderLeftEdge(Graphics g, int tabPlacement, int selectedIndex, int x, int y, int w,
                                              int h) {
        g.setColor(border());
        g.drawLine(x, y, x, y + h - 1);
    }

    @Override
    protected void paintContentBorderRightEdge(Graphics g, int tabPlacement, int selectedIndex, int x, int y, int w,
                                               int h) {
        g.setColor(border());
        g.drawLine(x + w - 1, y, x + w - 1, y + h - 1);
    }

    @Override
    protected void paintContentBorderBottomEdge(Graphics g, int tabPlacement, int selectedIndex, int x, int y, int w,
                                                int h) {
        int band = SwingUtil.scale(BAND) + 1;
        int bottom = y + h - 1;

        // The line that closes the content
        g.setColor(border());
        g.drawLine(x, bottom - band + 1, x + w - 1, bottom - band + 1);

        // The band between the content and the tabs
        g.setColor(highlight());
        g.fillRect(x + 1, bottom - band + 2, w - 2, band - 2);

        // The line along the tabs, interrupted in front of the selected one
        // so that it looks joined to the content
        g.setColor(border());
        if (selectedIndex < 0) {
            g.drawLine(x, bottom, x + w - 1, bottom);
        } else {
            Rectangle selected = getTabBounds(selectedIndex, new Rectangle());
            int left = selected.x - 2 + (selectedIndex == 0 ? 1 : 0);
            g.drawLine(x, bottom, left, bottom);
            if (selected.x + selected.width < x + w - 2) {
                g.drawLine(selected.x + selected.width, bottom, x + w - 1, bottom);
            }
        }
    }
}
