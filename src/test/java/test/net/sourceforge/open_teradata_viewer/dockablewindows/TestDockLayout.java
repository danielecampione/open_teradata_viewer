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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.BorderLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import net.sourceforge.open_teradata_viewer.Config;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockLayoutSettings;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindow;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindowPanel;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * Where the docked windows are and how big their areas are, kept between one
 * run and the next. The windows of their own are not here: they need a
 * screen.
 *
 * @author D. Campione
 *
 */
public class TestDockLayout {

    @TempDir
    Path tempDir;

    private String savedUserHome;

    @BeforeEach
    public void setUp() throws IOException {
        savedUserHome = System.getProperty("user.home");
        System.setProperty("user.home", Files.createDirectory(tempDir.resolve("home")).toString());
    }

    @AfterEach
    public void tearDown() {
        System.setProperty("user.home", savedUserHome);
    }

    /** A window the way the application makes the console: shown at the bottom. */
    private static DockableWindow newConsole(DockableWindowPanel panel) {
        DockableWindow window = new DockableWindow("console", "Console", new BorderLayout());
        window.setPosition(DockPosition.BOTTOM);
        window.setActive(true);
        panel.addDockableWindow(window);
        return window;
    }

    private static String key(String id, String property) {
        return DockLayoutSettings.windowKey(id, property);
    }

    private static String key(DockPosition side, String property) {
        return DockLayoutSettings.sideKey(side, property);
    }

    @Test
    public void anIdentifierHasLowercaseLettersDigitsAndUnderscores() {
        assertEquals("console", new DockableWindow("console", "x", new BorderLayout()).getId());
        assertEquals("a1_b2", new DockableWindow("a1_b2", "x", new BorderLayout()).getId());
        assertNull(new DockableWindow(null, "x", new BorderLayout()).getId());
        assertNull(new DockableWindow("x", new BorderLayout()).getId());
    }

    @Test
    public void anIdentifierThatCannotBeInANameIsRefused() {
        String[] ids = { "", "Console", "1console", "_console", "a-b", "a b", "a.b", "\u00e9", "a/b",
                "abcdefghijklmnopqrstuvwxyz0123456789_abcd" };
        for (String id : ids) {
            assertThrows(IllegalArgumentException.class, () -> new DockableWindow(id, "x", new BorderLayout()), id);
        }
    }

    @Test
    public void anIdentifierOfFortyCharactersIsAccepted() {
        assertEquals(40, new DockableWindow("abcdefghijklmnopqrstuvwxyz0123456789_abc", "x", new BorderLayout()).getId().length());
    }

    @Test
    public void twoWindowsCannotHaveTheSameIdentifier() {
        DockableWindowPanel panel = new DockableWindowPanel();
        panel.addDockableWindow(new DockableWindow("console", "One", new BorderLayout()));
        assertThrows(IllegalArgumentException.class,
                () -> panel.addDockableWindow(new DockableWindow("console", "Two", new BorderLayout())));
        assertEquals(1, panel.getDockableWindows().length);
        // Without identifier there is nothing to confuse
        panel.addDockableWindow(new DockableWindow("One", new BorderLayout()));
        panel.addDockableWindow(new DockableWindow("Two", new BorderLayout()));
        assertEquals(3, panel.getDockableWindows().length);
    }

