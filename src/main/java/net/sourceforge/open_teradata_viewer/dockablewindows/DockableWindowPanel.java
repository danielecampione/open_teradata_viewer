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
import java.awt.Component;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.JSplitPane;
import javax.swing.SwingUtilities;

import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * The panel that holds the main content of the application and the
 * {@link DockableWindow}s around it.
 * <p>
 * The windows at the left and at the right of the content take its whole
 * height, the ones at the top and at the bottom take the width that is left
 * between them. The windows that are docked at the same side share an area,
 * which is split from the content by a divider and can be minimized to a bar
 * with a button for each window.
 *
 * @author D. Campione
 *
 */
public class DockableWindowPanel extends JPanel implements PropertyChangeListener {

    private static final long serialVersionUID = 2437185920346174835L;

    /** The sides, from the innermost to the outermost one. */
    private static final DockPosition[] NESTING = { DockPosition.TOP, DockPosition.BOTTOM, DockPosition.LEFT,
            DockPosition.RIGHT };

    /** The places that the menu to move a window offers, in this order... */
    private static final DockPosition[] LOCATIONS = { DockPosition.LEFT, DockPosition.RIGHT, DockPosition.BOTTOM,
            DockPosition.TOP, DockPosition.FLOATING };

    /** ... and the keys of their names. */
    private static final String[] LOCATION_KEYS = { "dockable.dock_left", "dockable.dock_right",
            "dockable.dock_bottom", "dockable.dock_top", "dockable.dock_floating" };

    private final EnumMap<DockPosition, Side> sides = new EnumMap<>(DockPosition.class);
    private final transient List<DockableWindow> windows = new ArrayList<>();
    private final transient List<FloatingWindow> floatingWindows = new ArrayList<>();

    /**
     * Where the window of its own of each window was the last time it was
     * shown. It is kept when the window is docked again, so that it comes
     * back to the same place.
     */
    private final transient Map<DockableWindow, Rectangle> floatingBounds = new HashMap<>();

    public DockableWindowPanel() {
        super(new BorderLayout());
        Side previous = null;
        for (DockPosition position : NESTING) {
            Side side = new Side(position);
            side.setInner(previous != null ? previous : new JPanel(new BorderLayout()));
            sides.put(position, side);
            previous = side;
        }
        add(previous, BorderLayout.CENTER);
        setBorder(BorderFactory.createEmptyBorder(0, SwingUtil.scale(3), SwingUtil.scale(2), SwingUtil.scale(3)));
    }

    /**
     * Updates the windows that are not shown too. They are not reached when the
     * Look and Feel changes, as they are not in the window, and would come
     * back with the previous one.
     */
    @Override
    public void updateUI() {
        super.updateUI();
        // The list is not there yet while the panel is being built
        if (windows != null) {
            for (DockableWindow window : windows) {
                if (!window.isDisplayable()) {
                    SwingUtilities.updateComponentTreeUI(window);
                }
            }
        }
    }

    /**
     * Sets the main content, the one that the windows are docked around.
     *
     * @param content The component.
     */
    public void setContentPanel(Component content) {
        sides.get(NESTING[0]).setInner(content);
    }

    /**
     * Adds a window. It is shown now if it is active, or when it becomes
     * active.
     *
     * @param window The window.
     */
    public void addDockableWindow(DockableWindow window) {
        if (windows.contains(window)) {
            return;
        }
        if (window.getId() != null) {
            for (DockableWindow other : windows) {
                if (window.getId().equals(other.getId())) {
                    throw new IllegalArgumentException("There is already a window with the identifier " + window.getId());
                }
            }
        }
        windows.add(window);
        window.addPropertyChangeListener(this);
        if (window.isActive()) {
            attach(window);
        }
    }

    /**
     * Removes a window, that is not managed by this panel anymore.
     *
     * @param window The window.
     */
    public void removeDockableWindow(DockableWindow window) {
        if (windows.remove(window)) {
            window.removePropertyChangeListener(this);
            detach(window);
            floatingBounds.remove(window);
        }
    }

    /** @return All the windows, the hidden ones too. */
    public DockableWindow[] getDockableWindows() {
        return windows.toArray(new DockableWindow[0]);
    }

    /**
     * Returns whether there is a window shown at a side.
     *
     * @param position The side.
     * @return Whether there is a window shown at the side.
     */
    public boolean hasDockableWindows(DockPosition position) {
        return position.isDocked() && sides.get(position).group != null;
    }

