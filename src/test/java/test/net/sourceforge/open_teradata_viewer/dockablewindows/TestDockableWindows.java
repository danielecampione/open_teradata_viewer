/*
 * Open Teradata Viewer ( test dockable windows )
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

package test.net.sourceforge.open_teradata_viewer.dockablewindows;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.beans.PropertyChangeEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.UIManager;

import org.junit.jupiter.api.Test;

import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindow;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindowPanel;

/**
 *
 *
 * @author D. Campione
 *
 */
public class TestDockableWindows {

    private static DockableWindow newWindow() {
        return new DockableWindow("Console", new BorderLayout());
    }

    /** Collects the property changes of a window, as "name:old>new". */
    private static List<String> record(DockableWindow window) {
        List<String> changes = new ArrayList<>();
        window.addPropertyChangeListener(e -> {
            if (isWindowProperty(e)) {
                changes.add(e.getPropertyName() + ":" + e.getOldValue() + ">" + e.getNewValue());
            }
        });
        return changes;
    }

    private static boolean isWindowProperty(PropertyChangeEvent e) {
        return e.getPropertyName() != null && e.getPropertyName().startsWith("dockableWindow");
    }

    @Test
    public void positionsAreFoundByNameWhateverTheCase() {
        assertSame(DockPosition.BOTTOM, DockPosition.fromName("bottom", DockPosition.TOP));
        assertSame(DockPosition.FLOATING, DockPosition.fromName(" Floating ", DockPosition.TOP));
        assertSame(DockPosition.LEFT, DockPosition.fromName("LEFT", null));
    }

    @Test
    public void anUnknownPositionNameGivesTheDefault() {
        assertSame(DockPosition.TOP, DockPosition.fromName("middle", DockPosition.TOP));
        assertSame(DockPosition.TOP, DockPosition.fromName("", DockPosition.TOP));
        assertSame(DockPosition.RIGHT, DockPosition.fromName(null, DockPosition.RIGHT));
        assertNull(DockPosition.fromName(null, null));
    }

    @Test
    public void onlyTheFourSidesAreDocked() {
        assertTrue(DockPosition.TOP.isDocked());
        assertTrue(DockPosition.LEFT.isDocked());
        assertTrue(DockPosition.BOTTOM.isDocked());
        assertTrue(DockPosition.RIGHT.isDocked());
        assertFalse(DockPosition.FLOATING.isDocked());
    }

    @Test
    public void onlyTheTopAndTheBottomAreHorizontalEdges() {
        assertTrue(DockPosition.TOP.isHorizontalEdge());
        assertTrue(DockPosition.BOTTOM.isHorizontalEdge());
        assertFalse(DockPosition.LEFT.isHorizontalEdge());
        assertFalse(DockPosition.RIGHT.isHorizontalEdge());
        assertFalse(DockPosition.FLOATING.isHorizontalEdge());
    }

    @Test
    public void aNewWindowIsHiddenAtTheLeft() {
        DockableWindow window = newWindow();
        assertFalse(window.isActive());
        assertSame(DockPosition.LEFT, window.getPosition());
        assertEquals("Console", window.getDockableWindowName());
    }

    @Test
    public void theTitleIsTheNameUnlessOneIsSet() {
        DockableWindow window = newWindow();
        assertEquals("Console", window.getDockableWindowTitle());
        window.setDockableWindowTitle("Output");
        assertEquals("Output", window.getDockableWindowTitle());
        assertEquals("Console", window.getDockableWindowName());
        window.setDockableWindowTitle(null);
        assertEquals("Console", window.getDockableWindowTitle());
    }

    @Test
    public void everyChangeOfAWindowIsNotified() {
        DockableWindow window = newWindow();
        List<String> changes = record(window);
        Icon icon = UIManager.getIcon("OptionPane.informationIcon");

        window.setActive(true);
        window.setPosition(DockPosition.BOTTOM);
        window.setDockableWindowName("Output");
        window.setDockableWindowTitle("Title");
        window.setIcon(icon);

        assertEquals(5, changes.size());
        assertEquals("dockableWindowActive:false>true", changes.get(0));
        assertEquals("dockableWindowPosition:LEFT>BOTTOM", changes.get(1));
        assertEquals("dockableWindowName:Console>Output", changes.get(2));
        assertEquals("dockableWindowTitle:null>Title", changes.get(3));
        assertTrue(changes.get(4).startsWith("dockableWindowIcon:null>"));
    }

    @Test
    public void nothingIsNotifiedIfNothingChanges() {
        DockableWindow window = newWindow();
        window.setActive(true);
        window.setPosition(DockPosition.RIGHT);
        window.setDockableWindowName("Output");
        List<String> changes = record(window);

        window.setActive(true);
        window.setPosition(DockPosition.RIGHT);
        window.setDockableWindowName("Output");
        window.setDockableWindowTitle(null);
        window.setIcon(null);

        assertTrue(changes.isEmpty());
    }

    @Test
    public void aWindowCannotHaveNoPosition() {
        assertThrows(IllegalArgumentException.class, () -> newWindow().setPosition(null));
    }

    @Test
    public void withoutAPrimaryComponentTheFocusIsNotTaken() {
        assertFalse(newWindow().focusPrimaryComponent());
    }