    @Test
    public void aWindowThatIsRemovedCanBeAddedWithTheSameIdentifier() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow first = new DockableWindow("console", "One", new BorderLayout());
        panel.addDockableWindow(first);
        panel.removeDockableWindow(first);
        panel.addDockableWindow(new DockableWindow("console", "Two", new BorderLayout()));
        assertEquals(1, panel.getDockableWindows().length);
    }

    @Test
    public void everyNameStartsWithThePrefix() {
        DockableWindowPanel panel = new DockableWindowPanel();
        newConsole(panel);
        for (String name : panel.saveLayout().keySet()) {
            assertTrue(name.startsWith(DockLayoutSettings.PREFIX), name);
        }
    }

    @Test
    public void theLayoutSaysWhereTheWindowIsAndWhatEverySideIs() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow console = newConsole(panel);
        panel.setWindowSize(DockPosition.BOTTOM, SwingUtil.scale(300));
        panel.setSideExpanded(DockPosition.BOTTOM, false);

        Map<String, String> layout = panel.saveLayout();

        assertEquals("true", layout.get(key("console", DockLayoutSettings.ACTIVE)));
        assertEquals("BOTTOM", layout.get(key("console", DockLayoutSettings.POSITION)));
        assertNull(layout.get(key("console", DockLayoutSettings.FLOATING_BOUNDS)));
        assertEquals("false", layout.get(key(DockPosition.BOTTOM, DockLayoutSettings.EXPANDED)));
        assertEquals("300", layout.get(key(DockPosition.BOTTOM, DockLayoutSettings.SIZE)));
        for (DockPosition side : new DockPosition[] { DockPosition.TOP, DockPosition.LEFT, DockPosition.RIGHT }) {
            assertEquals("true", layout.get(key(side, DockLayoutSettings.EXPANDED)), side.name());
            assertTrue(layout.containsKey(key(side, DockLayoutSettings.SIZE)), side.name());
        }
        // The window and the four sides, and nothing for a side that is not
        assertEquals(3 + 4 * 2 - 1, layout.size());

        console.setActive(false);
        console.setPosition(DockPosition.LEFT);
        layout = panel.saveLayout();
        assertEquals("false", layout.get(key("console", DockLayoutSettings.ACTIVE)));
        assertEquals("LEFT", layout.get(key("console", DockLayoutSettings.POSITION)));
    }

    @Test
    public void aWindowWithoutIdentifierIsNotKept() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow window = new DockableWindow("Anonymous", new BorderLayout());
        window.setActive(true);
        panel.addDockableWindow(window);
        for (String name : panel.saveLayout().keySet()) {
            assertFalse(name.startsWith(DockLayoutSettings.PREFIX + "window_"), name);
        }
        // Nor is it changed when the layout is restored
        Map<String, String> values = new HashMap<>();
        values.put(key("anonymous", DockLayoutSettings.POSITION), "RIGHT");
        values.put(key("null", DockLayoutSettings.POSITION), "RIGHT");
        values.put(key("null", DockLayoutSettings.ACTIVE), "false");
        panel.restoreLayout(values);
        assertSame(DockPosition.LEFT, window.getPosition());
        assertTrue(window.isActive());
    }

    @Test
    public void theLayoutThatWasSavedIsRestored() {
        DockableWindowPanel before = new DockableWindowPanel();
        DockableWindow console = newConsole(before);
        console.setPosition(DockPosition.RIGHT);
        before.setWindowSize(DockPosition.RIGHT, SwingUtil.scale(333));
        before.setWindowSize(DockPosition.BOTTOM, SwingUtil.scale(222));
        before.setSideExpanded(DockPosition.RIGHT, false);

        DockableWindowPanel after = new DockableWindowPanel();
        DockableWindow restored = newConsole(after);
        after.restoreLayout(before.saveLayout());

        assertSame(DockPosition.RIGHT, restored.getPosition());
        assertTrue(restored.isActive());
        assertTrue(after.hasDockableWindows(DockPosition.RIGHT));
        assertFalse(after.hasDockableWindows(DockPosition.BOTTOM));
        assertFalse(after.isSideExpanded(DockPosition.RIGHT));
        assertEquals(SwingUtil.scale(333), after.getWindowSize(DockPosition.RIGHT));
        assertEquals(SwingUtil.scale(222), after.getWindowSize(DockPosition.BOTTOM));
        assertEquals(before.saveLayout(), after.saveLayout());
    }

    @Test
    public void aWindowThatWasHiddenStaysHidden() {
        DockableWindowPanel before = new DockableWindowPanel();
        newConsole(before).setActive(false);

        DockableWindowPanel after = new DockableWindowPanel();
        DockableWindow restored = newConsole(after);
        assertTrue(after.hasDockableWindows(DockPosition.BOTTOM));
        after.restoreLayout(before.saveLayout());

        assertFalse(restored.isActive());
        assertFalse(after.hasDockableWindows(DockPosition.BOTTOM));
        assertSame(DockPosition.BOTTOM, restored.getPosition());
    }

    @Test
    public void aSideThatWasMinimizedStaysMinimizedEvenIfItsWindowIsMoved() {
        DockableWindowPanel before = new DockableWindowPanel();
        DockableWindow console = newConsole(before);
        console.setPosition(DockPosition.TOP);
        before.setSideExpanded(DockPosition.TOP, false);
        assertTrue(before.hasDockableWindows(DockPosition.TOP));

        DockableWindowPanel after = new DockableWindowPanel();
        newConsole(after);
        after.restoreLayout(before.saveLayout());

        assertTrue(after.hasDockableWindows(DockPosition.TOP));
        assertFalse(after.isSideExpanded(DockPosition.TOP));
        // Where the window was by default nothing is left
        assertFalse(after.hasDockableWindows(DockPosition.BOTTOM));
        assertTrue(after.isSideExpanded(DockPosition.BOTTOM));
    }

    @Test
    public void aSideThatWasMinimizedWhileEmptyIsRestoredToo() {
        DockableWindowPanel before = new DockableWindowPanel();
        newConsole(before);
        before.setSideExpanded(DockPosition.LEFT, false);

        DockableWindowPanel after = new DockableWindowPanel();
        newConsole(after);
        after.restoreLayout(before.saveLayout());
        assertFalse(after.isSideExpanded(DockPosition.LEFT));
    }

    @Test
    public void whatIsMissingIsLeftAsItIs() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow console = newConsole(panel);
        panel.setWindowSize(DockPosition.BOTTOM, SwingUtil.scale(250));
        Map<String, String> before = panel.saveLayout();

        panel.restoreLayout(new HashMap<>());

        assertEquals(before, panel.saveLayout());
        assertTrue(console.isActive());
        assertSame(DockPosition.BOTTOM, console.getPosition());
    }

    @Test
    public void whatIsNotValidIsLeftAsItIs() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow console = newConsole(panel);
        panel.setWindowSize(DockPosition.BOTTOM, SwingUtil.scale(250));
        Map<String, String> before = panel.saveLayout();

        Map<String, String> values = new HashMap<>();
        values.put(key("console", DockLayoutSettings.POSITION), "middle");
        values.put(key("console", DockLayoutSettings.ACTIVE), "maybe");
        values.put(key("console", DockLayoutSettings.FLOATING_BOUNDS), "1,2,3");
        values.put(key(DockPosition.BOTTOM, DockLayoutSettings.SIZE), "abc");
        values.put(key(DockPosition.BOTTOM, DockLayoutSettings.EXPANDED), "yes");
        values.put(key(DockPosition.LEFT, DockLayoutSettings.SIZE), "0");
        values.put(key(DockPosition.RIGHT, DockLayoutSettings.SIZE), "-5");
        values.put(key(DockPosition.TOP, DockLayoutSettings.SIZE), "99999");
        panel.restoreLayout(values);

        assertEquals(before, panel.saveLayout());
        assertTrue(console.isActive());
        assertSame(DockPosition.BOTTOM, console.getPosition());
    }

    @Test
    public void aWindowThatIsNotInThePanelIsIgnored() {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow console = newConsole(panel);
        Map<String, String> values = new HashMap<>();
        values.put(key("other", DockLayoutSettings.POSITION), "RIGHT");
        values.put(key("other", DockLayoutSettings.ACTIVE), "false");
        panel.restoreLayout(values);
        assertTrue(console.isActive());
        assertSame(DockPosition.BOTTOM, console.getPosition());
    }

    @Test
    public void theSizeOfASideIsRestoredInPixels() {
        DockableWindowPanel panel = new DockableWindowPanel();
        newConsole(panel);
        Map<String, String> values = new HashMap<>();
        values.put(key(DockPosition.BOTTOM, DockLayoutSettings.SIZE), "400");
        panel.restoreLayout(values);
        assertEquals(DockLayoutSettings.toPixelSize(400, SwingUtil.DPI_SCALE), panel.getWindowSize(DockPosition.BOTTOM));
        assertEquals(SwingUtil.scale(400), panel.getWindowSize(DockPosition.BOTTOM));
    }

    @Test
    public void thePlaceOfAWindowOfItsOwnIsKeptEvenIfItIsDocked() {
        DockableWindowPanel before = new DockableWindowPanel();
        newConsole(before);
        Map<String, String> values = new HashMap<>();
        values.put(key("console", DockLayoutSettings.FLOATING_BOUNDS), "120,-40,640,480");
        before.restoreLayout(values);

        Map<String, String> layout = before.saveLayout();
        assertEquals("120,-40,640,480", layout.get(key("console", DockLayoutSettings.FLOATING_BOUNDS)));

        // A place that is not valid is not kept
        DockableWindowPanel other = new DockableWindowPanel();
        newConsole(other);
        values.put(key("console", DockLayoutSettings.FLOATING_BOUNDS), "0,0,10,10");
        other.restoreLayout(values);
        assertNull(other.saveLayout().get(key("console", DockLayoutSettings.FLOATING_BOUNDS)));
    }

    @Test
    public void aPlaceThatIsNotValidKeepsTheOneThatWasThere() {
        DockableWindowPanel panel = new DockableWindowPanel();
        newConsole(panel);
        Map<String, String> values = new HashMap<>();
        values.put(key("console", DockLayoutSettings.FLOATING_BOUNDS), "50,60,400,300");
        panel.restoreLayout(values);
        values.put(key("console", DockLayoutSettings.FLOATING_BOUNDS), "garbage");
        panel.restoreLayout(values);
        assertEquals("50,60,400,300", panel.saveLayout().get(key("console", DockLayoutSettings.FLOATING_BOUNDS)));
    }

    @Test
    public void theLayoutIsKeptInTheConfigurationFile() throws Exception {
        DockableWindowPanel before = new DockableWindowPanel();
        DockableWindow console = newConsole(before);
        console.setPosition(DockPosition.LEFT);
        before.setWindowSize(DockPosition.LEFT, SwingUtil.scale(345));
        before.setSideExpanded(DockPosition.LEFT, false);
        Map<String, String> values = new HashMap<>();
        values.put(key("console", DockLayoutSettings.FLOATING_BOUNDS), "30,40,500,350");
        before.restoreLayout(values);

        Config.saveSettings(before.saveLayout());
        // Other settings are not read with it, and it does not take them away
        Config.saveSetting("language", "it");
        Map<String, String> read = Config.getSettings(DockLayoutSettings.PREFIX);
        assertFalse(read.containsKey("language"));
        assertEquals("it", Config.getSetting("language"));

        DockableWindowPanel after = new DockableWindowPanel();
        newConsole(after);
        after.restoreLayout(read);
        assertEquals(before.saveLayout(), after.saveLayout());
        assertSame(DockPosition.LEFT, after.getDockableWindows()[0].getPosition());
        assertFalse(after.isSideExpanded(DockPosition.LEFT));
    }

    @Test
    public void withoutAConfigurationFileTheWindowsStayWhereTheyAre() throws Exception {
        DockableWindowPanel panel = new DockableWindowPanel();
        DockableWindow console = newConsole(panel);
        Map<String, String> before = panel.saveLayout();
        panel.restoreLayout(Config.getSettings(DockLayoutSettings.PREFIX));
        assertEquals(before, panel.saveLayout());
        assertTrue(console.isActive());
    }
}
