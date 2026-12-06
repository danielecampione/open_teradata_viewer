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

import java.awt.Rectangle;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * How the layout of the {@link DockableWindowPanel} is written to the settings
 * of the user and read back: the names of the settings and the way their
 * values are written. There is nothing here that depends on the user
 * interface, so that it can be tested alone.
 * <p>
 * The settings of a window are named
 * <code>dock_window_&lt;id&gt;_&lt;property&gt;</code> and the ones of a side
 * <code>dock_side_&lt;side&gt;_&lt;property&gt;</code>. A value that is not
 * valid is read as if it was not there, so a file edited by hand never gets in
 * the way.
 *
 * @author D. Campione
 *
 */
public final class DockLayoutSettings {

    /** The beginning of the name of every setting of the layout. */
    public static final String PREFIX = "dock_";

    /** The property of a window: whether it is shown. */
    public static final String ACTIVE = "active";

    /** The property of a window: where it is shown. */
    public static final String POSITION = "position";

    /** The property of a window: where and how big its own window was. */
    public static final String FLOATING_BOUNDS = "floating_bounds";

    /** The property of a side: whether its windows are shown or minimized. */
    public static final String EXPANDED = "expanded";

    /** The property of a side: the size of the area of its windows. */
    public static final String SIZE = "size";

    /** The smallest size of the area of the windows of a side that is kept. */
    static final int MIN_SIZE = 1;

    /** The largest size of the area of the windows of a side that is kept. */
    static final int MAX_SIZE = 5000;

    /** The smallest window that is kept, when it is a window of its own. */
    static final int MIN_WIDTH = 100;
    static final int MIN_HEIGHT = 60;

    /** The largest window that is kept, when it is a window of its own. */
    static final int MAX_EXTENT = 20000;

    /** The largest distance from the origin that is kept for a window. */
    static final int MAX_COORDINATE = 100000;

    /**
     * The part of a window that has to be on a screen for the user to be able
     * to move it: the top of the window, where its title bar is.
     */
    static final int GRAB_HEIGHT = 30;
    static final int MIN_GRAB_WIDTH = 100;
    static final int MIN_GRAB_HEIGHT = 20;

    private static final Pattern BOUNDS = Pattern.compile("\\s*(-?\\d+)\\s*,\\s*(-?\\d+)\\s*,\\s*(\\d+)\\s*,\\s*(\\d+)\\s*");

    private DockLayoutSettings() {
    }

    /**
     * @param id The identifier of the window.
     * @param property One of the properties of a window.
     * @return The name of the setting.
     */
    public static String windowKey(String id, String property) {
        return PREFIX + "window_" + id + "_" + property;
    }

    /**
     * @param side The side.
     * @param property One of the properties of a side.
     * @return The name of the setting.
     */
    public static String sideKey(DockPosition side, String property) {
        return PREFIX + "side_" + side.name().toLowerCase(Locale.ROOT) + "_" + property;
    }

    /**
     * Writes the place and the size of a window of its own.
     *
     * @param bounds The bounds.
     * @return The value: <code>x,y,width,height</code>.
     */
    public static String formatBounds(Rectangle bounds) {
        return bounds.x + "," + bounds.y + "," + bounds.width + "," + bounds.height;
    }

    /**
     * Reads the place and the size of a window of its own.
     *
     * @param value The value, as written by {@link #formatBounds(Rectangle)}.
     * @return The bounds, or <code>null</code> if the value is missing or is
     *         not a place and a size that make sense (a window that is too
     *         small or too big, or farther than any screen can be).
     */
    public static Rectangle parseBounds(String value) {
        if (value == null) {
            return null;
        }
        Matcher matcher = BOUNDS.matcher(value);
        if (!matcher.matches()) {
            return null;
        }
        try {
            int x = Integer.parseInt(matcher.group(1));
            int y = Integer.parseInt(matcher.group(2));
            int width = Integer.parseInt(matcher.group(3));
            int height = Integer.parseInt(matcher.group(4));
            if (width < MIN_WIDTH || width > MAX_EXTENT || height < MIN_HEIGHT || height > MAX_EXTENT
                    || Math.abs(x) > MAX_COORDINATE || Math.abs(y) > MAX_COORDINATE) {
                return null;
            }
            return new Rectangle(x, y, width, height);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Tells whether a window of its own can be shown where it was: the
     * monitors may be different since the last run, and a window that is out
     * of every screen cannot be moved back.
     *
     * @param bounds The bounds the window had.
     * @param screens The bounds of the screens; if there is none (it cannot
     *        be known) the window is accepted.
     * @return Whether enough of the top of the window is on a screen.
     */
    public static boolean isOnScreen(Rectangle bounds, Rectangle[] screens) {
        if (screens == null || screens.length == 0) {
            return true;
        }
        Rectangle top = new Rectangle(bounds.x, bounds.y, bounds.width, GRAB_HEIGHT);
        for (Rectangle screen : screens) {
            Rectangle visible = top.intersection(screen);
            if (visible.width >= MIN_GRAB_WIDTH && visible.height >= MIN_GRAB_HEIGHT) {
                return true;
            }
        }
        return false;
    }

    /**
     * Reads a boolean.
     *
     * @param value The value.
     * @return <code>true</code> or <code>false</code> if the value says so,
     *         <code>null</code> for anything else.
     */
    public static Boolean parseBoolean(String value) {
        if (value != null) {
            String trimmed = value.trim();
            if ("true".equalsIgnoreCase(trimmed)) {
                return Boolean.TRUE;
            }
            if ("false".equalsIgnoreCase(trimmed)) {
                return Boolean.FALSE;
            }
        }
        return null;
    }

    /**
     * Reads the size of the area of the windows of a side.
     *
     * @param value The value.
     * @return The size, or <code>null</code> if the value is missing or is
     *         not a size that makes sense.
     */
    public static Integer parseSize(String value) {
        if (value == null) {
            return null;
        }
        try {
            int size = Integer.parseInt(value.trim());
            return size >= MIN_SIZE && size <= MAX_SIZE ? Integer.valueOf(size) : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Converts a size in pixels to the one that is kept: it does not depend
     * on the scale of the screen, so a size is the same on a screen that is
     * scaled differently.
     *
     * @param pixels The size in pixels.
     * @param scale The scale of the interface.
     * @return The size that is kept.
     */
    public static int toLogicalSize(int pixels, float scale) {
        return Math.round(pixels / (scale > 0 ? scale : 1f));
    }

    /**
     * Converts a size that was kept to pixels.
     *
     * @param logical The size that was kept.
     * @param scale The scale of the interface.
     * @return The size in pixels.
     */
    public static int toPixelSize(int logical, float scale) {
        return Math.round(logical * (scale > 0 ? scale : 1f));
    }
}
