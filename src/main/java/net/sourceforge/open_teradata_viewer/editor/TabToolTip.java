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
package net.sourceforge.open_teradata_viewer.editor;

import java.io.File;

import net.sourceforge.open_teradata_viewer.util.StringUtil;

/**
 * Builds the tool tip of the tab of a document: the file the document holds,
 * if it has one, followed by what the document is like, each thing on a line of
 * its own.
 *
 * @author D. Campione
 *
 */
public final class TabToolTip {

    private TabToolTip() {
    }

    /**
     * @param file The file of the document, or <code>null</code> if the
     *        document has none.
     * @param details What to tell about the document, one text for each line,
     *        as the user has to read it. The texts are shown as they are: the
     *        characters that are special to HTML are not taken for markup. A
     *        <code>null</code> or empty text is left out.
     * @return The tool tip, which is an HTML text because it has several lines,
     *         or <code>null</code> if there is nothing to show.
     */
    public static String build(File file, String... details) {
        StringBuilder toolTip = new StringBuilder();
        append(toolTip, file == null ? null : file.getPath());
        if (details != null) {
            for (String detail : details) {
                append(toolTip, detail);
            }
        }
        if (toolTip.length() == 0) {
            return null;
        }
        return "<html>" + toolTip + "</html>";
    }

    private static void append(StringBuilder toolTip, String line) {
        if (line == null || line.isEmpty()) {
            return;
        }
        if (toolTip.length() > 0) {
            toolTip.append("<br>");
        }
        // The spaces do not wrap, so a line is never broken in the middle of a
        // path or of the name of an encoding
        toolTip.append(StringUtil.escapeForHTML(line, null));
    }
}