    /**
     * Returns whether the windows of a side are shown, instead of being
     * minimized to a bar.
     *
     * @param position The side.
     * @return Whether the area of the windows is expanded.
     */
    public boolean isSideExpanded(DockPosition position) {
        return !sides.get(checkSide(position)).collapsed;
    }

    /**
     * Expands the area of the windows of a side, or minimizes it to a bar.
     * This can be done before the windows are added.
     *
     * @param position The side.
     * @param expanded Whether the area must be expanded.
     */
    public void setSideExpanded(DockPosition position, boolean expanded) {
        sides.get(checkSide(position)).setCollapsed(!expanded);
    }

    /**
     * Returns the size of the area of the windows of a side, that is its
     * height for the top and the bottom and its width for the left and the
     * right.
     *
     * @param position The side.
     * @return The size, in pixels.
     */
    public int getWindowSize(DockPosition position) {
        return sides.get(checkSide(position)).windowSize;
    }

    /**
     * Changes the size of the area of the windows of a side.
     *
     * @param position The side.
     * @param size The size, in pixels.
     * @see #getWindowSize(DockPosition)
     */
    public void setWindowSize(DockPosition position, int size) {
        sides.get(checkSide(position)).setWindowSize(size);
    }

    /**
     * Shows a window: its area is expanded and its tab is selected.
     *
     * @param window The window.
     * @param focus Whether the window must get the focus.
     */
    public void selectWindow(DockableWindow window, boolean focus) {
        if (window.getPosition() == DockPosition.FLOATING) {
            for (FloatingWindow floating : floatingWindows) {
                if (floating.getDockableWindow() == window) {
                    floating.toFront();
                }
            }
        } else {
            Side side = sides.get(window.getPosition());
            if (side.group != null && side.group.indexOf(window) >= 0) {
                side.setCollapsed(false);
                side.group.selectWindow(window);
            }
        }
        if (focus) {
            SwingUtilities.invokeLater(window::focusPrimaryComponent);
        }
    }

    /**
     * Gives the focus to the selected window of a side. The area of the
     * windows is expanded first if it was minimized.
     *
     * @param position The side.
     * @return Whether there are windows docked at the side.
     */
    public boolean focusDockableWindowGroup(DockPosition position) {
        Side side = sides.get(checkSide(position));
        if (side.group == null) {
            return false;
        }
        side.setCollapsed(false);
        DockableWindow selected = side.group.getSelectedWindow();
        if (selected != null) {
            // The area may have been minimized a moment ago, so its
            // components are not laid out yet
            SwingUtilities.invokeLater(selected::focusPrimaryComponent);
        }
        return true;
    }

    /**
     * Returns the side whose windows have the focus.
     *
     * @return The side, or <code>null</code> if the focus is not in a window
     *         docked at a side (it is in the main content, in a window of its
     *         own, or in no component of this application).
     */
    public DockPosition getFocusedDockableWindowGroup() {
        Component owner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        return owner == null ? null : getDockPositionOf(owner);
    }

    /**
     * Returns the side where a component is, if it is inside a window docked
     * there.
     *
     * @param component The component.
     * @return The side, or <code>null</code> if the component is not inside a
     *         window docked at a side of this panel.
     */
    public DockPosition getDockPositionOf(Component component) {
        Component group = SwingUtilities.getAncestorOfClass(DockableWindowGroup.class, component);
        if (group != null) {
            for (Side side : sides.values()) {
                if (side.group == group) {
                    return side.position;
                }
            }
        }
        return null;
    }

    /**
     * Returns where the windows are and how big their areas are, to keep it
     * until the next run. Only the windows that have an identifier are
     * included. The names of the settings are made by
     * {@link DockLayoutSettings}, and every one of them begins with
     * {@link DockLayoutSettings#PREFIX}.
     *
     * @return The values of the settings, by name.
     * @see #restoreLayout(Map)
     */
    public Map<String, String> saveLayout() {
        Map<String, String> values = new LinkedHashMap<>();
        for (DockableWindow window : windows) {
            String id = window.getId();
            if (id == null) {
                continue;
            }
            values.put(DockLayoutSettings.windowKey(id, DockLayoutSettings.ACTIVE), String.valueOf(window.isActive()));
            values.put(DockLayoutSettings.windowKey(id, DockLayoutSettings.POSITION), window.getPosition().name());
            Rectangle bounds = floatingBounds.get(window);
            if (bounds != null) {
                values.put(DockLayoutSettings.windowKey(id, DockLayoutSettings.FLOATING_BOUNDS),
                        DockLayoutSettings.formatBounds(bounds));
            }
        }
        for (DockPosition position : NESTING) {
            Side side = sides.get(position);
            values.put(DockLayoutSettings.sideKey(position, DockLayoutSettings.EXPANDED), String.valueOf(!side.collapsed));
            values.put(DockLayoutSettings.sideKey(position, DockLayoutSettings.SIZE),
                    String.valueOf(DockLayoutSettings.toLogicalSize(side.windowSize, SwingUtil.DPI_SCALE)));
        }
        return values;
    }