    @Test
    public void theAreaOfASideCanBeSetBeforeItHasWindows() {
        DockableWindowPanel panel = new DockableWindowPanel();
        panel.setSideExpanded(DockPosition.BOTTOM, false);
        panel.setWindowSize(DockPosition.RIGHT, 321);
        assertFalse(panel.isSideExpanded(DockPosition.BOTTOM));
        assertTrue(panel.isSideExpanded(DockPosition.TOP));
        assertEquals(321, panel.getWindowSize(DockPosition.RIGHT));
        assertFalse(panel.hasDockableWindows(DockPosition.BOTTOM));
    }

    @Test
    public void aSizeCannotBeNegative() {
        DockableWindowPanel panel = new DockableWindowPanel();
        panel.setWindowSize(DockPosition.LEFT, -50);
        assertEquals(0, panel.getWindowSize(DockPosition.LEFT));
    }

    @Test
    public void floatingIsNotASide() {
        DockableWindowPanel panel = new DockableWindowPanel();
        assertThrows(IllegalArgumentException.class, () -> panel.getWindowSize(DockPosition.FLOATING));
        assertThrows(IllegalArgumentException.class, () -> panel.setSideExpanded(DockPosition.FLOATING, true));
        assertFalse(panel.hasDockableWindows(DockPosition.FLOATING));
    }

    @Test
    public void aHiddenWindowIsKeptButNotShown() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow window = newWindow();
        window.setPosition(DockPosition.BOTTOM);

        panel.addDockableWindow(window);
        panel.addDockableWindow(window);

        assertArrayEquals(new DockableWindow[] { window }, panel.getDockableWindows());
        assertFalse(panel.hasDockableWindows(DockPosition.BOTTOM));

        panel.removeDockableWindow(window);
        assertEquals(0, panel.getDockableWindows().length);
    }

    /** A window shown at a side, with a component inside it that takes the focus. */
    private static DockableWindow newShownWindow(DockableWindowPanel panel, DockPosition position, JComponent inside) {
        DockableWindow window = newWindow();
        window.setPosition(position);
        window.add(inside, BorderLayout.CENTER);
        window.setPrimaryComponent(inside);
        window.setActive(true);
        panel.addDockableWindow(window);
        return window;
    }

    @Test
    public void aSideWithoutWindowsCannotBeFocused() {
        DockableWindowPanel panel = new DockableWindowPanel();
        assertFalse(panel.focusDockableWindowGroup(DockPosition.LEFT));
        assertFalse(panel.hasDockableWindows(DockPosition.LEFT));
        assertThrows(IllegalArgumentException.class, () -> panel.focusDockableWindowGroup(DockPosition.FLOATING));
    }

    @Test
    public void focusingASideExpandsItIfItWasMinimized() {
        DockableWindowPanel panel = new DockableWindowPanel();
        newShownWindow(panel, DockPosition.BOTTOM, new JTextArea());
        panel.setSideExpanded(DockPosition.BOTTOM, false);
        assertFalse(panel.isSideExpanded(DockPosition.BOTTOM));

        assertTrue(panel.focusDockableWindowGroup(DockPosition.BOTTOM));

        assertTrue(panel.isSideExpanded(DockPosition.BOTTOM));
    }

    @Test
    public void aComponentIsFoundAtTheSideOfItsWindow() {
        DockableWindowPanel panel = new DockableWindowPanel();
        JTextArea left = new JTextArea();
        JTextArea bottom = new JTextArea();
        JTextArea content = new JTextArea();
        panel.setContentPanel(content);
        newShownWindow(panel, DockPosition.LEFT, left);
        newShownWindow(panel, DockPosition.BOTTOM, bottom);

        assertSame(DockPosition.LEFT, panel.getDockPositionOf(left));
        assertSame(DockPosition.BOTTOM, panel.getDockPositionOf(bottom));
        assertNull(panel.getDockPositionOf(content));
        assertNull(panel.getDockPositionOf(new JTextArea()));
    }

    @Test
    public void aWindowThatIsMovedIsFoundAtItsNewSide() {
        DockableWindowPanel panel = new DockableWindowPanel();
        JTextArea inside = new JTextArea();
        DockableWindow window = newShownWindow(panel, DockPosition.BOTTOM, inside);
        assertSame(DockPosition.BOTTOM, panel.getDockPositionOf(inside));

        window.setPosition(DockPosition.RIGHT);

        assertSame(DockPosition.RIGHT, panel.getDockPositionOf(inside));
        assertTrue(panel.hasDockableWindows(DockPosition.RIGHT));
        assertFalse(panel.hasDockableWindows(DockPosition.BOTTOM));
    }

    @Test
    public void aMinimizedWindowIsStillAtItsSide() {
        DockableWindowPanel panel = new DockableWindowPanel();
        JTextArea inside = new JTextArea();
        newShownWindow(panel, DockPosition.TOP, inside);
        panel.setSideExpanded(DockPosition.TOP, false);

        assertTrue(panel.hasDockableWindows(DockPosition.TOP));
        assertSame(DockPosition.TOP, panel.getDockPositionOf(inside));
    }
}
