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
import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.text.MessageFormat;
import java.util.LinkedList;

import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultEditorKit;
import javax.swing.text.Document;
import javax.swing.text.Element;
import javax.swing.text.Style;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.TextAction;
import javax.swing.text.Utilities;

import org.fife.ui.rsyntaxtextarea.RSyntaxDocument;
import org.fife.ui.rsyntaxtextarea.SyntaxScheme;
import org.fife.ui.rsyntaxtextarea.Token;
import org.fife.ui.rtextarea.RTextArea;

import net.sourceforge.open_teradata_viewer.ApplicationFrame;
import net.sourceforge.open_teradata_viewer.editor.OTVSyntaxTextArea;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;

/**
 * Text component that displays a console of some type. This component tries to
 * mimic jEdit's "Console" behavior, since that seemed to work pretty well.
 *
 * @author D. Campione
 */
abstract class ConsoleTextArea extends AbstractConsoleTextArea {

    private static final long serialVersionUID = 7081525342267514126L;

    /**
     * Property change event fired whenever a process is launched or completes.
     */
    public static final String PROPERTY_PROCESS_RUNNING = "ProcessRunning";

    private int inputMinOffs;
    private final LinkedList<String> cmdHistory;
    private int cmdHistoryIndex;

    /**
     * Used to syntax highlight the current text being entered by the user.
     */
    private RSyntaxDocument shDoc;

    /**
     * The maximum number of commands the user can recall.
     */
    private static final int MAX_COMMAND_HISTORY_SIZE = 50;

    /**
     * The maximum number of lines to display in the console.
     */
    private static final int MAX_LINE_COUNT = 1500;

    /**
     * Constructor.
     */
    ConsoleTextArea() {
        installDefaultStyles(false);
        fixKeyboardShortcuts();
        Listener listener = new Listener();
        addMouseListener(listener);
        getDocument().addDocumentListener(listener);
        init();
        cmdHistory = new LinkedList<>();
    }

    /**
     * Appends text in the given style. This method is thread-safe.
     *
     * @param text The text to append.
     * @param style The style to use.
     */
    void append(String text, String style) {
        if (text == null) {
            return;
        }
        if (!text.endsWith("\n")) {
            text += "\n";
        }
        appendImpl(text, style);
    }

    /**
     * Handles updating of the text component. This method is thread-safe.
     *
     * @param text The text to append.
     * @param style The style to apply to the appended text.
     */
    void appendImpl(final String text, final String style) {
        appendImpl(text, style, false);
    }

    /**
     * Handles updating of the text component. This method is thread-safe.
     *
     * @param text The text to append.
     * @param style The style to apply to the appended text.
     * @param treatAsUserInput Whether to treat the text as user input. This
     *        determine whether the user can use backspace to remove this text
     *        or not.
     */
    void appendImpl(final String text, final String style, final boolean treatAsUserInput) {
        // Ensure the meat of this method is done on the EDT, to prevent
        // concurrency errors
        if (SwingUtilities.isEventDispatchThread()) {
            Document doc = getDocument();
            int end = doc.getLength();
            try {
                doc.insertString(end, text, getStyle(style));
            } catch (BadLocationException ble) { // Never happens
                ble.printStackTrace();
            }
            setCaretPosition(doc.getLength());
            if (!treatAsUserInput) {
                inputMinOffs = getCaretPosition();
            }

            // Don't let the console's text get too long
            Element root = doc.getDefaultRootElement();
            int lineCount = root.getElementCount();
            if (lineCount > MAX_LINE_COUNT) {
                int toDelete = lineCount - MAX_LINE_COUNT;
                int endOffs = root.getElement(toDelete - 1).getEndOffset();
                try {
                    doc.remove(0, endOffs);
                    if (!treatAsUserInput) {
                        inputMinOffs -= endOffs;
                    }
                } catch (BadLocationException ble) { // Never happens
                    ble.printStackTrace();
                }
            }
        } else {
            SwingUtilities.invokeLater(() -> appendImpl(text, style, treatAsUserInput));
        }
    }

    /**
     * Appends the prompt to the console, and resets the starting location at
     * which the user can input text. This method is thread-safe.
     */
    protected abstract void appendPrompt();

    /**
     * Clears this console. This should only be called on the EDT.
     */
    public void clear() {
        Document doc = getDocument();
        setSelectionStart(0);
        setSelectionEnd(doc.getLength());
        super.replaceSelection(null);
        append(getUsageNote(), STYLE_STDIN);
        appendPrompt();
    }

