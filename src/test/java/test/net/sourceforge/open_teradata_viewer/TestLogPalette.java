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
package test.net.sourceforge.open_teradata_viewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;

import org.junit.jupiter.api.Test;

import net.sourceforge.open_teradata_viewer.LogPalette;
import net.sourceforge.open_teradata_viewer.LogPalette.Kind;

/**
 *
 *
 * @author D. Campione
 *
 */
public class TestLogPalette {

    @Test
    public void whiteTextOnBlackIsADarkBackgroundAndTheOtherWayRoundIsNot() {
        assertTrue(LogPalette.isDark(Color.BLACK, Color.WHITE));
        assertFalse(LogPalette.isDark(Color.WHITE, Color.BLACK));
    }

    @Test
    public void theForegroundDecidesWhenTheBackgroundIsInTheMiddle() {
        Color gray = new Color(128, 128, 128);
        assertTrue(LogPalette.isDark(gray, Color.WHITE));
        assertFalse(LogPalette.isDark(gray, Color.BLACK));
    }

    @Test
    public void aDarkLookWithLightTextIsDarkEvenIfItsBackgroundIsNotVeryDark() {
        assertTrue(LogPalette.isDark(new Color(140, 140, 140), new Color(250, 250, 250)));
    }

    @Test
    public void aLightBackgroundWithDarkTextIsNotDarkEvenIfItsBackgroundIsNotWhite() {
        assertFalse(LogPalette.isDark(new Color(90, 90, 90).brighter().brighter(), new Color(10, 10, 10)));
    }

    @Test
    public void withoutAForegroundOnlyTheBackgroundTellsIt() {
        assertTrue(LogPalette.isDark(new Color(43, 43, 43), null));
        assertFalse(LogPalette.isDark(new Color(240, 240, 240), null));
    }

    @Test
    public void withTheSameColorForBothOnlyTheBackgroundTellsIt() {
        assertTrue(LogPalette.isDark(new Color(30, 30, 30), new Color(30, 30, 30)));
        assertFalse(LogPalette.isDark(new Color(220, 220, 220), new Color(220, 220, 220)));
    }

    @Test
    public void aMissingBackgroundIsNotADarkOne() {
        assertFalse(LogPalette.isDark(null, Color.WHITE));
    }

    @Test
    public void theColorsOnALightBackgroundAreTheOnesTheCallersPass() {
        assertEquals(LogPalette.DEFAULT_LIGHT, LogPalette.foreground(Kind.DEFAULT, false));
        assertEquals(LogPalette.WARNING_LIGHT, LogPalette.foreground(Kind.WARNING, false));
        assertEquals(Color.DARK_GRAY, LogPalette.DEFAULT_LIGHT);
        assertEquals(Color.RED, LogPalette.WARNING_LIGHT);
    }

    @Test
    public void theColorsOnADarkBackgroundAreTheDarkOnes() {
        assertEquals(LogPalette.DEFAULT_DARK, LogPalette.foreground(Kind.DEFAULT, true));
        assertEquals(LogPalette.WARNING_DARK, LogPalette.foreground(Kind.WARNING, true));
    }

    @Test
    public void aWarningCanBeToldFromANormalMessageOnBothBackgrounds() {
        assertNotEquals(LogPalette.foreground(Kind.DEFAULT, false), LogPalette.foreground(Kind.WARNING, false));
        assertNotEquals(LogPalette.foreground(Kind.DEFAULT, true), LogPalette.foreground(Kind.WARNING, true));
    }

    @Test
    public void everyColorCanBeReadOnItsBackground() {
        assertTrue(LogPalette.isDark(Color.BLACK, LogPalette.DEFAULT_DARK));
        assertTrue(LogPalette.isDark(Color.BLACK, LogPalette.WARNING_DARK));
        assertFalse(LogPalette.isDark(Color.WHITE, LogPalette.DEFAULT_LIGHT));
        assertFalse(LogPalette.isDark(Color.WHITE, LogPalette.WARNING_LIGHT));
    }

    @Test
    public void theKindIsToldFromTheColorOfALightBackground() {
        assertEquals(Kind.DEFAULT, LogPalette.kindOf(null));
        assertEquals(Kind.DEFAULT, LogPalette.kindOf(Color.DARK_GRAY));
        assertEquals(Kind.WARNING, LogPalette.kindOf(Color.RED));
        assertEquals(Kind.WARNING, LogPalette.kindOf(new Color(255, 0, 0)));
    }

    @Test
    public void anyOtherColorIsACustomOne() {
        assertEquals(Kind.CUSTOM, LogPalette.kindOf(Color.BLUE));
        assertEquals(Kind.CUSTOM, LogPalette.kindOf(LogPalette.DEFAULT_DARK));
        assertEquals(Kind.CUSTOM, LogPalette.kindOf(LogPalette.WARNING_DARK));
    }

    @Test
    public void aCustomKindHasNoColorOfItsOwn() {
        assertThrows(IllegalArgumentException.class, () -> LogPalette.foreground(Kind.CUSTOM, false));
        assertThrows(IllegalArgumentException.class, () -> LogPalette.foreground(Kind.CUSTOM, true));
    }
}
