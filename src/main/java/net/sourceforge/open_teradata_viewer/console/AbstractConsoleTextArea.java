/*
 * Open Teradata Viewer ( console )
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

package net.sourceforge.open_teradata_viewer.console;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.event.MouseEvent;

import javax.swing.JPopupMenu;
import javax.swing.JTextPane;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import javax.swing.text.TabSet;
import javax.swing.text.TabStop;

import net.sourceforge.open_teradata_viewer.LogPalette;
import net.sourceforge.open_teradata_viewer.util.RadianceUtil;

/**
 * A base class for text areas that render input and output from a command
 * line, or a command line-like environment.
 *
 * @author D. Campione
 */
public abstract class AbstractConsoleTextArea extends JTextPane {

    private static final long serialVersionUID = -4417250975034168294L;

    public static final Color DEFAULT_LIGHT_PROMPT_FG = new Color(0, 192, 0);

    public static final Color DEFAULT_LIGHT_STDOUT_FG = new Color(111, 49, 152);

    public static final Color DEFAULT_LIGHT_STDERR_FG = Color.red;

    public static final Color DEFAULT_LIGHT_RESULT_FG = Color.blue;

    public static final Color DEFAULT_DARK_PROMPT_FG = new Color(0x30ff2f);

    public static final Color DEFAULT_DARK_STDOUT_FG = new Color(0xd094ca);

    public static final Color DEFAULT_DARK_STDERR_FG = new Color(0xff8080);

    public static final Color DEFAULT_DARK_RESULT_FG = new Color(0x00ffff);

    public static final String STYLE_PROMPT = "prompt";
    public static final String STYLE_STDIN = "stdin";
    public static final String STYLE_STDOUT = "stdout";
    public static final String STYLE_STDERR = "stderr";
    public static final String STYLE_RESULT = "result";

    /**
     * Creates the popup menu for this text area. It is created every time it
     * is shown, so it is always in the language and in the Look and Feel in
     * use.
     *
     * @return The popup menu.
     */
    protected abstract JPopupMenu createPopupMenu();

    /**
     * Installs the styles used by this text component.
     *
     * @param checkForRadiance Whether to work around a Radiance oddity.
     */
    protected void installDefaultStyles(boolean checkForRadiance) {
        if (!RadianceUtil.isRadianceInstalled()) {
            // If we do this with a Radiance Look and Feel installed, we go
            // into an infinite loop of updateUI() calls: Radiance installs
            // the user interface again whenever the font changes
            setFont(getDefaultFont());
        }

        restoreDefaultColors();
        setTabSize(4); // Do last
    }

    /**
     * Returns the font to use in the console. Subclasses can override.
     *
     * @return The font to use.
     */
    protected Font getDefaultFont() {
        Font currentFont = getFont();
        return new Font(Font.MONOSPACED, currentFont.getStyle(), currentFont.getSize());
    }

    /**
     * Returns whether the text is shown on a dark background. This is told by
     * the colors that the Look and Feel gives to the text component, not by
     * the ones of its labels, as some skins have dark panels but light text
     * components.
     *
     * @return Whether the background is a dark one.
     */
    protected boolean isDarkBackground() {
        return LogPalette.isDark(getBackground(), getForeground());
    }

    /**
     * Changes all consoles to use the default colors for the current
     * Look and Feel.
     */
    public void restoreDefaultColors() {
        Font font = getDefaultFont();
        boolean isDark = isDarkBackground();

        Style defaultStyle = getStyle(StyleContext.DEFAULT_STYLE);
        StyleConstants.setFontFamily(defaultStyle, font.getFamily());
        StyleConstants.setFontSize(defaultStyle, font.getSize());

        Style prompt = addStyle(STYLE_PROMPT, defaultStyle);
        Color promptColor = isDark ? DEFAULT_DARK_PROMPT_FG : DEFAULT_LIGHT_PROMPT_FG;
        StyleConstants.setForeground(prompt, promptColor);

        /* Style stdin = */addStyle(STYLE_STDIN, defaultStyle);

        Style stdout = addStyle(STYLE_STDOUT, defaultStyle);
        Color stdoutColor = isDark ? DEFAULT_DARK_STDOUT_FG : DEFAULT_LIGHT_STDOUT_FG;
        StyleConstants.setForeground(stdout, stdoutColor);

        Style stderr = addStyle(STYLE_STDERR, defaultStyle);
        Color stderrColor = isDark ? DEFAULT_DARK_STDERR_FG : DEFAULT_LIGHT_STDERR_FG;
        StyleConstants.setForeground(stderr, stderrColor);

        Style result = addStyle(STYLE_RESULT, defaultStyle);
        Color resultColor = isDark ? DEFAULT_DARK_RESULT_FG : DEFAULT_LIGHT_RESULT_FG;
        StyleConstants.setForeground(result, resultColor);
    }

    /**
     * Sets the tab size in this text pane.
     *
     * @param tabSize The new tab size, in characters.
     */
    private void setTabSize(int tabSize) {
        FontMetrics fm = getFontMetrics(getFont());
        int charWidth = fm.charWidth('m');
        int tabWidth = charWidth * tabSize;

        // NOTE: Array length is arbitrary, represents the maximum number of
        // tabs handled on a single line
        TabStop[] tabs = new TabStop[50];
        for (int j = 0; j < tabs.length; j++) {
            tabs[j] = new TabStop((j + 1) * tabWidth);
        }

        TabSet tabSet = new TabSet(tabs);
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setTabSet(attributes, tabSet);

        int length = getDocument().getLength();
        getStyledDocument().setParagraphAttributes(0, length, attributes, true);
    }

    /**
     * Displays this text area's popup menu.
     *
     * @param e The location at which to display the popup.
     */
    protected void showPopupMenu(MouseEvent e) {
        JPopupMenu popup = createPopupMenu();
        if (popup != null) {
            popup.show(this, e.getX(), e.getY());
        }
    }

    /** Overridden to install the styles again for the new Look and Feel. */
    @Override
    public void updateUI() {
        super.updateUI();
        installDefaultStyles(true);
    }

}