    /**
     * Puts the windows where they were. The windows that are managed by this
     * panel have to be added before; what is not in the values, or is not
     * valid, is left as it is. It can be done before the window that holds
     * the panel is shown: a window of its own is shown when its owner is.
     *
     * @param values The values of the settings, by name, as returned by
     *        {@link #saveLayout()}.
     */
    public void restoreLayout(Map<String, String> values) {
        // The windows first: moving or showing a window expands its side, and
        // the sides are set last so that a side that was minimized stays so
        for (DockableWindow window : new ArrayList<>(windows)) {
            String id = window.getId();
            if (id == null) {
                continue;
            }
            Rectangle bounds = DockLayoutSettings
                    .parseBounds(values.get(DockLayoutSettings.windowKey(id, DockLayoutSettings.FLOATING_BOUNDS)));
            if (bounds != null) {
                floatingBounds.put(window, bounds);
            }
            DockPosition position = DockPosition
                    .fromName(values.get(DockLayoutSettings.windowKey(id, DockLayoutSettings.POSITION)), null);
            if (position != null) {
                window.setPosition(position);
            }
            Boolean active = DockLayoutSettings
                    .parseBoolean(values.get(DockLayoutSettings.windowKey(id, DockLayoutSettings.ACTIVE)));
            if (active != null) {
                window.setActive(active);
            }
        }
        for (DockPosition position : NESTING) {
            Integer size = DockLayoutSettings.parseSize(values.get(DockLayoutSettings.sideKey(position, DockLayoutSettings.SIZE)));
            if (size != null) {
                setWindowSize(position, DockLayoutSettings.toPixelSize(size, SwingUtil.DPI_SCALE));
            }
            Boolean expanded = DockLayoutSettings
                    .parseBoolean(values.get(DockLayoutSettings.sideKey(position, DockLayoutSettings.EXPANDED)));
            if (expanded != null) {
                setSideExpanded(position, expanded);
            }
        }
    }

    /** Refreshes the texts that depend on the language. */
    public void refreshLanguage() {
        for (Side side : sides.values()) {
            if (side.group != null) {
                side.group.refreshLanguage();
            }
        }
        for (FloatingWindow floating : floatingWindows) {
            floating.refreshLanguage();
        }
    }

    /**
     * Creates the menu to move a window: it is shown with a right click on
     * the tab of the window, on its title bar (when it is docked and when it
     * is not) and on its button when it is minimized.
     */
    JPopupMenu createPopupMenu(DockableWindow window) {
        LanguageManager langManager = LanguageManager.getInstance();
        JPopupMenu popup = new JPopupMenu();
        JMenu location = new JMenu(langManager.getString("dockable.dock_location"));
        for (JRadioButtonMenuItem item : createLocationItems(window)) {
            location.add(item);
        }
        popup.add(location);
        popup.addSeparator();
        JMenuItem close = new JMenuItem(langManager.getString("dockable.close"));
        close.addActionListener(e -> window.setActive(false));
        popup.add(close);
        return popup;
    }

    /**
     * Creates the menu with the places where a window can be, with the one
     * where it is now selected: it is shown by the button of the title bar of
     * a window that is not docked.
     */
    JPopupMenu createLocationPopupMenu(DockableWindow window) {
        JPopupMenu popup = new JPopupMenu();
        for (JRadioButtonMenuItem item : createLocationItems(window)) {
            popup.add(item);
        }
        return popup;
    }

    /** Creates the items that move a window, one for each place. */
    private static List<JRadioButtonMenuItem> createLocationItems(DockableWindow window) {
        LanguageManager langManager = LanguageManager.getInstance();
        ButtonGroup group = new ButtonGroup();
        List<JRadioButtonMenuItem> items = new ArrayList<>();
        for (int i = 0; i < LOCATIONS.length; i++) {
            DockPosition position = LOCATIONS[i];
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(langManager.getString(LOCATION_KEYS[i]),
                    window.getPosition() == position);
            item.addActionListener(e -> window.setPosition(position));
            group.add(item);
            items.add(item);
        }
        return items;
    }

