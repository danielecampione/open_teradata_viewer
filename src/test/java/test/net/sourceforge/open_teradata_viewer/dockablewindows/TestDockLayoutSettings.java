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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Rectangle;

import org.junit.jupiter.api.Test;

import net.sourceforge.open_teradata_viewer.dockablewindows.DockLayoutSettings;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;

/**
 * How the layout of the docked windows is written to the settings and read
 * back.
 *
 * @author D. Campione
 *
 */
public class TestDockLayoutSettings {

    private static final Rectangle SCREEN = new Rectangle(0, 0, 1920, 1080);

    @Test
    public void aNameIsMadeOfThePrefixTheKindAndTheProperty() {
        assertEquals("dock_window_console_active", DockLayoutSettings.windowKey("console", DockLayoutSettings.ACTIVE));
        assertEquals("dock_window_console_floating_bounds",
                DockLayoutSettings.windowKey("console", DockLayoutSettings.FLOATING_BOUNDS));
        assertEquals("dock_side_bottom_size", DockLayoutSettings.sideKey(DockPosition.BOTTOM, DockLayoutSettings.SIZE));
        assertEquals("dock_side_left_expanded",
                DockLayoutSettings.sideKey(DockPosition.LEFT, DockLayoutSettings.EXPANDED));
        assertTrue(DockLayoutSettings.windowKey("x", DockLayoutSettings.POSITION).startsWith(DockLayoutSettings.PREFIX));
        assertTrue(DockLayoutSettings.sideKey(DockPosition.TOP, DockLayoutSettings.POSITION)
                .startsWith(DockLayoutSettings.PREFIX));
    }

    @Test
    public void boundsAreWrittenAndReadBack() {
        Rectangle bounds = new Rectangle(120, -40, 640, 480);
        assertEquals("120,-40,640,480", DockLayoutSettings.formatBounds(bounds));
        assertEquals(bounds, DockLayoutSettings.parseBounds("120,-40,640,480"));
    }

    @Test
    public void boundsMayHaveSpacesAroundTheNumbers() {
        assertEquals(new Rectangle(10, 20, 300, 200), DockLayoutSettings.parseBounds("  10 , 20 ,300, 200 "));
    }

    @Test
    public void boundsThatAreNotValidAreNotRead() {
        String[] values = { null, "", "   ", "1,2,300", "1,2,300,200,5", "a,b,c,d", "1.5,2,300,200", "1,2,300,-200",
                "1;2;300;200", "99999999999,0,300,200", "0,0,300,99999999999" };
        for (String value : values) {
            assertNull(DockLayoutSettings.parseBounds(value), String.valueOf(value));
        }
    }

    @Test
    public void aWindowThatIsTooSmallOrTooBigIsNotRead() {
        assertNull(DockLayoutSettings.parseBounds("0,0,99,300"));
        assertNull(DockLayoutSettings.parseBounds("0,0,300,59"));
        assertNull(DockLayoutSettings.parseBounds("0,0,20001,300"));
        assertNull(DockLayoutSettings.parseBounds("0,0,300,20001"));
        assertNull(DockLayoutSettings.parseBounds("0,0,0,0"));
    }

    @Test
    public void aWindowFartherThanAnyScreenIsNotRead() {
        assertNull(DockLayoutSettings.parseBounds("100001,0,300,200"));
        assertNull(DockLayoutSettings.parseBounds("-100001,0,300,200"));
        assertNull(DockLayoutSettings.parseBounds("0,100001,300,200"));
        assertNull(DockLayoutSettings.parseBounds("0,-100001,300,200"));
    }

    @Test
    public void theLimitsThemselvesAreKept() {
        assertEquals(new Rectangle(-100000, -100000, 100, 60), DockLayoutSettings.parseBounds("-100000,-100000,100,60"));
        assertEquals(new Rectangle(100000, 100000, 20000, 20000),
                DockLayoutSettings.parseBounds("100000,100000,20000,20000"));
    }

