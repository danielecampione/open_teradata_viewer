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

import java.util.function.Predicate;

/**
 * Where the focus goes when the user asks for the windows at one side of the
 * focused component: to the windows docked at a side, to the main content (the
 * editor), or nowhere.
 * <p>
 * Each direction has a near side (the one it points at) and a far side (the
 * opposite one). From the main content, or from a side that is not on the same
 * axis, the focus goes to the near side, or to the far one if there are no
 * windows at the near one. From the near side it goes to the far side, if
 * there are windows there, and back to the main content otherwise. From the
 * far side it goes back to the main content.
 *
 * @author D. Campione
 *
 */
public final class FocusMove {

    /** The directions that the focus can be moved to. */
    public enum Direction {

        LEFT(DockPosition.LEFT, DockPosition.RIGHT), RIGHT(DockPosition.RIGHT, DockPosition.LEFT),
        UP(DockPosition.TOP, DockPosition.BOTTOM), DOWN(DockPosition.BOTTOM, DockPosition.TOP);

        private final DockPosition near;
        private final DockPosition far;

        Direction(DockPosition near, DockPosition far) {
            this.near = near;
            this.far = far;
        }
    }

    /** The focus stays where it is. */
    public static final FocusMove NONE = new FocusMove(null, false);

    /** The focus goes to the main content. */
    public static final FocusMove CONTENT = new FocusMove(null, true);

    private final DockPosition side;
    private final boolean content;

    private FocusMove(DockPosition side, boolean content) {
        this.side = side;
        this.content = content;
    }

    /**
     * @param side The side whose windows get the focus.
     * @return The move to the windows docked at the side.
     */
    public static FocusMove toSide(DockPosition side) {
        if (side == null || !side.isDocked()) {
            throw new IllegalArgumentException("Not a side: " + side);
        }
        return new FocusMove(side, false);
    }

    /**
     * Decides where the focus goes.
     *
     * @param direction The direction asked for.
     * @param focused The side whose windows have the focus, or
     *        <code>null</code> if the focus is in the main content or
     *        elsewhere.
     * @param hasWindows Tells whether there are windows docked at a side.
     * @return The move.
     */
    public static FocusMove from(Direction direction, DockPosition focused, Predicate<DockPosition> hasWindows) {
        if (focused == direction.near) {
            return hasWindows.test(direction.far) ? toSide(direction.far) : CONTENT;
        }
        if (focused == direction.far) {
            return CONTENT;
        }
        if (hasWindows.test(direction.near)) {
            return toSide(direction.near);
        }
        return hasWindows.test(direction.far) ? toSide(direction.far) : NONE;
    }

    /** @return Whether the focus stays where it is. */
    public boolean isNone() {
        return side == null && !content;
    }

    /** @return Whether the focus goes to the main content. */
    public boolean isContent() {
        return content;
    }

    /**
     * @return The side whose windows get the focus, or <code>null</code> if
     *         the focus goes elsewhere.
     */
    public DockPosition getSide() {
        return side;
    }

    @Override
    public String toString() {
        return isNone() ? "none" : content ? "content" : side.name();
    }
}
