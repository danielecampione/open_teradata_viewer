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

import java.util.EnumSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;
import net.sourceforge.open_teradata_viewer.dockablewindows.FocusMove;
import net.sourceforge.open_teradata_viewer.dockablewindows.FocusMove.Direction;

/**
 * Where the focus goes from the windows docked at the sides and from the main
 * content, in each direction.
 *
 * @author D. Campione
 *
 */
public class TestFocusMove {

    private static final Set<DockPosition> NONE = EnumSet.noneOf(DockPosition.class);
    private static final Set<DockPosition> ALL = EnumSet.of(DockPosition.TOP, DockPosition.LEFT, DockPosition.BOTTOM,
            DockPosition.RIGHT);

    private static FocusMove move(Direction direction, DockPosition focused, Set<DockPosition> sidesWithWindows) {
        return FocusMove.from(direction, focused, sidesWithWindows::contains);
    }

    private static void assertSide(DockPosition expected, FocusMove move) {
        assertFalse(move.isNone());
        assertFalse(move.isContent());
        assertSame(expected, move.getSide());
    }

    private static void assertContent(FocusMove move) {
        assertTrue(move.isContent());
        assertFalse(move.isNone());
        assertNull(move.getSide());
    }

    private static void assertStays(FocusMove move) {
        assertTrue(move.isNone());
        assertFalse(move.isContent());
        assertNull(move.getSide());
    }

    @Test
    public void fromTheContentTheFocusGoesToTheSideThatIsAskedFor() {
        assertSide(DockPosition.LEFT, move(Direction.LEFT, null, ALL));
        assertSide(DockPosition.RIGHT, move(Direction.RIGHT, null, ALL));
        assertSide(DockPosition.TOP, move(Direction.UP, null, ALL));
        assertSide(DockPosition.BOTTOM, move(Direction.DOWN, null, ALL));
    }

    @Test
    public void fromTheContentTheOppositeSideIsUsedIfTheOneAskedForHasNoWindows() {
        assertSide(DockPosition.RIGHT, move(Direction.LEFT, null, EnumSet.of(DockPosition.RIGHT)));
        assertSide(DockPosition.LEFT, move(Direction.RIGHT, null, EnumSet.of(DockPosition.LEFT)));
        assertSide(DockPosition.BOTTOM, move(Direction.UP, null, EnumSet.of(DockPosition.BOTTOM)));
        assertSide(DockPosition.TOP, move(Direction.DOWN, null, EnumSet.of(DockPosition.TOP)));
    }

    @Test
    public void withoutWindowsOnTheAxisTheFocusStaysWhereItIs() {
        for (Direction direction : Direction.values()) {
            assertStays(move(direction, null, NONE));
        }
        // The windows of the other axis do not count
        assertStays(move(Direction.LEFT, null, EnumSet.of(DockPosition.TOP, DockPosition.BOTTOM)));
        assertStays(move(Direction.RIGHT, null, EnumSet.of(DockPosition.TOP, DockPosition.BOTTOM)));
        assertStays(move(Direction.UP, null, EnumSet.of(DockPosition.LEFT, DockPosition.RIGHT)));
        assertStays(move(Direction.DOWN, null, EnumSet.of(DockPosition.LEFT, DockPosition.RIGHT)));
    }

    @Test
    public void aSideOfTheOtherAxisIsLikeTheContent() {
        assertSide(DockPosition.LEFT, move(Direction.LEFT, DockPosition.BOTTOM, ALL));
        assertSide(DockPosition.RIGHT, move(Direction.RIGHT, DockPosition.TOP, ALL));
        assertSide(DockPosition.TOP, move(Direction.UP, DockPosition.LEFT, ALL));
        assertSide(DockPosition.BOTTOM, move(Direction.DOWN, DockPosition.RIGHT, ALL));
        assertStays(move(Direction.LEFT, DockPosition.BOTTOM, EnumSet.of(DockPosition.BOTTOM)));
    }

    @Test
    public void fromTheNearSideTheFocusGoesToTheFarOneOrBackToTheContent() {
        assertSide(DockPosition.RIGHT, move(Direction.LEFT, DockPosition.LEFT, ALL));
        assertSide(DockPosition.LEFT, move(Direction.RIGHT, DockPosition.RIGHT, ALL));
        assertSide(DockPosition.BOTTOM, move(Direction.UP, DockPosition.TOP, ALL));
        assertSide(DockPosition.TOP, move(Direction.DOWN, DockPosition.BOTTOM, ALL));

        Set<DockPosition> onlyThatSide;
        onlyThatSide = EnumSet.of(DockPosition.LEFT);
        assertContent(move(Direction.LEFT, DockPosition.LEFT, onlyThatSide));
        onlyThatSide = EnumSet.of(DockPosition.RIGHT);
        assertContent(move(Direction.RIGHT, DockPosition.RIGHT, onlyThatSide));
        onlyThatSide = EnumSet.of(DockPosition.TOP);
        assertContent(move(Direction.UP, DockPosition.TOP, onlyThatSide));
        onlyThatSide = EnumSet.of(DockPosition.BOTTOM);
        assertContent(move(Direction.DOWN, DockPosition.BOTTOM, onlyThatSide));
    }

    @Test
    public void fromTheFarSideTheFocusGoesBackToTheContent() {
        assertContent(move(Direction.LEFT, DockPosition.RIGHT, ALL));
        assertContent(move(Direction.RIGHT, DockPosition.LEFT, ALL));
        assertContent(move(Direction.UP, DockPosition.BOTTOM, ALL));
        assertContent(move(Direction.DOWN, DockPosition.TOP, ALL));
    }

    @Test
    public void onlyTheSidesCanGetTheFocus() {
        assertThrows(IllegalArgumentException.class, () -> FocusMove.toSide(DockPosition.FLOATING));
        assertThrows(IllegalArgumentException.class, () -> FocusMove.toSide(null));
        assertSide(DockPosition.TOP, FocusMove.toSide(DockPosition.TOP));
    }

    @Test
    public void aMoveIsDescribedByItsTarget() {
        assertEquals("none", FocusMove.NONE.toString());
        assertEquals("content", FocusMove.CONTENT.toString());
        assertEquals("LEFT", FocusMove.toSide(DockPosition.LEFT).toString());
    }
}
