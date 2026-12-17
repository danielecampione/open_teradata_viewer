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

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ItemEvent;
import java.awt.event.ItemListener;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JToolBar;

import net.sourceforge.open_teradata_viewer.ImageManager;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockPosition;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindow;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.UIUtil;

/**
 * A dockable window that acts as a console, with a shell of the operating
 * system, a JavaScript shell and a Ruby shell. It is docked at the bottom of
 * the main window unless the user moves it.
 *
 * @author D. Campione
 */
public class ConsoleWindow extends DockableWindow implements PropertyChangeListener {

    private static final long serialVersionUID = 5396214780613298141L;

    /** The identifier of the window, the one its position is kept under. */
    public static final String ID = "console";

    private static final String TITLE_KEY = "console.window_title";

    private final CardLayout cards;
    private final JPanel mainPanel;
    private final SystemShellTextArea shellTextArea;
    private final JavaScriptShellTextArea jsTextArea;
    private final RubyShellTextArea rubyTextArea;

    private final JToolBar toolbar;
    private final JLabel shellLabel;
    private final JComboBox<String> shellCombo;
    private final StopAction stopAction;

    /**
     * Whether the names of the shells are being shown again in the language
     * that is in use, which is not a choice of the user.
     */
    private boolean refreshingLanguage;

    public ConsoleWindow() {
        super(ID, LanguageManager.getInstance().getString(TITLE_KEY), new BorderLayout());
        setIcon(ImageManager.getImage("/icons/console.png"));
        setPosition(DockPosition.BOTTOM);

        Listener listener = new Listener();

        // Create the main panel, containing the shells
        cards = new CardLayout();
        mainPanel = new JPanel(cards);
        add(mainPanel);

        shellTextArea = new SystemShellTextArea();
        setPrimaryComponent(shellTextArea);
        shellTextArea.addPropertyChangeListener(ConsoleTextArea.PROPERTY_PROCESS_RUNNING, this);
        JScrollPane sp = new JScrollPane(shellTextArea);
        UIUtil.removeTabbedPaneFocusTraversalKeyBindings(sp);
        mainPanel.add(sp, "System");

        jsTextArea = new JavaScriptShellTextArea();
        sp = new JScrollPane(jsTextArea);
        UIUtil.removeTabbedPaneFocusTraversalKeyBindings(sp);
        mainPanel.add(sp, "JavaScript");

        rubyTextArea = new RubyShellTextArea();
        sp = new JScrollPane(rubyTextArea);
        UIUtil.removeTabbedPaneFocusTraversalKeyBindings(sp);
        mainPanel.add(sp, "Ruby");

        // Create a "toolbar" for the shells
        toolbar = new JToolBar();
        toolbar.setFloatable(false);

        shellLabel = new JLabel(ConsoleTextArea.getString("console.shell"));
        Box temp = new Box(BoxLayout.LINE_AXIS);
        temp.add(shellLabel);
        temp.add(Box.createHorizontalStrut(5));
        shellCombo = new JComboBox<>();
        shellCombo.addItemListener(listener);
        addShellNames();
        temp.add(shellCombo);
        temp.add(Box.createHorizontalGlue());
        JPanel temp2 = new JPanel(new BorderLayout());
        temp2.add(temp, BorderLayout.LINE_START);
        toolbar.add(temp2);
        toolbar.add(Box.createHorizontalGlue());

        stopAction = new StopAction(this);
        JButton b = new JButton(stopAction);
        b.setText(null);
        toolbar.add(b);
        add(toolbar, BorderLayout.NORTH);

        // Writes the note on how to use the shell and the first prompt
        clearConsoles();
    }

    /**
     * Puts the names of the shells in the combo box, in the language that is
     * in use.
     */
    private void addShellNames() {
        shellCombo.addItem(ConsoleTextArea.getString("console.shell_system"));
        shellCombo.addItem(ConsoleTextArea.getString("console.shell_javascript"));
        shellCombo.addItem(ConsoleTextArea.getString("console.shell_ruby"));
    }

    /**
     * Clears any text from all consoles.
     */
    public void clearConsoles() {
        rubyTextArea.clear();
        jsTextArea.clear();
        shellTextArea.clear();
    }

    /**
     * Called whenever a process starts or completes.
     */
    @Override
    public void propertyChange(PropertyChangeEvent e) {
        String prop = e.getPropertyName();

        if (ConsoleTextArea.PROPERTY_PROCESS_RUNNING.equals(prop)) {
            boolean running = (Boolean) e.getNewValue();
            stopAction.setEnabled(running);
        }
    }

    /** Shows the texts of the window in the language that is in use. */
    public void refreshLanguage() {
        setDockableWindowName(LanguageManager.getInstance().getString(TITLE_KEY));
        shellLabel.setText(ConsoleTextArea.getString("console.shell"));
        refreshingLanguage = true;
        try {
            int selected = shellCombo.getSelectedIndex();
            shellCombo.removeAllItems();
            addShellNames();
            shellCombo.setSelectedIndex(selected);
        } finally {
            refreshingLanguage = false;
        }
    }

    /**
     * Stops the currently running process, if any.
     */
    public void stopCurrentProcess() {
        shellTextArea.stopCurrentProcess();
    }

    /**
     * Listens for events in this dockable window.
     */
    private final class Listener implements ItemListener {

        @Override
        public void itemStateChanged(ItemEvent e) {
            if (refreshingLanguage) {
                return;
            }

            JComboBox<?> source = (JComboBox<?>) e.getSource();
            if (source == shellCombo) {
                int index = shellCombo.getSelectedIndex();
                if (index == 0) {
                    setPrimaryComponent(shellTextArea);
                    cards.show(mainPanel, "System");
                } else if (index == 1) {
                    setPrimaryComponent(jsTextArea);
                    cards.show(mainPanel, "JavaScript");
                } else if (index == 2) {
                    setPrimaryComponent(rubyTextArea);
                    cards.show(mainPanel, "Ruby");
                }
            }
        }
    }

}
