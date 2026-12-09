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

package net.sourceforge.open_teradata_viewer;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Vector;

import javax.swing.AbstractAction;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTextPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyleContext;
import javax.swing.text.StyledDocument;
import javax.swing.text.StyledEditorKit;
import javax.swing.text.TabSet;
import javax.swing.text.TabStop;

import org.fife.ui.rtextarea.FontUtil;
import org.joda.time.DateTime;

import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.RadianceUtil;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;
import net.sourceforge.open_teradata_viewer.util.Utilities;

/**
 * The log of the application. Its text is in the default monospaced font of
 * the editor, and the color of a message, which is told by the caller, is
 * shown with the one of {@link LogPalette} that can be read on the background
 * of the Look and Feel in use, light or dark. The right mouse button opens a
 * menu to copy all the text of the log and to clear it.
 * 
 * @author D. Campione
 *
 */
public class Console extends JTextPane {

    private static final long serialVersionUID = -6912021687768592375L;

    /**
     * The attribute that holds the {@link LogPalette.Kind} of a piece of text,
     * so that its color can follow the Look and Feel when this changes.
     */
    private static final String KIND_ATTRIBUTE = "otv.log.kind";

    /** The width of a tab, in characters. */
    private static final int TAB_SIZE = 4;

    int maxCharacters;
    File logFile;
    BufferedWriter bw;
    int fileIndex;

    public Console(int width, int height, int maxChars) {
        super();
        setSize(width, height);
        maxCharacters = maxChars;

        // The superclass replaces the document after installing the Look and
        // Feel, so the styles are installed again here
        installDefaultStyles();

        addMouseListener(new PopupListener());

        fileIndex = getGreatestFileIndex();
        DateTime dateTime = new DateTime(new java.util.Date());
        StringBuilder logFileName = new StringBuilder();
        logFileName.append(Utilities.normalizePath(System.getProperty("user.home")))
                .append("open_teradata_viewer_")
                .append(String.format("%04d", dateTime.getYear()))
                .append("-")
                .append(String.format("%02d", dateTime.getMonthOfYear()))
                .append("-")
                .append(String.format("%02d", dateTime.getDayOfMonth()))
                .append(".log");
        logFile = new File(logFileName.toString());
        if (!logFile.exists()) {
            try {
                logFile.createNewFile();
            } catch (IOException ioe) {
                ExceptionDialog.notifyException(ioe);
                UISupport.getDialogs().showErrorMessage("Unable to create the log file.");
            }
        }
        try {
            bw = new BufferedWriter(new FileWriter(logFile, true));
        } catch (IOException ioe) {
            ExceptionDialog.showException(ioe);
        }
    }

    public void print(final String text, final Color foregroundColor) {
        // Console#print() is called from performThreaded() in virtually
        // every action, which - via ThreadedAction - always runs on a
        // background thread, never the EDT. Every text-component call
        // below is a Swing mutation and must not happen off the EDT, so
        // it is dispatched through invokeLater(); the log-file writing
        // further down does not touch any Swing component and is
        // intentionally left to run on the calling thread
        SwingUtilities.invokeLater(() -> {
            if ((getDocument().getLength() + text.length()) > maxCharacters) {
                clear();
            }

            int len = getDocument().getLength(); // same value as getText().length();
            setCaretPosition(len); // place caret at the end (with no selection)
            setCharacterAttributes(messageAttributes(foregroundColor), false);
            replaceSelection(text); // there is no selection, so inserts at caret
        });

        if (logFile.exists()) {
            if (logFile.length() > 10000000) { // 10000000 equals to 10
                // MegaBytes
                try {
                    bw.close();
                } catch (IOException ioe) {
                    ExceptionDialog.ignoreException(ioe);
                }
                logFile.renameTo(new File(logFile.getAbsolutePath() + "-" + fileIndex++));
                DateTime dateTime = new DateTime(new java.util.Date());
                StringBuilder newLogFileName = new StringBuilder();
                newLogFileName.append(Utilities.normalizePath(System.getProperty("user.home")))
                        .append("open_teradata_viewer_")
                        .append(String.format("%04d", dateTime.getYear()))
                        .append("-")
                        .append(String.format("%02d", dateTime.getMonthOfYear()))
                        .append("-")
                        .append(String.format("%02d", dateTime.getDayOfMonth()))
                        .append(".log");
                logFile = new File(newLogFileName.toString());
                try {
                    logFile.createNewFile();
                } catch (IOException ioe) {
                    ExceptionDialog.notifyException(ioe);
                    UISupport.getDialogs().showErrorMessage("Unable to create the log file.");
                }

                try {
                    bw = new BufferedWriter(new FileWriter(logFile));
                } catch (IOException ioe) {
                    ExceptionDialog.showException(ioe);
                }
            }
            try {
                bw.append(text);
                bw.flush();
            } catch (IOException ioe) {
                ExceptionDialog.showException(ioe);
            }
        }
    }

    public void print(String text) {
        print(text, LogPalette.DEFAULT_LIGHT);
    }

