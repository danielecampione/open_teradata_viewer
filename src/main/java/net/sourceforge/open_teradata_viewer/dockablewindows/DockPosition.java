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

/**
 * The places where a {@link DockableWindow} can be shown: along one of the
 * four sides of the main content, or in a window of its own.
 *
 * @author D. Campione
 *
 */
public enum DockPosition {

    TOP, LEFT, BOTTOM, RIGHT, FLOATING;

    /** @return Whether the position is one of the four sides. */
    public boolean isDocked() {
        return this != FLOATING;
    }

    /**
     * @return Whether the windows docked here are laid out one above the
     *         other with the main content, instead of one beside it.
     */
    public boolean isHorizontalEdge() {
        return this == TOP || this == BOTTOM;
    }

    /**
     * Returns the position with the given name.
     *
     * @param name The name, as returned by {@link #name()}.
     * @param defaultPosition The position to return if the name is not valid.
     * @return The position.
     */
    public static DockPosition fromName(String name, DockPosition defaultPosition) {
        if (name != null) {
            for (DockPosition position : values()) {
                if (position.name().equalsIgnoreCase(name.trim())) {
                    return position;
                }
            }
        }
        return defaultPosition;
    }
}
