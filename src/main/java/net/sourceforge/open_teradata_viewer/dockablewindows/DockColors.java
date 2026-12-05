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

import javax.swing.UIManager;

/**
 * The colors shared by the parts of the docked windows.
 *
 * @author D. Campione
 *
 */
final class DockColors {

    private DockColors() {
    }

    /** @return The color of the lines around the docked windows. */
    static Color getBorderColor() {
        Color c = UIManager.getColor("TabbedPane.shadow");
        if (c == null) {
            c = UIManager.getColor("controlShadow");
        }
        return c != null ? c : Color.GRAY;
    }

    /**
     * Returns the two colors of the gradient of the title bar.
     *
     * @return The color at the top and the one at the bottom.
     */
    static Color[] getTitleGradient() {
        String laf = UIManager.getLookAndFeel().getClass().getName();
        if (laf.endsWith("WindowsLookAndFeel") || laf.endsWith("MetalLookAndFeel")) {
            return new Color[] { new Color(225, 233, 241), new Color(153, 180, 209) };
        }

        Color top = UIManager.getColor("TextField.selectionBackground");
        if (top == null) {
            top = UIManager.getColor("textHighlight");
        }
        if (top == null) {
            top = new Color(153, 180, 209);
        }
        return new Color[] { top, darker(top) };
    }

    /** @return The color of the text of the title bar. */
    static Color getTitleForeground() {
        String laf = UIManager.getLookAndFeel().getClass().getName();
        Color c = null;
        if (laf.endsWith("WindowsLookAndFeel") || laf.endsWith("MetalLookAndFeel")) {
            c = UIManager.getColor("Label.foreground");
        }
        if (c == null) {
            c = UIManager.getColor("TextField.selectionForeground");
        }
        if (c == null) {
            c = UIManager.getColor("textHighlightText");
        }
        if (c == null) {
            c = Color.BLACK;
        }
        // Some Look and Feels ignore a color that is a UIResource
        return new Color(c.getRed(), c.getGreen(), c.getBlue());
    }

    private static Color darker(Color c) {
        double factor = .85;
        return new Color((int) (c.getRed() * factor), (int) (c.getGreen() * factor), (int) (c.getBlue() * factor));
    }
}