    public void println(String text) {
        print(text + System.getProperty("line.separator"), LogPalette.DEFAULT_LIGHT);
    }

    public void println(String text, Color foregroundColor) {
        print(text + System.getProperty("line.separator"), foregroundColor);
    }

    public void print(Object obj) {
        print(String.valueOf(obj));
    }

    public void println(Object obj) {
        println(String.valueOf(obj));
    }

    public void print(Object obj, Color foregroundColor) {
        print(String.valueOf(obj), foregroundColor);
    }

    public void println(Object obj, Color foregroundColor) {
        println(String.valueOf(obj), foregroundColor);
    }

    /**
     * Removes all the text of the console. The log file is not changed.
     * <p>
     * This must be called on the event dispatch thread.
     */
    public void clear() {
        setText("");
    }

    /**
     * Copies all the text of the console to the clipboard, whatever is
     * selected. The selection and the part of the text that is shown are not
     * changed.
     * <p>
     * This must be called on the event dispatch thread.
     */
    public void copyAll() {
        try {
            Document doc = getDocument();
            Toolkit.getDefaultToolkit().getSystemClipboard()
                    .setContents(new StringSelection(doc.getText(0, doc.getLength())), null);
        } catch (BadLocationException | IllegalStateException e) {
            // The clipboard may be in use by another program
            UIManager.getLookAndFeel().provideErrorFeedback(this);
        }
    }

    /**
     * Creates the menu of the console. It is created every time it is shown,
     * so it is always in the language and in the Look and Feel in use.
     *
     * @return The menu.
     */
    private JPopupMenu createPopupMenu() {
        JPopupMenu popup = new JPopupMenu();
        popup.add(new JMenuItem(new CopyAllAction()));
        popup.addSeparator();
        popup.add(new JMenuItem(new ClearAllAction()));
        return popup;
    }

    /**
     * Shows the menu of the console.
     *
     * @param e The mouse event that asks for the menu, which is shown where
     *        the mouse is.
     */
    private void showPopupMenu(MouseEvent e) {
        createPopupMenu().show(this, e.getX(), e.getY());
    }

    private int getGreatestFileIndex() {
        DateTime dateTime = new DateTime(new java.util.Date());
        StringBuilder fileNameBuilder = new StringBuilder();
        fileNameBuilder.append("open_teradata_viewer_")
                .append(String.format("%04d", dateTime.getYear()))
                .append("-")
                .append(String.format("%02d", dateTime.getMonthOfYear()))
                .append("-")
                .append(String.format("%02d", dateTime.getDayOfMonth()))
                .append(".log-");
        String fileName = fileNameBuilder.toString();
        File userHome = new File(Utilities.normalizePath(System.getProperty("user.home")));
        File[] listedFiles = Utilities.listFiles(userHome);
        Vector<Integer> listedFilesIndexVector = new Vector<>(1, 1);
        for (int i = 0; i < listedFiles.length; i++) {
            if (!listedFiles[i].isDirectory()) {
                if (listedFiles[i].getName().startsWith(fileName)
                        && listedFiles[i].getName().length() > fileName.length()) {
                    try {
                        listedFilesIndexVector.add(Integer.valueOf(
                                listedFiles[i].getName().substring(fileName.length())));
                    } catch (NumberFormatException nfe) {
                        // Suffix is not a valid integer: skip this file
                    }
                }
            }
        }
        if (listedFilesIndexVector.size() == 0) {
            return 1;
        }

        Integer[] listedFilesIndex = new Integer[listedFilesIndexVector.size()];
        int i = 0;
        for (Integer integer : listedFilesIndexVector) {
            listedFilesIndex[i++] = integer;
        }
        Arrays.sort(listedFilesIndex);
        return ++listedFilesIndex[listedFilesIndex.length - 1];
    }
    
    /**
     * Returns the attributes to print a message with.
     *
     * @param color The color the message was printed with.
     * @return The attributes: the color to show the message in, and its kind
     *         if the color follows the Look and Feel.
     */
    private AttributeSet messageAttributes(Color color) {
        LogPalette.Kind kind = LogPalette.kindOf(color);
        SimpleAttributeSet attributes = new SimpleAttributeSet();
        attributes.addAttribute(KIND_ATTRIBUTE, kind);
        StyleConstants.setForeground(attributes,
                kind == LogPalette.Kind.CUSTOM ? color : LogPalette.foreground(kind, isDarkBackground()));
        return attributes;
    }

    /** @return Whether the text of the console is shown on a dark background. */
    private boolean isDarkBackground() {
        return LogPalette.isDark(getBackground(), getForeground());
    }

    /**
     * Returns the font of the text of the console: the default monospaced font
     * of the editor, in the size that the screen needs.
     */
    private static Font getLogFont() {
        Font font = FontUtil.getDefaultMonospacedFont();
        return font.deriveFont((float) SwingUtil.scale(font.getSize()));
    }