    private static DockPosition checkSide(DockPosition position) {
        if (!position.isDocked()) {
            throw new IllegalArgumentException("Not a side: " + position);
        }
        return position;
    }

    @Override
    public void propertyChange(PropertyChangeEvent e) {
        if (!(e.getSource() instanceof DockableWindow) || e.getPropertyName() == null) {
            return;
        }
        DockableWindow window = (DockableWindow) e.getSource();
        switch (e.getPropertyName()) {
            case DockableWindow.ACTIVE_PROPERTY:
                if (window.isActive()) {
                    attach(window);
                    selectWindow(window, false);
                } else {
                    detach(window);
                }
                break;
            case DockableWindow.POSITION_PROPERTY:
                if (window.isActive()) {
                    detach(window);
                    attach(window);
                    selectWindow(window, false);
                }
                break;
            case DockableWindow.NAME_PROPERTY:
            case DockableWindow.TITLE_PROPERTY:
            case DockableWindow.ICON_PROPERTY:
                refresh(window);
                break;
            default:
                break;
        }
    }

    /** Shows a window, in the position that it has. */
    private void attach(DockableWindow window) {
        if (isAttached(window)) {
            return;
        }
        if (window.getPosition() == DockPosition.FLOATING) {
            Window owner = SwingUtilities.getWindowAncestor(this);
            FloatingWindow floating = new FloatingWindow(owner, this, window, floatingBounds.get(window),
                    getScreens(), bounds -> floatingBounds.put(window, bounds));
            floatingWindows.add(floating);
            if (owner == null || owner.isShowing()) {
                floating.open();
            } else {
                openWhenShown(owner, floating);
            }
        } else {
            sides.get(window.getPosition()).addWindow(window);
        }
    }

