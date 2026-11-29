/*
 * Open Teradata Viewer ( editor )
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
package test.net.sourceforge.open_teradata_viewer.editor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;

import org.junit.jupiter.api.Test;

import net.sourceforge.open_teradata_viewer.editor.TabToolTip;

/**
 *
 *
 * @author D. Campione
 *
 */
public class TestTabToolTip {

    @Test
    public void theFileComesFirstAndEveryDetailHasALineOfItsOwn() {
        File file = new File("query.sql");
        assertEquals("<html>query.sql<br>Encoding:&nbsp;UTF-8<br>Line&nbsp;ending:&nbsp;Unix&nbsp;(LF)</html>",
                TabToolTip.build(file, "Encoding: UTF-8", "Line ending: Unix (LF)"));
    }

    @Test
    public void aDocumentWithoutAFileHasOnlyTheDetails() {
        assertEquals("<html>Encoding:&nbsp;UTF-8<br>Line&nbsp;ending:&nbsp;Windows&nbsp;(CR&nbsp;LF)</html>",
                TabToolTip.build(null, "Encoding: UTF-8", "Line ending: Windows (CR LF)"));
    }

    @Test
    public void aFileWithoutDetailsIsStillShown() {
        assertEquals("<html>query.sql</html>", TabToolTip.build(new File("query.sql")));
    }

    @Test
    public void nothingIsShownIfThereIsNothingToTell() {
        assertNull(TabToolTip.build(null));
        assertNull(TabToolTip.build(null, (String) null, ""));
        assertNull(TabToolTip.build(null, (String[]) null));
    }

    @Test
    public void emptyDetailsAreLeftOutWithoutLeavingAnEmptyLine() {
        assertEquals("<html>a.sql<br>B</html>", TabToolTip.build(new File("a.sql"), null, "", "B", null));
    }

    @Test
    public void theCharactersThatAreSpecialToHtmlAreNotTakenForMarkup() {
        // A path can hold any of them; so can the text of a language
        File file = new File("R&D<2026>.sql");
        assertEquals("<html>R&amp;D&lt;2026&gt;.sql<br>&lt;b&gt;x&lt;/b&gt;</html>",
                TabToolTip.build(file, "<b>x</b>"));
    }

    @Test
    public void aLineIsNeverBrokenInTheMiddleOfAName() {
        String toolTip = TabToolTip.build(new File("My Documents\\a b.sql"), "Line ending: Unix (LF)");
        // Only the tags may hold a plain space, and the lines are separated by
        // a single break
        String text = toolTip.replace("<html>", "").replace("</html>", "").replace("<br>", "\n");
        assertEquals(-1, text.indexOf(' '));
        assertEquals(1, text.chars().filter(c -> c == '\n').count());
    }
}
