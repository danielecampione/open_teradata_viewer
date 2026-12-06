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
import java.awt.LayoutManager;
import java.util.Objects;
import java.util.regex.Pattern;

import javax.swing.Icon;
import javax.swing.JPanel;

/**
 * A panel that can be docked along one side of the main content of the
 * application, or shown in a window of its own. The windows docked at the same
 * side share an area, where each one has a tab. The panel that hosts them is
 * the {@link DockableWindowPanel}.
 * <p>
 * Whatever changes in a window (its position, whether it is visible, its name,
 * its title or its icon) is notified with a property change event: the host
 * listens to them and updates itself.
 *
 * @author D. Campione
 *
 */
public class DockableWindow extends JPanel {

    private static final long serialVersionUID = 6410739826915364151L;

    /** The property fired when the window is shown or hidden. */
    public static final String ACTIVE_PROPERTY = "dockableWindowActive";

    /** The property fired when the name, the one on the tab, changes. */
    public static final String NAME_PROPERTY = "dockableWindowName";

    /** The property fired when the title, the one on the title bar, changes. */
    public static final String TITLE_PROPERTY = "dockableWindowTitle";

    /** The property fired when the icon changes. */
    public static final String ICON_PROPERTY = "dockableWindowIcon";

    /** The property fired when the position of the window changes. */
    public static final String POSITION_PROPERTY = "dockableWindowPosition";

    /**
     * What an identifier looks like: it becomes part of the name of the
     * settings that keep where the window is, so it has to be made of
     * characters that a name can have.
     */
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z][a-z0-9_]{0,39}");

    private DockPosition position = DockPosition.LEFT;
    private boolean active;
    private Component primaryComponent;
    private final String id;
    private String dockableWindowName;
    private String dockableWindowTitle;
    private transient Icon icon;

    /**
     * Creates a window that has no identifier, so its position is not kept
     * between one run and the next.
     *
     * @param name The name of the window, shown on its tab.
     * @param layout The layout manager of the window.
     */
    public DockableWindow(String name, LayoutManager layout) {
        this(null, name, layout);
    }

    /**
     * Creates a window.
     *
     * @param id The identifier of the window, that never changes and does not
     *        depend on the language: it tells the window apart when its
     *        position is kept. It is made of lowercase letters, digits and
     *        underscores, and starts with a letter. It can be
     *        <code>null</code> for a window that is not kept.
     * @param name The name of the window, shown on its tab.
     * @param layout The layout manager of the window.
     * @throws IllegalArgumentException If the identifier is not valid.
     */
    public DockableWindow(String id, String name, LayoutManager layout) {
        super(layout);
        if (id != null && !ID_PATTERN.matcher(id).matches()) {
            throw new IllegalArgumentException("Not a valid identifier: " + id);
        }
        this.id = id;
        dockableWindowName = name;
    }

    /**
     * @return The identifier of the window, or <code>null</code> if it has
     *         none.
     */
    public String getId() {
        return id;
    }

    /** @return The name of the window, shown on its tab. */
    public String getDockableWindowName() {
        return dockableWindowName;
    }

    /**
     * Changes the name of the window, shown on its tab and, if no title has
     * been set, on the title bar.
     *
     * @param name The new name.
     */
    public void setDockableWindowName(String name) {
        if (!Objects.equals(name, dockableWindowName)) {
            String old = dockableWindowName;
            dockableWindowName = name;
            firePropertyChange(NAME_PROPERTY, old, name);
        }
    }

    /**
     * @return The title of the window, shown on the title bar. It is the name
     *         of the window unless a title has been set.
     */
    public String getDockableWindowTitle() {
        return dockableWindowTitle != null ? dockableWindowTitle : dockableWindowName;
    }

    /**
     * Changes the title of the window.
     *
     * @param title The new title, or <code>null</code> to use the name.
     */
    public void setDockableWindowTitle(String title) {
        if (!Objects.equals(title, dockableWindowTitle)) {
            String old = dockableWindowTitle;
            dockableWindowTitle = title;
            firePropertyChange(TITLE_PROPERTY, old, title);
        }
    }

    /** @return The icon of the window. */
    public Icon getIcon() {
        return icon;
    }

    /**
     * Changes the icon of the window, shown on its tab.
     *
     * @param icon The new icon.
     */
    public void setIcon(Icon icon) {
        if (icon != this.icon) {
            Icon old = this.icon;
            this.icon = icon;
            firePropertyChange(ICON_PROPERTY, old, icon);
        }
    }

    /** @return Where the window is shown. */
    public DockPosition getPosition() {
        return position;
    }

    /**
     * Moves the window.
     *
     * @param newPosition The new position.
     */
    public void setPosition(DockPosition newPosition) {
        if (newPosition == null) {
            throw new IllegalArgumentException("The position cannot be null");
        }
        if (newPosition != position) {
            DockPosition old = position;
            position = newPosition;
            firePropertyChange(POSITION_PROPERTY, old, newPosition);
        }
    }

    /** @return Whether the window is shown. */
    public boolean isActive() {
        return active;
    }

    /**
     * Shows or hides the window.
     *
     * @param active Whether the window must be shown.
     */
    public void setActive(boolean active) {
        if (this.active != active) {
            this.active = active;
            firePropertyChange(ACTIVE_PROPERTY, !active, active);
        }
    }

    /**
     * Sets the component that receives the focus when the window is focused.
     *
     * @param primary The component.
     * @see #focusPrimaryComponent()
     */
    public void setPrimaryComponent(Component primary) {
        primaryComponent = primary;
    }

    /**
     * Gives the focus to the primary component of the window.
     *
     * @return Whether the focus is likely to be given to the component.
     * @see #setPrimaryComponent(Component)
     */
    public boolean focusPrimaryComponent() {
        return primaryComponent != null && primaryComponent.requestFocusInWindow();
    }

    @Override
    public String toString() {
        return "[DockableWindow: id=" + id + ", name=" + dockableWindowName + ", active=" + active + ", position=" + position + "]";
    }
}