    @Test
    public void aWindowOnAScreenIsOnScreen() {
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(100, 100, 600, 400), new Rectangle[] { SCREEN }));
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(0, 0, 100, 60), new Rectangle[] { SCREEN }));
    }

    @Test
    public void aWindowOutOfEveryScreenIsNotOnScreen() {
        Rectangle[] screens = { SCREEN };
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(3000, 100, 600, 400), screens));
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(-1000, 100, 600, 400), screens));
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(100, 2000, 600, 400), screens));
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(100, -500, 600, 400), screens));
    }

    @Test
    public void theTitleBarHasToBeReachable() {
        Rectangle[] screens = { SCREEN };
        // The body is on the screen but the top, where the window is moved
        // from, is above it
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(100, -200, 600, 400), screens));
        // Only a few pixels of the width are visible
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(-550, 100, 600, 400), screens));
        // Enough of the width, and the whole title bar, are visible
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(-500, 100, 600, 400), screens));
        // Only the very last pixels of the height of the title bar are visible
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(100, 1065, 600, 400), screens));
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(100, 1060, 600, 400), screens));
    }

    @Test
    public void aWindowOnTheSecondScreenIsOnScreen() {
        Rectangle[] screens = { SCREEN, new Rectangle(1920, 0, 1280, 1024) };
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(2200, 100, 600, 400), screens));
        // A screen at the left of the main one has negative coordinates
        Rectangle[] left = { SCREEN, new Rectangle(-1280, 0, 1280, 1024) };
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(-1000, 100, 600, 400), left));
        // And if that screen is not there anymore
        assertFalse(DockLayoutSettings.isOnScreen(new Rectangle(-1000, 100, 600, 400), new Rectangle[] { SCREEN }));
    }

    @Test
    public void withoutScreensEveryWindowIsAccepted() {
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(99999, 99999, 600, 400), new Rectangle[0]));
        assertTrue(DockLayoutSettings.isOnScreen(new Rectangle(99999, 99999, 600, 400), null));
    }

    @Test
    public void aBooleanIsTrueOrFalseWhateverTheCase() {
        assertEquals(Boolean.TRUE, DockLayoutSettings.parseBoolean("true"));
        assertEquals(Boolean.TRUE, DockLayoutSettings.parseBoolean(" TRUE "));
        assertEquals(Boolean.FALSE, DockLayoutSettings.parseBoolean("false"));
        assertEquals(Boolean.FALSE, DockLayoutSettings.parseBoolean("False"));
    }

    @Test
    public void anythingElseIsNotABoolean() {
        String[] values = { null, "", "yes", "no", "1", "0", "tru", "true false" };
        for (String value : values) {
            assertNull(DockLayoutSettings.parseBoolean(value), String.valueOf(value));
        }
    }

    @Test
    public void aSizeIsAWholeNumberOfPixels() {
        assertEquals(Integer.valueOf(190), DockLayoutSettings.parseSize("190"));
        assertEquals(Integer.valueOf(260), DockLayoutSettings.parseSize(" 260 "));
        assertEquals(Integer.valueOf(1), DockLayoutSettings.parseSize("1"));
        assertEquals(Integer.valueOf(5000), DockLayoutSettings.parseSize("5000"));
    }

    @Test
    public void aSizeThatDoesNotMakeSenseIsNotRead() {
        String[] values = { null, "", "abc", "12.5", "0", "-3", "5001", "99999999999" };
        for (String value : values) {
            assertNull(DockLayoutSettings.parseSize(value), String.valueOf(value));
        }
    }

    @Test
    public void aSizeDoesNotDependOnTheScale() {
        assertEquals(190, DockLayoutSettings.toLogicalSize(285, 1.5f));
        assertEquals(285, DockLayoutSettings.toPixelSize(190, 1.5f));
        assertEquals(190, DockLayoutSettings.toLogicalSize(190, 1f));
        assertEquals(190, DockLayoutSettings.toPixelSize(190, 1f));
        // A scale that is not valid does not change the size
        assertEquals(190, DockLayoutSettings.toLogicalSize(190, 0f));
        assertEquals(190, DockLayoutSettings.toPixelSize(190, -2f));
    }

    @Test
    public void aSizeComesBackTheSameWhateverTheScale() {
        float[] scales = { 1f, 1.25f, 1.5f, 1.75f, 2f, 2.5f, 3f };
        for (float scale : scales) {
            for (int logical = 1; logical <= 5000; logical++) {
                assertEquals(logical, DockLayoutSettings.toLogicalSize(DockLayoutSettings.toPixelSize(logical, scale), scale),
                        logical + " at " + scale);
            }
        }
    }
}
