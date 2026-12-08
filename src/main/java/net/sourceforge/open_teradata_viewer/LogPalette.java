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

import java.awt.Color;

/**
 * The colors of the messages of the log, for a light and for a dark
 * background.
 * <p>
 * The callers of the log pass the color of a message, and only two colors are
 * in use: the ones of a normal message and of a warning, as they look on a
 * light background ({@link #DEFAULT_LIGHT} and {@link #WARNING_LIGHT}). The
 * log recognizes them with {@link #kindOf(Color)} and shows them with the
 * colors of {@link #foreground(Kind, boolean)} that are readable on the
 * background in use, so a message keeps its meaning with every Look and Feel.
 * Any other color is shown as it is.
 *
 * @author D. Campione
 *
 */
public final class LogPalette {

    /** The kinds of message that have a color of their own. */
    public enum Kind {

        /** A normal message. */
        DEFAULT,

        /** A warning. */
        WARNING,

        /** A message in a color that is not one of the above. */
        CUSTOM
    }

    /** The color of a normal message on a light background. */
    public static final Color DEFAULT_LIGHT = Color.DARK_GRAY;

    /** The color of a warning on a light background. */
    public static final Color WARNING_LIGHT = Color.RED;

    /** The color of a normal message on a dark background. */
    public static final Color DEFAULT_DARK = new Color(0xc0c0c0);

    /** The color of a warning on a dark background. */
    public static final Color WARNING_DARK = new Color(0xff8080);

    private LogPalette() {
    }

    /**
     * Returns whether text is shown on a dark background, given the colors
     * that the Look and Feel gives to a text component.
     * <p>
     * The foreground is what tells it: whatever the background is, the Look
     * and Feel chooses a foreground that can be read on it, so a background
     * that is darker than its foreground is a dark one. The colors of a label
     * would not do, because some skins have dark panels, and so labels with a
     * light foreground, but light text components.
     *
     * @param background The background of the text component.
     * @param foreground The foreground of the text component. It may be
     *        <code>null</code>.
     * @return <code>true</code> if the background is a dark one.
     */
    public static boolean isDark(Color background, Color foreground) {
        if (background == null) {
            return false;
        }

        int backgroundBrightness = brightness(background);
        if (foreground != null) {
            int foregroundBrightness = brightness(foreground);
            if (foregroundBrightness != backgroundBrightness) {
                return backgroundBrightness < foregroundBrightness;
            }
        }

        // No foreground to compare with, or the same brightness: only the
        // background can tell
        return backgroundBrightness < 128;
    }

    /**
     * Returns the kind of a message from the color it was printed with.
     *
     * @param color The color, or <code>null</code> for a normal message.
     * @return The kind of the message.
     */
    public static Kind kindOf(Color color) {
        if (color == null || color.equals(DEFAULT_LIGHT)) {
            return Kind.DEFAULT;
        }
        if (color.equals(WARNING_LIGHT)) {
            return Kind.WARNING;
        }
        return Kind.CUSTOM;
    }

    /**
     * Returns the color to show a kind of message in.
     *
     * @param kind The kind of the message. It can't be {@link Kind#CUSTOM},
     *        whose color is the one it was printed with.
     * @param dark Whether the background is a dark one.
     * @return The color.
     * @throws IllegalArgumentException If the kind is {@link Kind#CUSTOM}.
     */
    public static Color foreground(Kind kind, boolean dark) {
        switch (kind) {
            case DEFAULT :
                return dark ? DEFAULT_DARK : DEFAULT_LIGHT;
            case WARNING :
                return dark ? WARNING_DARK : WARNING_LIGHT;
            default :
                throw new IllegalArgumentException("No color of its own: " + kind);
        }
    }

    /**
     * Returns how bright a color looks, from 0 (black) to 255 (white), with
     * the weights of the three components that the eye gives them.
     *
     * @param c The color.
     * @return The brightness.
     */
    private static int brightness(Color c) {
        return (c.getRed() * 299 + c.getGreen() * 587 + c.getBlue() * 114) / 1000;
    }
}