    /**
     * Installs the font and the tab stops of the text. This is called again
     * whenever the Look and Feel changes, because the new one gives its own
     * font to the component.
     */
    private void installDefaultStyles() {
        Document doc = getDocument();
        if (!(doc instanceof StyledDocument)) {
            return;
        }

        Font font = getLogFont();
        // With Radiance a change of the font of the component installs the
        // user interface again, which changes the font once more: the font is
        // then set only in the styles of the document
        if (!RadianceUtil.isRadianceInstalled()) {
            setFont(font);
        }
        Style defaultStyle = getStyle(StyleContext.DEFAULT_STYLE);
        if (defaultStyle != null) {
            StyleConstants.setFontFamily(defaultStyle, font.getFamily());
            StyleConstants.setFontSize(defaultStyle, font.getSize());
        }
        setTabSize(font, TAB_SIZE);
    }

    /**
     * Sets the width of a tab.
     *
     * @param font The font of the text.
     * @param tabSize The width of a tab, in characters.
     */
    private void setTabSize(Font font, int tabSize) {
        FontMetrics fm = getFontMetrics(font);
        int tabWidth = fm.charWidth('m') * tabSize;

        // The number of stops is arbitrary: it is the number of tabs that a
        // line can have and be aligned
        TabStop[] tabs = new TabStop[50];
        for (int i = 0; i < tabs.length; i++) {
            tabs[i] = new TabStop((i + 1) * tabWidth);
        }

        SimpleAttributeSet attributes = new SimpleAttributeSet();
        StyleConstants.setTabSet(attributes, new TabSet(tabs));
        StyledDocument doc = getStyledDocument();
        doc.setParagraphAttributes(0, doc.getLength(), attributes, false);
    }

    /**
     * Shows again the messages that follow the Look and Feel in the colors of
     * the background in use, as it may have changed from light to dark or the
     * other way round.
     */
    private void refreshColors() {
        Document doc = getDocument();
        if (!(doc instanceof StyledDocument)) {
            return;
        }

        StyledDocument styledDoc = (StyledDocument) doc;
        boolean dark = isDarkBackground();
        int length = styledDoc.getLength();
        int offset = 0;
        while (offset < length) {
            Element run = styledDoc.getCharacterElement(offset);
            int end = Math.max(Math.min(run.getEndOffset(), length), offset + 1);
            Object kind = run.getAttributes().getAttribute(KIND_ATTRIBUTE);
            if (isPaletteKind(kind)) {
                Color color = LogPalette.foreground((LogPalette.Kind) kind, dark);
                if (!color.equals(StyleConstants.getForeground(run.getAttributes()))) {
                    SimpleAttributeSet attributes = new SimpleAttributeSet();
                    StyleConstants.setForeground(attributes, color);
                    styledDoc.setCharacterAttributes(offset, end - offset, attributes, false);
                }
            }
            // The runs may have been merged or split by the change, but the
            // offsets are the same
            offset = end;
        }

        // The text that is typed or printed next starts with the attributes of
        // the last message
        if (getEditorKit() instanceof StyledEditorKit) {
            MutableAttributeSet input = getInputAttributes();
            Object kind = input.getAttribute(KIND_ATTRIBUTE);
            if (isPaletteKind(kind)) {
                StyleConstants.setForeground(input, LogPalette.foreground((LogPalette.Kind) kind, dark));
            }
        }
    }

    private static boolean isPaletteKind(Object kind) {
        return kind == LogPalette.Kind.DEFAULT || kind == LogPalette.Kind.WARNING;
    }

    /**
     * Overridden to give the text the font and the colors that suit the new
     * Look and Feel, the old ones being the ones of the previous one.
     */
    @Override
    public void updateUI() {
        super.updateUI();
        installDefaultStyles();
        refreshColors();
    }

    /**
     * Refreshes the language for console components.
     * The console doesn't have many localizable strings, but this method
     * is provided for consistency with other GUI components.
     */
    public void refreshLanguage() {
        // Console doesn't have many UI strings to localize
        // This method is here for consistency and future extensions
        repaint();
    }

    /** Shows the menu of the console when the mouse asks for it. */
    private final class PopupListener extends MouseAdapter {

        private void handleMouseEvent(MouseEvent e) {
            // Whether an event asks for a menu depends on the platform: on
            // some of them it is the press of the button, on others its
            // release
            if (e.isPopupTrigger()) {
                showPopupMenu(e);
            }
        }

        @Override
        public void mousePressed(MouseEvent e) {
            handleMouseEvent(e);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            handleMouseEvent(e);
        }
    }

    /** Copies all the text of the console. */
    private final class CopyAllAction extends AbstractAction {

        private static final long serialVersionUID = 3187406615223908861L;

        CopyAllAction() {
            super(LanguageManager.getInstance().getString("console.copy_all"));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            copyAll();
        }
    }

    /** Removes all the text of the console. */
    private final class ClearAllAction extends AbstractAction {

        private static final long serialVersionUID = -5274319087746153390L;

        ClearAllAction() {
            super(LanguageManager.getInstance().getString("console.clear_all"));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            clear();
        }
    }
}