    /**
     * Shows a window of its own when its owner is shown: if it was shown
     * before, it would appear alone, while the application is starting.
     */
    private static void openWhenShown(Window owner, FloatingWindow floating) {
        owner.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                owner.removeComponentListener(this);
                floating.open();
            }
        });
    }

    /** @return The bounds of the screens, none if they cannot be known. */
    private static Rectangle[] getScreens() {
        if (GraphicsEnvironment.isHeadless()) {
            return new Rectangle[0];
        }
        GraphicsDevice[] devices = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        Rectangle[] screens = new Rectangle[devices.length];
        for (int i = 0; i < devices.length; i++) {
            screens[i] = devices[i].getDefaultConfiguration().getBounds();
        }
        return screens;
    }

    /** Takes a window away from where it is shown, if it is shown. */
    private void detach(DockableWindow window) {
        for (Side side : sides.values()) {
            if (side.removeWindow(window)) {
                return;
            }
        }
        for (Iterator<FloatingWindow> it = floatingWindows.iterator(); it.hasNext();) {
            FloatingWindow floating = it.next();
            if (floating.getDockableWindow() == window) {
                floating.release();
                it.remove();
                return;
            }
        }
    }

    private boolean isAttached(DockableWindow window) {
        for (Side side : sides.values()) {
            if (side.group != null && side.group.indexOf(window) >= 0) {
                return true;
            }
        }
        for (FloatingWindow floating : floatingWindows) {
            if (floating.getDockableWindow() == window) {
                return true;
            }
        }
        return false;
    }

    /** Shows again the name, the icon and the title of a window. */
    private void refresh(DockableWindow window) {
        for (Side side : sides.values()) {
            if (side.group != null && side.group.indexOf(window) >= 0) {
                side.group.refresh(window);
                side.refreshStrip();
                return;
            }
        }
        for (FloatingWindow floating : floatingWindows) {
            if (floating.getDockableWindow() == window) {
                floating.refreshTitle();
            }
        }
    }

    /**
     * One side of the main content. It holds what is inside it, that is the
     * next side or the main content, and the windows that are docked at the
     * side, if there are any: they are beside the content (with a divider
     * between them) or, if they are minimized, there is just their bar.
     */
    private final class Side extends JPanel {

        private static final long serialVersionUID = 1658204739150238817L;

        private final DockPosition position;
        private Component inner;
        private DockableWindowGroup group;
        private DockStrip strip;
        private DockSplitPane splitPane;
        private boolean collapsed;
        private int windowSize;
        private boolean sizePending;

        Side(DockPosition position) {
            super(new BorderLayout());
            this.position = position;
            windowSize = SwingUtil.scale(position.isHorizontalEdge() ? 190 : 260);
        }

        void setInner(Component inner) {
            this.inner = inner;
            rebuild();
        }

        void addWindow(DockableWindow window) {
            boolean first = group == null;
            if (first) {
                group = new DockableWindowGroup(DockableWindowPanel.this, position);
                strip = new DockStrip(DockableWindowPanel.this, position);
            }
            group.addWindow(window);
            refreshStrip();
            if (first) {
                rebuild();
            }
        }

        /** @return Whether the window was at this side. */
        boolean removeWindow(DockableWindow window) {
            if (group == null || !group.removeWindow(window)) {
                return false;
            }
            if (group.getWindowCount() == 0) {
                group = null;
                strip = null;
                splitPane = null;
                rebuild();
            } else {
                refreshStrip();
            }
            return true;
        }

        void refreshStrip() {
            if (strip != null) {
                strip.refresh(group.getWindows());
            }
        }

        void setCollapsed(boolean collapsed) {
            if (this.collapsed != collapsed) {
                this.collapsed = collapsed;
                if (group != null) {
                    rebuild();
                }
            }
        }

        void setWindowSize(int size) {
            windowSize = Math.max(size, 0);
            if (splitPane != null) {
                sizePending = true;
                splitPane.revalidate();
            }
        }

        private boolean windowFirst() {
            return position == DockPosition.TOP || position == DockPosition.LEFT;
        }

        private String edge() {
            switch (position) {
                case TOP:
                    return BorderLayout.NORTH;
                case LEFT:
                    return BorderLayout.WEST;
                case RIGHT:
                    return BorderLayout.EAST;
                default:
                    return BorderLayout.SOUTH;
            }
        }

        private void rebuild() {
            removeAll();
            if (group == null) {
                add(inner, BorderLayout.CENTER);
            } else if (collapsed) {
                add(strip, edge());
                add(inner, BorderLayout.CENTER);
            } else {
                ensureSplitPane();
                add(splitPane, BorderLayout.CENTER);
                sizePending = true;
            }
            revalidate();
            repaint();
        }

        private void ensureSplitPane() {
            boolean windowFirst = windowFirst();
            if (splitPane == null) {
                int orientation = position.isHorizontalEdge() ? JSplitPane.VERTICAL_SPLIT
                        : JSplitPane.HORIZONTAL_SPLIT;
                splitPane = new DockSplitPane(orientation, windowFirst ? group : inner, windowFirst ? inner : group,
                        this::applyPendingSize, this::rememberWindowSize);
                splitPane.setResizeWeight(windowFirst ? 0d : 1d);
                return;
            }
            // The content was moved out of the split pane when the windows
            // were minimized (or it has been replaced)
            if (windowFirst) {
                if (position.isHorizontalEdge() ? splitPane.getBottomComponent() != inner
                        : splitPane.getRightComponent() != inner) {
                    splitPane.setRightComponent(inner);
                }
            } else {
                if (splitPane.getLeftComponent() != inner) {
                    splitPane.setLeftComponent(inner);
                }
            }
        }

        private int splitSize() {
            return position.isHorizontalEdge() ? splitPane.getHeight() : splitPane.getWidth();
        }

        /**
         * Gives the area of the windows its size. It has to be done when the
         * size of the split pane is known, so it is the split pane that asks
         * for it, each time it is laid out.
         */
        private void applyPendingSize() {
            if (!sizePending || splitPane == null) {
                return;
            }
            int total = splitSize();
            if (total <= 0) {
                return;
            }
            sizePending = false;
            int location = windowFirst() ? windowSize : total - splitPane.getDividerSize() - windowSize;
            int min = splitPane.getMinimumDividerLocation();
            int max = splitPane.getMaximumDividerLocation();
            if (max >= min) {
                location = Math.max(min, Math.min(max, location));
            }
            splitPane.setDividerLocation(location);
        }

        /** The user has moved the divider: that is the size to keep. */
        private void rememberWindowSize() {
            int location = splitPane.getDividerLocation();
            windowSize = Math.max(windowFirst() ? location : splitSize() - splitPane.getDividerSize() - location, 0);
        }

        @Override
        public void updateUI() {
            super.updateUI();
            // The parts that are not shown (the windows when they are
            // minimized, the bar when they are not) are not reached when the
            // components of the window are updated. Nothing is set yet when
            // the side is being created
            if (splitPane != null && !splitPane.isDisplayable()) {
                SwingUtilities.updateComponentTreeUI(splitPane);
            }
            if (group != null && !group.isDisplayable()) {
                SwingUtilities.updateComponentTreeUI(group);
            }
            if (strip != null && !strip.isDisplayable()) {
                SwingUtilities.updateComponentTreeUI(strip);
            }
        }
    }
}