    /**
     * Copies all the text of this console to the clipboard, whatever is
     * selected. The selection and the part of the text that is shown are not
     * changed. This should only be called on the EDT.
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

    @Override
    protected JPopupMenu createPopupMenu() {
        JPopupMenu popup = new JPopupMenu();
        popup.add(new JMenuItem(new CopyAllAction()));
        popup.addSeparator();
        popup.add(new JMenuItem(new ClearAllAction()));
        return popup;
    }

    /**
     * Fixes the keyboard shortcuts for this text component so the user cannot
     * accidentally delete any stdout or stderr, only stdin.
     */
    void fixKeyboardShortcuts() {
        InputMap im = getInputMap();
        ActionMap am = getActionMap();
        int ctrl = getToolkit().getMenuShortcutKeyMaskEx();

        // backspace
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0), "backspace");
        Action delegate = am.get(DefaultEditorKit.deletePrevCharAction);
        am.put("backspace", new BackspaceAction(delegate));

        // Just remove "delete previous word" for now, since DefaultEditorKit
        // doesn't expose the delegate for us to call into
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, ctrl), "deletePreviousWord");
        am.put("deletePreviousWord", new DeletePreviousWordAction());

        // delete
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), "delete");
        delegate = am.get(DefaultEditorKit.deleteNextCharAction);
        am.put("delete", new DeleteAction(delegate));

        // Just remove "delete next word" for now, since DefaultEditorKit
        // doesn't expose the delegate for us to call into
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, ctrl), "invalid");

        // up - previous command in history
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_UP, 0), "up");
        am.put("up", new CommandHistoryAction(-1));

        // down - next command in history
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_DOWN, 0), "down");
        am.put("down", new CommandHistoryAction(1));

        // Home - go to start of input area (right after prompt)
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, 0), "home");
        delegate = am.get(DefaultEditorKit.beginLineAction);
        am.put("home", new HomeAction(delegate, false));

        // Shift+Home - Select to start of input area (right after prompt)
        int shift = InputEvent.SHIFT_DOWN_MASK;
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_HOME, shift), "shiftHome");
        delegate = am.get(DefaultEditorKit.selectionBeginLineAction);
        am.put("shiftHome", new HomeAction(delegate, true));

        // Ctrl+A - Select all text entered after the prompt
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, ctrl), "ctrlA");
        delegate = am.get(DefaultEditorKit.selectAllAction);
        am.put("ctrlA", new SelectAllAction(delegate));

        // Enter - submit command entered
        int mod = 0;
        KeyStroke ks = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, mod);
        im.put(ks, "Submit");
        am.put("Submit", new SubmitAction());
    }

    /**
     * Returns the currently entered text.
     *
     * @return The currently entered text.
     */
    String getCurrentInput() {
        int startOffs = inputMinOffs;
        Document doc = getDocument();
        int len = doc.getLength() - startOffs;
        if (len < 0) {
            // They've run a command that prints > MAX_LINE_COUNT lines of
            // output. The input line has scrolled out of view anyway, so
            // nothing to print
            return null;
        }
        try {
            return doc.getText(startOffs, len);
        } catch (BadLocationException ble) {
            ble.printStackTrace();
            return null;
        }
    }

    /**
     * Returns the default monospaced font of the editor, in the size that the
     * screen needs.
     */
    @Override
    protected Font getDefaultFont() {
        Font font = RTextArea.getDefaultFont();
        return font.deriveFont((float) SwingUtil.scale(font.getSize()));
    }

    /**
     * Returns a localized message.
     *
     * @param key The key.
     * @param params Any parameters for the message.
     * @return The localized message.
     */
    static String getString(String key, String... params) {
        String temp = LanguageManager.getInstance().getString(key);
        return MessageFormat.format(temp, (Object[]) params);
    }

    /**
     * Returns the syntax style that should be used for syntax highlighting
     * input in this text area.
     *
     * @return The syntax style.
     */
    protected abstract String getSyntaxStyle();

    /**
     * Returns a usage note for this particular shell.
     *
     * @return The usage note.
     */
    protected abstract String getUsageNote();

    /**
     * Handles the submit of text entered by the user.
     *
     * @param text The text entered by the user.
     */
    protected abstract void handleSubmit(String text);

    /**
     * Allows constructors to do stuff before the initial {@link #clear()}
     * call is made. The default implementation does nothing.
     */
    void init() {
    }

    /**
     * Replaces the command entered thus far with another one. This is used
     * when the user cycles through the command history. This method should
     * only be called on the EDT.
     *
     * @param command The command to replace with.
     */
    private void replaceCommandEntered(String command) {
        setSelectionStart(inputMinOffs);
        setSelectionEnd(getDocument().getLength());
        replaceSelection(command);
    }

    /**
     * Overridden to only allow the user to edit text they have entered (i.e.
     * they can only edit "stdin").
     *
     * @param text The text to replace the selection with.
     */
    @Override
    public void replaceSelection(String text) {
        int start = getSelectionStart();
        StyledDocument doc = (StyledDocument) getDocument();

        // Don't let the user remove any text they haven't typed (stdin)
        if (start < inputMinOffs) {
            setCaretPosition(doc.getLength());
        }

        // JUST IN CASE we aren't an AbstractDocument (paranoid), use remove()
        // and insertString() separately
        try {
            start = getSelectionStart();
            doc.remove(start, getSelectionEnd() - start);
            doc.insertString(start, text, getStyle(STYLE_STDIN));
        } catch (BadLocationException ble) {
            UIManager.getLookAndFeel().provideErrorFeedback(this);
            ble.printStackTrace();
        }
    }

    /**
     * Called when the user toggles whether to syntax highlight user input in
     * the options dialog. This method changes the style of <b>only</b> the
     * current user input to match the new preference. Any previously
     * submitted commands are not re-highlighted.
     */
    void refreshUserInputStyles() {
        // If there's no partial user input, bail early
        int start = inputMinOffs;
        StyledDocument doc = getStyledDocument();
        int end = doc.getLength();
        if (end == start) {
            return;
        }

        syntaxHighlightInput();
    }

    /**
     * Syntax highlights the current input being entered by the user.
     */
    private void syntaxHighlightInput() {
        if (shDoc == null) {
            shDoc = new RSyntaxDocument(getSyntaxStyle());
        }
        StyledDocument doc = getStyledDocument();

        try {
            // The colors are the ones of the editor
            OTVSyntaxTextArea editor = ApplicationFrame.getInstance().getTextComponent();
            if (editor == null) {
                return;
            }
            SyntaxScheme scheme = editor.getSyntaxScheme();
            shDoc.replace(0, shDoc.getLength(), getCurrentInput(), null);
            Token t = shDoc.getTokenListForLine(0);
            int offs = inputMinOffs;

            while (t != null && t.isPaintable()) {
                int type = t.getType();
                org.fife.ui.rsyntaxtextarea.Style style = scheme.getStyle(type);
                Style attrs = doc.addStyle(null, getStyle(STYLE_STDIN));

                Color fg = style.foreground;
                if (fg != null)
                    StyleConstants.setForeground(attrs, fg);
                Color bg = style.background;
                if (bg != null)
                    StyleConstants.setBackground(attrs, bg);

                Font font = style.font;
                if (font != null) {
                    StyleConstants.setBold(attrs, font.isBold());
                    StyleConstants.setItalic(attrs, font.isItalic());
                }
                StyleConstants.setUnderline(attrs, style.underline);

                doc.setCharacterAttributes(offs, t.length(), attrs, true);
                offs += t.length();
                t = t.getNextToken();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /**
     * Clears all text from this text area.
     */
    private class ClearAllAction extends AbstractAction {

        private static final long serialVersionUID = 2905744180631256773L;

        ClearAllAction() {
            putValue(NAME, getString("console.clear_all"));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            clear();
        }
    }

    private class CommandHistoryAction extends AbstractAction {

        private static final long serialVersionUID = -6123598431095562901L;

        private final int amt;

        CommandHistoryAction(int amt) {
            this.amt = amt;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int temp = cmdHistoryIndex + amt;
            if (temp < 0 || temp >= cmdHistory.size()) {
                UIManager.getLookAndFeel().provideErrorFeedback(ConsoleTextArea.this);
                return;
            }
            cmdHistoryIndex = temp;
            String command = cmdHistory.get(cmdHistoryIndex);
            replaceCommandEntered(command);
        }
    }

    /**
     * Copies all text from this text area.
     */
    private class CopyAllAction extends AbstractAction {

        private static final long serialVersionUID = 4970322870461108457L;

        CopyAllAction() {
            putValue(NAME, getString("console.copy_all"));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            copyAll();
        }
    }

    /**
     * Action performed when backspace is pressed.
     */
    private class BackspaceAction extends TextAction {

        private static final long serialVersionUID = -8260154921372055841L;

        /**
         * DefaultEditorKit's DeletePrevCharAction.
         */
        private final Action delegate;

        BackspaceAction(Action delegate) {
            super("backspace");
            this.delegate = delegate;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int start = getSelectionStart();
            int end = getSelectionEnd();
            if (start >= inputMinOffs && end != start) {
                replaceSelection(null);
            } else if (start <= inputMinOffs) {
                UIManager.getLookAndFeel().provideErrorFeedback(ConsoleTextArea.this);
                if (start < inputMinOffs) {
                    // Don't jump to the end of input if we were at the start
                    setCaretPosition(getDocument().getLength());
                }
            } else {
                delegate.actionPerformed(e);
            }
        }
    }

    /**
     * Action performed when delete is pressed.
     */
    private class DeleteAction extends TextAction {

        private static final long serialVersionUID = 3714008263579461930L;

        /**
         * DefaultEditorKit's DeleteNextCharAction.
         */
        private final Action delegate;

        DeleteAction(Action delegate) {
            super("delete");
            this.delegate = delegate;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int start = getSelectionStart();
            if (start < inputMinOffs) {
                UIManager.getLookAndFeel().provideErrorFeedback(ConsoleTextArea.this);
            } else {
                delegate.actionPerformed(e);
            }
        }
    }

    /**
     * Deletes the previous word.
     */
    private class DeletePreviousWordAction extends TextAction {

        private static final long serialVersionUID = 5532801745129940836L;

        DeletePreviousWordAction() {
            super("deletePreviousWord");
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int start = getSelectionStart();
            int end = getSelectionEnd();
            if (start >= inputMinOffs && end != start) {
                replaceSelection(null);
                return;
            } else if (start <= inputMinOffs) {
                UIManager.getLookAndFeel().provideErrorFeedback(ConsoleTextArea.this);
                return;
            }
            try {
                end = Utilities.getPreviousWord(ConsoleTextArea.this, start);
                if (end >= inputMinOffs) { // Should always be true
                    int offs = Math.min(start, end);
                    int len = Math.abs(end - start);
                    getDocument().remove(offs, len);
                }
            } catch (BadLocationException ble) {
                ble.printStackTrace(); // Never happens
            }
        }
    }

    /**
     * Moves the caret to the beginning of the input area.
     */
    private class HomeAction extends AbstractAction {

        private static final long serialVersionUID = -3908174466219338710L;

        private final Action delegate;
        private final boolean select;

        HomeAction(Action delegate, boolean select) {
            this.delegate = delegate;
            this.select = select;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            if (select) {
                int dot = getCaretPosition();
                if (dot >= inputMinOffs) {
                    moveCaretPosition(inputMinOffs);
                } else { // Gotta do something - just do default
                    delegate.actionPerformed(e);
                }
            } else {
                setCaretPosition(inputMinOffs);
            }
        }
    }

    /**
     * Listens for events in this text area.
     */
    private final class Listener extends MouseAdapter implements DocumentListener {

        @Override
        public void changedUpdate(DocumentEvent e) {
        }

        private void handleDocumentEvent() {
            // Can't update Document in DocumentListener directly
            SwingUtilities.invokeLater(ConsoleTextArea.this::syntaxHighlightInput);
        }

        private void handleMouseEvent(MouseEvent e) {
            if (e.isPopupTrigger()) {
                showPopupMenu(e);
            }
        }

        @Override
        public void insertUpdate(DocumentEvent e) {
            handleDocumentEvent();
        }

        @Override
        public void mousePressed(MouseEvent e) {
            handleMouseEvent(e);
        }

        @Override
        public void mouseReleased(MouseEvent e) {
            handleMouseEvent(e);
        }

        @Override
        public void removeUpdate(DocumentEvent e) {
            handleDocumentEvent();
        }
    }

    /**
     * Called when the user presses Ctrl+A.
     */
    private class SelectAllAction extends TextAction {

        private static final long serialVersionUID = 8113629042976210385L;

        /**
         * DefaultEditorKit's SelectAllAction.
         */
        private final Action delegate;

        SelectAllAction(Action delegate) {
            super("SelectAll");
            this.delegate = delegate;
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            int start = getSelectionStart();
            if (start >= inputMinOffs) { // Select current command only
                setSelectionStart(inputMinOffs);
                setSelectionEnd(getDocument().getLength());
            } else { // Not after the prompt - just select everything
                delegate.actionPerformed(e);
            }
        }
    }

    /**
     * Called when the user presses Enter. Submits the command they entered.
     */
    private final class SubmitAction extends AbstractAction {

        private static final long serialVersionUID = -4731905260418872016L;

        @Override
        public void actionPerformed(ActionEvent e) {
            Document doc = getDocument();
            int dot = getCaretPosition();
            if (dot < inputMinOffs) {
                setCaretPosition(doc.getLength());
                UIManager.getLookAndFeel().provideErrorFeedback(ConsoleTextArea.this);
                return;
            }

            int startOffs = inputMinOffs;
            int len = doc.getLength() - startOffs;
            setCaretPosition(doc.getLength()); // Might be in middle of line
            ConsoleTextArea.super.replaceSelection("\n");

            // If they didn't enter any text, don't launch a process
            if (len == 0) {
                appendPrompt();
                return;
            }
            String text;
            try {
                text = getText(startOffs, len).trim();
            } catch (BadLocationException ble) { // Never happens
                ble.printStackTrace();
                return;
            }
            if (text.isEmpty()) {
                appendPrompt();
                return;
            }

            handleSubmit(text);

            // Update the command history
            cmdHistory.add(text);
            if (cmdHistory.size() > MAX_COMMAND_HISTORY_SIZE) {
                // We only add one at a time, so only ever have to remove one
                cmdHistory.removeFirst();
            }
            cmdHistoryIndex = cmdHistory.size();
        }
    }

}
