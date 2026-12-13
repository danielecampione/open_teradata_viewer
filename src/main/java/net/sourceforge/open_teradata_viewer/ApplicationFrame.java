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

import java.awt.AlphaComposite;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.text.MessageFormat;
import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLayer;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JToggleButton;
import javax.swing.JTree;
import javax.swing.KeyStroke;
import javax.swing.LookAndFeel;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingUtilities;
import javax.swing.ToolTipManager;
import javax.swing.UIManager;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;
import javax.swing.plaf.LayerUI;
import javax.swing.text.BadLocationException;
import javax.swing.text.DefaultCaret;
import javax.swing.tree.TreeNode;

import org.fife.rsta.ac.LanguageSupport;
import org.fife.rsta.ac.LanguageSupportFactory;
import org.fife.rsta.ac.java.JavaLanguageSupport;
import org.fife.rsta.ui.CollapsibleSectionPanel;
import org.fife.rsta.ui.search.AbstractSearchDialog;
import org.fife.rsta.ui.search.FindDialog;
import org.fife.rsta.ui.search.FindToolBar;
import org.fife.rsta.ui.search.ReplaceDialog;
import org.fife.rsta.ui.search.ReplaceToolBar;
import org.fife.rsta.ui.search.SearchEvent;
import org.fife.rsta.ui.search.SearchListener;
import org.fife.ui.autocomplete.AutoCompletion;
import org.fife.ui.autocomplete.BasicCompletion;
import org.fife.ui.autocomplete.CompletionProvider;
import org.fife.ui.autocomplete.DefaultCompletionProvider;
import org.fife.ui.autocomplete.LanguageAwareCompletionProvider;
import org.fife.ui.rsyntaxtextarea.ErrorStrip;
import org.fife.ui.rsyntaxtextarea.FileLocation;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rsyntaxtextarea.spell.SpellingParser;
import org.fife.ui.rtextarea.Gutter;
import org.fife.ui.rtextarea.RecordableTextAction;
import org.fife.ui.rtextarea.RTextArea;
import org.fife.ui.rtextarea.RTextScrollPane;
import org.fife.ui.rtextarea.SearchContext;
import org.fife.ui.rtextarea.SearchEngine;
import org.fife.ui.rtextarea.SearchResult;
import org.fife.ui.rtextarea.ToolTipSupplier;

import net.sourceforge.open_teradata_viewer.ConnectionData.DatabaseType;
import net.sourceforge.open_teradata_viewer.actions.Actions;
import net.sourceforge.open_teradata_viewer.actions.SchemaBrowserAction;
import net.sourceforge.open_teradata_viewer.actions.ThemeAction;
import net.sourceforge.open_teradata_viewer.actions.ToggleSpellCheckingAction;
import net.sourceforge.open_teradata_viewer.console.ConsoleWindow;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockLayoutSettings;
import net.sourceforge.open_teradata_viewer.dockablewindows.DockableWindowPanel;
import net.sourceforge.open_teradata_viewer.editor.DocumentTabs;
import net.sourceforge.open_teradata_viewer.editor.EditorDocument;
import net.sourceforge.open_teradata_viewer.editor.EditorSettings;
import net.sourceforge.open_teradata_viewer.editor.EncodingChoice;
import net.sourceforge.open_teradata_viewer.editor.FileSnapshot;
import net.sourceforge.open_teradata_viewer.editor.FileSyntaxStyle;
import net.sourceforge.open_teradata_viewer.editor.LineEnding;
import net.sourceforge.open_teradata_viewer.editor.SearchMarks;
import net.sourceforge.open_teradata_viewer.editor.TabToolTip;
import net.sourceforge.open_teradata_viewer.editor.TextFileCodec;
import net.sourceforge.open_teradata_viewer.editor.OTVSyntaxTextArea;
import net.sourceforge.open_teradata_viewer.editor.autocomplete.SQLCellRenderer;
import net.sourceforge.open_teradata_viewer.editor.macros.Macro;
import net.sourceforge.open_teradata_viewer.editor.macros.MacroManager;
import net.sourceforge.open_teradata_viewer.editor.search.OTVGoToDialog;
import net.sourceforge.open_teradata_viewer.editor.xml_tools.XMLBeautifier;
import net.sourceforge.open_teradata_viewer.graphic_viewer.GraphicViewer;
import net.sourceforge.open_teradata_viewer.graphic_viewer.GraphicViewerDocument;
import net.sourceforge.open_teradata_viewer.graphic_viewer.UndoMgr;
import net.sourceforge.open_teradata_viewer.help.HelpViewerWindow;
import net.sourceforge.open_teradata_viewer.plugin.EntryDescriptor;
import net.sourceforge.open_teradata_viewer.plugin.IPluginEntry;
import net.sourceforge.open_teradata_viewer.plugin.PluginFactory;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.StringUtil;
import net.sourceforge.open_teradata_viewer.util.RadianceUtil;
import net.sourceforge.open_teradata_viewer.util.SwingUtil;
import net.sourceforge.open_teradata_viewer.util.UIUtil;
import net.sourceforge.open_teradata_viewer.util.Utilities;

/**
 * The main frame.
 *
 * @author D. Campione
 *
 */
public class ApplicationFrame extends JFrame implements SyntaxConstants, SearchListener, HyperlinkListener, LanguageManager.LanguageChangeListener {

    private static final long serialVersionUID = -8572855678886323789L;

    private static ApplicationFrame APPLICATION_FRAME;
    // The colors of a normal message and of a warning of the log, as they look
    // on a light background: the log shows them in the colors that suit its
    // background
    public static final Color DEFAULT_FOREGROUND_COLOR_LOG = LogPalette.DEFAULT_LIGHT;
    public static final Color WARNING_FOREGROUND_COLOR_LOG = LogPalette.WARNING_LIGHT;
    public static final int MAX_CHARACTERS_LOG = 100000;
    /** Shared variable used by LookAndFeelAction and ApplicationMenuBar. */
    public static final String LAF_MENU_LABEL = "Look & Feel";

    /** The log of the application. */
    private LogPane log;

    /** The window that shows the log. */
    private LogWindow logWindow;

    /** The window that holds the shell. */
    private ConsoleWindow consoleWindow;

    /** The panel that holds the main content and the windows docked around it. */
    private DockableWindowPanel dockableWindowPanel;

    /**
     * The document currently shown in the editor: it groups the text area, the
     * scroll pane, the auto-completion and the source tree.
     */
    private EditorDocument currentDocument;

    /**
     * The tabs holding all the documents of the editor. Their settings (theme,
     * font, wrapping of the lines, ...) are shared: a change is applied to every
     * one of them, see {@link #forEachDocument(Consumer)}.
     */
    private DocumentTabs documentTabs;

    /**
     * The split pane with the editor above and the results of the current
     * document below.
     */
    private JSplitPane workArea;

    /** The number given to the last document created. */
    private int documentCounter;
    private HelpViewerWindow helpFrame;
    private GraphicViewer graphicViewer;
    private ApplicationMenuBar menubar;
    private ApplicationToolBar toolbar;

    /** The schema browser toggle button. */
    private JToggleButton schemaBrowserToggleButton = new JToggleButton();

    /** The split pane that shows or hides the schema browser. */
    private JSplitPane splitPane;

    /** The scrollpane containing the schema browser. */
    private JScrollPane rightComponent;

    private boolean fullScreenMode;
    private DisplayChanger displayChanger;

    private FindDialog findDialog;
    private ReplaceDialog replaceDialog;
    private OTVGoToDialog _OTVGoToDialog;
    private CaretListenerLabel caretListenerLabel;
    private CollapsibleSectionPanel csp;
    private FindToolBar findToolBar;
    private ReplaceToolBar replaceToolBar;

    /** Used to dynamically load 3rd-party LookAndFeels. */
    private ThirdPartyLookAndFeelManager lafManager;

    private SpellingParser spellingParser;

    private boolean doFileSizeCheck;
    private float maxFileSize; // In MB

    private DatabaseType databaseType;

    public ApplicationFrame() {
        super(Main.APPLICATION_NAME);
        APPLICATION_FRAME = this;

        // Register for language change notifications
        LanguageManager.getInstance().addLanguageChangeListener(this);
    }

    /**
     * Shows the splash screen and then the window. The window is created
     * later, on the event thread: when this method returns it does not exist
     * yet.
     *
     * @param filesToOpen The files to open in the editor once the window is
     *        shown, in the given order.
     */
    public void drawIt(List<File> filesToOpen) {
        // Create the splash screen, if this application has one
        final SplashScreen splashScreen = createSplashScreen();
        if (splashScreen != null) {
            splashScreen.setVisible(true);
        }

        // Do the rest of this stuff "later", so that the EDT has time to
        // actually display the splash screen and update it
        SwingUtilities.invokeLater(new StartupRunnable(splashScreen, filesToOpen));
    }

    public void installPlugins() {
        Drivers.setInitialized(false);
        try {
            Drivers.initialize();
        } catch (ClassNotFoundException cnfe) {
            // A driver class name is configured (Config/"Edit drivers")
            // but wasn't found. Previously this was silently swallowed
            // by the catch-all below, leaving no clue until a later,
            // seemingly unrelated "No suitable driver" error when
            // actually connecting - surface it in the log instead,
            // exactly as editDrivers() already does for the same case.
            getLog().println(cnfe.getMessage(), WARNING_FOREGROUND_COLOR_LOG);
        } catch (Exception e) {
            ExceptionDialog.ignoreException(e);
        }

        String pluginsPath = "./";
        // The PluginFactory is instantiated
        PluginFactory pluginFactory = new PluginFactory(pluginsPath);
        // The application obtains the loaded EntryDescriptors
        Collection<EntryDescriptor> pluginsCollection = pluginFactory.getAllEntryDescriptor();
        if (pluginsCollection == null) { // No JAR file in the plugins path
            return;
        }
        Iterator<EntryDescriptor> pluginsIterator = pluginsCollection.iterator();
        // Searching for plugins..
        while (pluginsIterator.hasNext()) {
            EntryDescriptor entryDescriptor = pluginsIterator.next();
            IPluginEntry pluginEntry = pluginFactory.getPluginEntry(entryDescriptor.getId());
        }
    }

    /**
     * Updates the look and feel for all components and windows in this
     * <code>ApplicationFrame</code> instance. This method assumes that
     * <code>setLookAndFeel(lnf)</code> has already been called.
     *
     * @param lnf The new look and feel.
     */
    public void updateLookAndFeel(LookAndFeel lnf) {
        try {
            Dimension size = getSize();

            // Update all components in this frame
            SwingUtilities.updateComponentTreeUI(this);
            pack();
            setSize(size);

            for (Frame f : ApplicationFrame.getFrames()) {
                SwingUtilities.updateComponentTreeUI(f);
                for (Window w : f.getOwnedWindows()) {
                    SwingUtilities.updateComponentTreeUI(w);
                    size = w.getSize();
                    w.pack();
                    w.setSize(size);
                }
            }
        } catch (Exception e) {
            ExceptionDialog.showException(e);
        }
    }

    private JSplitPane createWorkArea() {
        JSplitPane queryArea = new JSplitPane(JSplitPane.VERTICAL_SPLIT, createEditor(), createTable());
        queryArea.setOneTouchExpandable(true);
        workArea = queryArea;

        // Fix HiDPI: Scale size and divider position
        queryArea.setDividerSize(SwingUtil.scale(4));
        queryArea.setDividerLocation(SwingUtil.scale(200));

        return queryArea;
    }

    private OTVSyntaxTextArea createTextArea() {
        OTVSyntaxTextArea textArea = new OTVSyntaxTextArea();
        textArea.setTabsEmulated(true);
        textArea.setTabSize(XMLBeautifier.DEFAULT_TAB_SIZE);
        textArea.setCaretPosition(0);
        textArea.requestFocusInWindow();
        textArea.setMarkOccurrences(true);
        return textArea;
    }

    private JPanel createEditor() {
        doFileSizeCheck = true;
        maxFileSize = 1;

        JPanel globalQueryEditorPanel = new JPanel(new BorderLayout());
        JPanel contentPane = new JPanel(new BorderLayout());
        boolean isConnected = Context.getInstance().getConnectionData() != null;
        Actions.SCHEMA_BROWSER.setEnabled(isConnected);
        setToolbar(new ApplicationToolBar(schemaBrowserToggleButton));
        globalQueryEditorPanel.add(getToolbar(), BorderLayout.NORTH);

        LanguageSupportFactory lsf = LanguageSupportFactory.get();
        LanguageSupport support = lsf.getSupportFor(SYNTAX_STYLE_JAVA);
        JavaLanguageSupport jls = (JavaLanguageSupport) support;
        try {
            jls.getJarManager().addCurrentJreClassFileSource();
        } catch (IOException ioe) {
            ExceptionDialog.hideException(ioe);
        }

        documentTabs = new DocumentTabs(new DocumentTabsHost());
        EditorDocument document = createDocument(ThemeAction.DEFAULT_THEME_XML);
        document.setNumber(++documentCounter);
        documentTabs.add(document, true);
        setCurrentDocument(document);
        csp.add(documentTabs.getComponent());
        contentPane.add(csp, BorderLayout.CENTER);
        splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, contentPane, null);

        globalQueryEditorPanel.add(splitPane, BorderLayout.CENTER);

        // Create the status area
        JPanel statusPane = new JPanel(new GridLayout(1, 1));
        caretListenerLabel = new CaretListenerLabel("Ready.");
        statusPane.add(caretListenerLabel);
        globalQueryEditorPanel.add(statusPane, BorderLayout.PAGE_END);

        document.getTextArea().addCaretListener(caretListenerLabel);

        addSyntaxHighlighting(document);

        return globalQueryEditorPanel;
    }

    /**
     * Creates a document of the editor: the text area, the scroll pane with its
     * gutter, the area showing the source tree and the error strip, with the
     * given theme applied. The document is not added to the window yet and its
     * syntax highlighting is set up separately, see
     * {@link #addSyntaxHighlighting(EditorDocument)}.
     *
     * @param themeXml The resource of the theme to apply.
     * @return The new document.
     */
    private EditorDocument createDocument(String themeXml) {
        // Dummy tree keeps JViewport's "background" looking right initially
        JTree dummy = new JTree((TreeNode) null);
        JScrollPane treeSP = new JScrollPane(dummy);

        OTVSyntaxTextArea textArea = createTextArea();
        LanguageSupportFactory.get().register(textArea);
        ToolTipManager.sharedInstance().registerComponent(textArea);

        RTextScrollPane textScrollPane = new RTextScrollPane(textArea, true);
        textScrollPane.setIconRowHeaderEnabled(true);

        LayerUI<JComponent> layerUI = new WallpaperLayerUI();
        JLayer<JComponent> jlayer = new JLayer<>(treeSP, layerUI);
        final JSplitPane sp = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, jlayer, textScrollPane);
        SwingUtilities.invokeLater(() -> {
            sp.setDividerLocation(0.25);
        });
        sp.setContinuousLayout(true);
        Gutter gutter = textScrollPane.getGutter();
        gutter.setBookmarkingEnabled(true);
        gutter.setBookmarkIcon(ImageManager.getImage("/icons/bookmark.png"));
        textScrollPane.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS);
        // Applied only now that the editor sits in its scroll pane, so that the
        // theme styles the gutter as well
        try {
            ThemeAction.applyTheme(textArea, themeXml);
        } catch (IOException ioe) {
            ExceptionDialog.hideException(ioe);
        }
        ErrorStrip errorStrip = new ErrorStrip(textArea);

        // Ctrl+PageDown and Ctrl+PageUp change the tab also when the text area
        // has the focus: the scroll pane that contains it would otherwise use
        // them to scroll horizontally, before the menu gets them
        int shortcutMask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        InputMap inputMap = textArea.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = textArea.getActionMap();
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_DOWN, shortcutMask), "otvNextTab");
        actionMap.put("otvNextTab", Actions.FILE_NEXT_TAB);
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_PAGE_UP, shortcutMask), "otvPreviousTab");
        actionMap.put("otvPreviousTab", Actions.FILE_PREVIOUS_TAB);

        ResultSetTable resultSetTable = new ResultSetTable();
        JScrollPane resultScrollPane = new JScrollPane(resultSetTable);
        return new EditorDocument(textArea, textScrollPane, treeSP, sp, errorStrip, new DocumentState(),
                resultSetTable, resultScrollPane);
    }

    /**
     * Makes the given document the one shown in the editor: the shared accessors
     * of the application ({@link #getTextComponent()}, {@link Context} and
     * {@link ResultSetTable#getInstance()}) refer to it from now on.
     *
     * @param document The document to show.
     */
    private void setCurrentDocument(EditorDocument document) {
        currentDocument = document;
        Context.getInstance().setDocumentState(document.getState());
        ResultSetTable.setCurrent(document.getResultSetTable());
    }

    /** Creates our Find and Replace dialogs. */
    public void initSearchDialogs() {
        setFindDialog(new FindDialog(this, this));
        setReplaceDialog(new ReplaceDialog(this, this));

        // This ties the properties of the two dialogs together (match case,
        // regex, etc..)
        SearchContext context = findDialog.getSearchContext();
        replaceDialog.setSearchContext(context);

        // Create tool bars and tie their search contexts together also
        setFindToolBar(new FindToolBar(this));
        findToolBar.setSearchContext(context);
        setReplaceToolBar(new ReplaceToolBar(this));
        replaceToolBar.setSearchContext(context);
    }

    private void addSyntaxHighlighting(EditorDocument document) {
        OTVSyntaxTextArea textArea = document.getTextArea();

        //      Syntax highlighting solutions tried so far:

        //      1 jEdit Syntax Package
        //        http://syntax.jedit.org/
        //        Not pluggable on JTextComponent, needed to use custom JEditTextArea, too heavy and all the wrong features

        //        syntax.SyntaxDocument doc = new SyntaxDocument();
        //        doc.setTokenMarker(new TSQLTokenMarker());
        //        text.setDocument(doc);

        //      2 http://www.discoverteenergy.com/files/SyntaxDocument.java
        //        Highlighting comments doesn't work well

        //        text = new JEditorPane();
        //        ((JEditorPane) text).setEditorKit(new StyledEditorKit() {
        //            public Document createDefaultDocument() {
        //                return new SyntaxDocument();
        //            }
        //        });

        //      3 com.Ostermiller.Syntax
        //        http://ostermiller.org/syntax/
        //        Strings in quotes aren't highlighted in real-time

        //        HighlightedDocument doc = new HighlightedDocument();
        //        doc.setHighlightStyle(HighlightedDocument.SQL_STYLE);
        //        text.setDocument(doc);

        //      4 JSyntaxColor
        //        http://www.japisoft.com/syntaxcolor/
        //        Not free and not open source

        //      5 Colorer
        //        http://colorer.sourceforge.net/
        //        OS dependant (dll files and stuff)

        //      6 CodeDocument
        //        http://forum.java.sun.com/thread.jspa?forumID=57&threadID=607646
        //        Lot of bugs

        //        text.setDocument(new CodeDocument());

        //      7 SyntaxHighlighter
        //        http://www.cs.bris.ac.uk/Teaching/Resources/COMS30122/tools/
        //        stops recolouring after a while

        //        Scanner scanner = new JavaScanner();
        //        text = new SyntaxHighlighter(24, 80, scanner);

        //      8 jsyntaxpane
        //        http://code.google.com/p/jsyntaxpane/
        //        Good work, but a customizable editor is better

        //      9 RSyntaxTextArea
        //        @see org.fife.ui.rsyntaxtextarea.RSyntaxTextArea
        //        Looks great, let's use it!
        textArea.setSyntaxEditingStyle(SYNTAX_STYLE_SQL);
        textArea.setCodeFoldingEnabled(true);

        CompletionProvider provider = createCompletionProvider();
        // Install auto-completion onto our text area
        AutoCompletion autoCompletion = new AutoCompletion(provider);
        document.setAutoCompletion(autoCompletion);
        autoCompletion.setListCellRenderer(new SQLCellRenderer());
        autoCompletion.setShowDescWindow(true);
        autoCompletion.setParameterAssistanceEnabled(true);
        autoCompletion.install(textArea);

        textArea.setToolTipSupplier((ToolTipSupplier) provider);
        ToolTipManager.sharedInstance().registerComponent(textArea);

        textArea.addHyperlinkListener(this);
    }

    private JScrollPane createTable() {
        return currentDocument.getResultScrollPane();
    }

    public void updateTitle() {
        boolean isConnected = Context.getInstance().getConnectionData() != null;
        setTitle(isConnected ? Context.getInstance().getConnectionData().getName() + " - " + Main.APPLICATION_NAME
                : Main.APPLICATION_NAME);
    }

    /**
     * Puts the docked windows where they were when the application was last
     * closed. If the settings cannot be read the windows stay where they are
     * by default.
     */
    private void restoreDockedWindows() {
        try {
            dockableWindowPanel.restoreLayout(Config.getSettings(DockLayoutSettings.PREFIX));
        } catch (Exception e) {
            ExceptionDialog.ignoreException(e);
        }
    }

    /**
     * Keeps where the docked windows are, to put them there at the next
     * start. Closing the application does not depend on it.
     */
    private void saveDockedWindows() {
        try {
            if (dockableWindowPanel != null) {
                Config.saveSettings(dockableWindowPanel.saveLayout());
            }
        } catch (Exception e) {
            ExceptionDialog.ignoreException(e);
        }
    }

    /** Handles the window closing. */
    public void handleWindowClose() {
        saveDockedWindows();
        boolean isConnected = Context.getInstance().getConnectionData() != null;
        if (isConnected) {
            Actions.DISCONNECT.actionPerformed(new ActionEvent(this, 0, null));
        }

        csp.hideBottomComponent();
        setCollapsibleSectionPanel(null);
        if (findToolBar != null) {
            setFindToolBar(null);
        }
        if (replaceToolBar != null) {
            setReplaceToolBar(null);
        }
        if (replaceDialog != null) {
            if (replaceDialog.isVisible()) {
                replaceDialog.setVisible(false);
            }
            replaceDialog.dispose();
            setReplaceDialog(null);
        }
        if (findDialog != null) {
            if (findDialog.isVisible()) {
                findDialog.setVisible(false);
            }
            findDialog.dispose();
            setFindDialog(null);
        }
        if (_OTVGoToDialog != null) {
            _OTVGoToDialog.dispose();
            _OTVGoToDialog = null;
        }

        if (helpFrame != null) {
            helpFrame.dispose();
            helpFrame = null;
        }
        if (graphicViewer != null) {
            graphicViewer.dispose();
            graphicViewer = null;
        }

        deleteHelpFiles();
        try {
            if (getLog().bw != null) {
                getLog().bw.close();
            }
        } catch (IOException ioe) {
            ExceptionDialog.ignoreException(ioe);
        }

        for (EditorDocument document : getDocuments()) {
            document.disposeSourceTree();
        }

        dispose();
        AWTExceptionHandler.shutdown();
    }

    private void deleteHelpFiles() {
        String tmpDir = Utilities.normalizePath(System.getProperty("java.io.tmpdir"));
        String dirToDelete[] = { tmpDir + "help" + File.separator + "images" + File.separator,
                tmpDir + "help" + File.separator };

        for (String element : dirToDelete) {
            File[] files = Utilities.listFiles(new File(element));
            if (files != null) {
                for (File file : files) {
                    Utilities.removeFile(file);
                }
                Utilities.removeFile(new File(element));
            }
        }
    }

    public void destroyObjectChooser() {
        if (rightComponent != null) {
            splitPane.setRightComponent(null);
            rightComponent = null;
            splitPane.setDividerSize(0);
            schemaBrowserToggleButton.setSelected(false);
            Actions.SCHEMA_BROWSER.setEnabled(false);
        }
    }

    public void initializeObjectChooser(final ConnectionData connectionData) {
        new Thread(() -> {
            try {
                // SchemaBrowser extends JTree: all Swing component creation
                // must happen on the Event Dispatch Thread
                SwingUtilities.invokeAndWait(() -> {
                    try {
                        final SchemaBrowser schemaBrowser = new SchemaBrowser(connectionData);
                        if (Actions.SCHEMA_BROWSER instanceof SchemaBrowserAction) {
                            SchemaBrowserAction schemaBrowserAction = (SchemaBrowserAction) Actions.SCHEMA_BROWSER;
                            schemaBrowser.addKeyListener(schemaBrowserAction);
                            schemaBrowser.addMouseListener(schemaBrowserAction);
                        }
                        rightComponent = new JScrollPane(schemaBrowser);
                        schemaBrowser.expand(new String[] { connectionData.getName(), "username", "TABLES" });
                        Actions.SCHEMA_BROWSER.setEnabled(true);
                    } catch (IllegalStateException ise) {
                        // Ignore: connection has been closed
                        ExceptionDialog.ignoreException(ise);
                    }
                });
            } catch (InterruptedException ie) {
                ExceptionDialog.ignoreException(ie);
            } catch (java.lang.reflect.InvocationTargetException ite) {
                ExceptionDialog.ignoreException(ite);
            }
        }).start();
    }

    public void showHideObjectChooser() {
        boolean isConnected = Context.getInstance().getConnectionData() != null;
        if (!isConnected) {
            getLog().println("Connect to a Teradata database to use the Schema Browser functionality.",
                    WARNING_FOREGROUND_COLOR_LOG);
            splitPane.setRightComponent(null);
            splitPane.setDividerSize(0);
            schemaBrowserToggleButton.setSelected(false);
            focusTextArea();
            return;
        }
        if (splitPane.getRightComponent() == null) {
            splitPane.setDividerLocation(.5);
            splitPane.setDividerSize(4);
            splitPane.setRightComponent(rightComponent);
            schemaBrowserToggleButton.setSelected(true);
            getObjectChooser().requestFocus();
        } else {
            splitPane.setRightComponent(null);
            splitPane.setDividerSize(0);
            schemaBrowserToggleButton.setSelected(false);
            focusTextArea();
        }
    }

    public void replaceText(String t) {
        getTextComponent().replaceSelection(t);
    }

    /**
     * Sets the utility used to dynamically load 3rd-party LookAndFeels.
     *
     * @param manager The utility, or <code>null</code> for none.
     * @see #getLookAndFeelManager()
     */
    public void initLookAndFeelManager(ThirdPartyLookAndFeelManager manager) {
        lafManager = manager;

        if (lafManager != null) {
            // We must add our class loader capable of loading 3rd party LaF
            // jars as this property as it is used internally by Swing when
            // loading classes
            ClassLoader cl = lafManager.getLAFClassLoader();
            UIManager.getLookAndFeelDefaults().put("ClassLoader", cl);
        }
    }

    /**
     * Returns the splash screen to display while this GUI application is
     * loading.
     *
     * @return The splash screen. If <code>null</code> is returned, no splash
     *         screen is displayed.
     */
    protected SplashScreen createSplashScreen() {
        String img = "icons/logo.png";
        LanguageManager langManager = LanguageManager.getInstance();
        return new SplashScreen(img, langManager.getString("splash.initializing"));
    }

    public void focusTextArea() {
        getTextComponent().requestFocusInWindow();
    }

    /**
     * Creates the completion provider for a SQL editor. This provider can be
     * shared among multiple editors.
     *
     * @return The provider.
     */
    private CompletionProvider createCompletionProvider() {
        // Create the provider used when typing code
        CompletionProvider codeCP = createCodeCompletionProvider();

        // The provider used when typing a string
        CompletionProvider stringCP = createStringCompletionProvider();

        // The provider used when typing a comment
        CompletionProvider commentCP = createCommentCompletionProvider();

        // Create the "parent" completion provider
        LanguageAwareCompletionProvider provider = new LanguageAwareCompletionProvider(codeCP);
        provider.setStringCompletionProvider(stringCP);
        provider.setCommentCompletionProvider(commentCP);

        return provider;
    }

    /**
     * Returns the provider to use when editing code.
     *
     * @return The provider.
     * @see #createCommentCompletionProvider()
     * @see #createStringCompletionProvider()
     */
    private CompletionProvider createCodeCompletionProvider() {
        // Add completions for the SQL standard library
        DefaultCompletionProvider cp = new DefaultCompletionProvider();

        // First try loading resource (running from demo jar), then try
        // accessing file (debugging in Eclipse)
        ClassLoader cl = getClass().getClassLoader();
        InputStream in = cl.getResourceAsStream("res/sql.xml");
        try {
            if (in != null) {
                cp.loadFromXML(in);
                in.close();
            } else {
                cp.loadFromXML(new File("res/sql.xml"));
            }
        } catch (IOException ioe) {
            ExceptionDialog.hideException(ioe);
        }

        return cp;
    }

    /**
     * Returns the completion provider to use when the caret is in a string.
     *
     * @return The provider.
     * @see #createCodeCompletionProvider()
     * @see #createCommentCompletionProvider()
     */
    private CompletionProvider createStringCompletionProvider() {
        DefaultCompletionProvider cp = new DefaultCompletionProvider();
        cp.addCompletion(new BasicCompletion(cp, "%c", "char", "Prints a character"));
        cp.addCompletion(new BasicCompletion(cp, "%i", "signed int", "Prints a signed integer"));
        cp.addCompletion(new BasicCompletion(cp, "%f", "float", "Prints a float"));
        cp.addCompletion(new BasicCompletion(cp, "%s", "string", "Prints a string"));
        cp.addCompletion(new BasicCompletion(cp, "%u", "unsigned int", "Prints an unsigned integer"));
        cp.addCompletion(new BasicCompletion(cp, "\\n", "Newline", "Prints a newline"));
        return cp;
    }

    /**
     * Returns the provider to use when in a comment.
     *
     * @return The provider.
     * @see #createCodeCompletionProvider()
     * @see #createStringCompletionProvider()
     */
    private CompletionProvider createCommentCompletionProvider() {
        DefaultCompletionProvider cp = new DefaultCompletionProvider();
        cp.addCompletion(new BasicCompletion(cp, "TODO:", "A to-do reminder"));
        cp.addCompletion(new BasicCompletion(cp, "FIXME:", "A bug that needs to be fixed"));
        return cp;
    }

    /**
     * Listens for events from our search dialogs and actually does the dirty
     * work.
     */
    @Override
    public void searchEvent(SearchEvent e) {
        SearchEvent.Type type = e.getType();
        SearchContext context = e.getSearchContext();
        SearchResult result = null;
        OTVSyntaxTextArea textArea = getTextComponent();

        switch (type) {
            default: // Prevent FindBugs warning later
            case MARK_ALL:
                result = SearchEngine.markAll(textArea, context);
                break;
            case FIND:
                result = SearchEngine.find(textArea, context);
                if (!result.wasFound()) {
                    UIManager.getLookAndFeel().provideErrorFeedback(textArea);
                }
                break;
            case REPLACE:
                result = SearchEngine.replace(textArea, context);
                if (!result.wasFound()) {
                    UIManager.getLookAndFeel().provideErrorFeedback(textArea);
                }
                break;
            case REPLACE_ALL:
                result = SearchEngine.replaceAll(textArea, context);
                UISupport.getDialogs().showInfoMessage(result.getCount() + " occurrences replaced.");
                break;
        }

        String text = null;
        if (result.wasFound()) {
            text = "Text found; occurrences marked: " + result.getMarkedCount();
        } else if (type == SearchEvent.Type.MARK_ALL) {
            if (result.getMarkedCount() > 0) {
                text = "Occurrences marked: " + result.getMarkedCount();
            } else {
                text = "";
            }
        } else {
            text = "Text not found";
        }

        caretListenerLabel.setText(text);
    }

    /**
     * Starts a thread to load the spell checker when the app is made visible,
     * since the dictionary is somewhat large (takes 0.9 seconds to load on
     * a 3.0 GHz Core 2 Duo).<p/>
     *
     * This assumes the application will only be made visible once, which is certainly
     * true for our program.
     */
    @Override
    public void addNotify() {
        super.addNotify();
        new Thread() {
            @Override
            public void run() {
                spellingParser = createSpellingParser();
                if (spellingParser != null) {
                    try {
                        File userDict = File.createTempFile("spellDemo", ".txt");
                        userDict.deleteOnExit();
                        spellingParser.setUserDictionary(userDict);
                        System.out.println("User dictionary: " + userDict.getAbsolutePath());
                    } catch (IOException ioe) { // Applets, IO errors
                        System.err.println("Can't open user dictionary: " + ioe.getMessage());
                    } catch (SecurityException se) { // Applets
                        System.err.println("Can't open user dictionary: " + se.getMessage());
                    }
                    SwingUtilities.invokeLater(() -> {
                        // The same parser is used by all the documents: the
                        // parsing is always run by the Swing event thread, one
                        // text area after the other
                        forEachDocument(document -> document.getTextArea().addParser(spellingParser));
                        Actions.TOGGLE_SPELLING_PARSER.setEnabled(true);
                    });
                }
            }
        }.start();
    }

    private SpellingParser createSpellingParser() {
        File zip = new File("english_dic.zip");
        try {
            SpellingParser spellingParser = SpellingParser.createEnglishSpellingParser(zip, true);
            return spellingParser;
        } catch (IOException ioe) {
            ExceptionDialog.hideException(ioe);
        }
        return null;
    }

    @Override
    public void hyperlinkUpdate(HyperlinkEvent e) {
        if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
            URL url = e.getURL();
            if (url == null) {
                UIManager.getLookAndFeel().provideErrorFeedback(null);
            } else {
                Utilities.openURLWithDefaultBrowser(url.toString());
            }
        }
    }

    /**
     * Displays a tree view of the current source code, if available for the
     * current programming language.
     */
    public void refreshSourceTree() {
        currentDocument.refreshSourceTree();
    }

    /**
     * Changes the syntax style of the text of a document and brings up to date
     * what depends on it: the source tree, the menu that shows the style (if the
     * document is the one shown) and the spell checking. The latter is not
     * done by the text area when the style changes, and it depends on the style:
     * the whole text is checked if it is not highlighted, and only its comments
     * and the like otherwise. Nothing is done if the document already has that
     * style. Must be called on the Swing event thread.
     *
     * @param document The document.
     * @param style The new style, one of {@link SyntaxConstants}.
     */
    public void changeSyntaxStyle(EditorDocument document, String style) {
        RSyntaxTextArea textArea = document.getTextArea();
        if (style.equals(textArea.getSyntaxEditingStyle())) {
            return;
        }
        textArea.setSyntaxEditingStyle(style);
        document.refreshSourceTree();
        // The parser is shared by all the documents, and is not installed on the
        // ones where the spell checking is off: then nothing is done
        if (spellingParser != null) {
            textArea.forceReparsing(spellingParser);
        }
        if (menubar != null && document == currentDocument) {
            menubar.selectSyntaxStyle(style);
        }
    }

    public static ApplicationFrame getInstance() {
        return APPLICATION_FRAME;
    }

    /**
     * Implements the <code>ISearchListener</code> interface.
     *
     * @return The selected text in the active text area.
     */
    @Override
    public String getSelectedText() {
        return getTextComponent().getSelectedText();
    }

    public String getText() {
        return getSelectedText() != null ? getSelectedText() : getTextComponent().getText();
    }

    public AutoCompletion getAutoCompletion() {
        return currentDocument == null ? null : currentDocument.getAutoCompletion();
    }

    /**
     * @return The document currently shown in the editor, or <code>null</code>
     *         if the editor has not been created yet.
     */
    public EditorDocument getCurrentDocument() {
        return currentDocument;
    }

    /**
     * @return A snapshot of all the documents of the editor, in the order of
     *         their tabs.
     */
    public List<EditorDocument> getDocuments() {
        return documentTabs == null ? Collections.<EditorDocument>emptyList() : documentTabs.getDocuments();
    }

    /**
     * Runs the given operation on every document of the editor. The settings of
     * the editor are shared by all its documents, so a command that changes one
     * of them has to be applied to each document, not only to the current one.
     *
     * @param operation The operation to run on every document.
     */
    public void forEachDocument(Consumer<EditorDocument> operation) {
        if (documentTabs != null) {
            documentTabs.forEach(operation);
        }
    }

    /**
     * Opens a new empty document, in a new tab, and shows it. Must be called
     * from the Swing event thread.
     *
     * @return The new document, or <code>null</code> if it could not be
     *         opened because a long running action is using the current one.
     */
    public EditorDocument newDocument() {
        if (ThreadedAction.isRunning()) {
            Toolkit.getDefaultToolkit().beep();
            return null;
        }
        EditorDocument document = createAlignedDocument();
        documentTabs.add(document, true);
        return document;
    }

    /**
     * Closes the document currently shown, if the user confirms it. Must be
     * called from the Swing event thread.
     *
     * @return <code>false</code> if the document has not been closed.
     */
    public boolean closeCurrentDocument() {
        return documentTabs.close(documentTabs.getCurrent());
    }

    /**
     * Closes all the documents, asking before each one that has changes. Must be
     * called from the Swing event thread.
     *
     * @return <code>false</code> if some documents have not been closed.
     */
    public boolean closeAllDocuments() {
        return documentTabs.closeAll();
    }

    /**
     * Shows the document of the next tab, going round at the end. Must be called
     * from the Swing event thread.
     */
    public void selectNextDocument() {
        documentTabs.selectRelative(1);
    }

    /**
     * Shows the document of the previous tab, going round at the start. Must be
     * called from the Swing event thread.
     */
    public void selectPreviousDocument() {
        documentTabs.selectRelative(-1);
    }

    /**
     * Updates the title and the tool tip of the tab of every document, for
     * instance after a file has been opened in one of them, or after the
     * encoding or the line ending of one of them has changed. Must be called
     * from the Swing event thread.
     */
    public void refreshTabTitles() {
        if (documentTabs != null) {
            documentTabs.refreshTitles();
        }
    }

    /**
     * Creates a document that is like the one currently shown: it has the same
     * theme, font, options and spell checking, and it is empty, with the SQL
     * syntax. It is not added to the tabs yet.
     *
     * @return The new document.
     */
    private EditorDocument createAlignedDocument() {
        EditorDocument source = currentDocument;
        EditorDocument document = createDocument(ThemeAction.getCurrentThemeXml());
        document.setNumber(++documentCounter);
        addSyntaxHighlighting(document);
        document.getTextArea().addCaretListener(caretListenerLabel);
        if (source != null) {
            EditorSettings.copy(source, document);
            JMenu sourceFoldingMenu = getFoldingMenu(source.getTextArea());
            JMenu foldingMenu = getFoldingMenu(document.getTextArea());
            if (sourceFoldingMenu != null && foldingMenu != null) {
                foldingMenu.setText(sourceFoldingMenu.getText());
            }
        }
        // The action is enabled only once the dictionary has been loaded and the
        // parser added to the documents that existed at that time
        if (Actions.TOGGLE_SPELLING_PARSER.isEnabled() && spellingParser != null
                && ((ToggleSpellCheckingAction) Actions.TOGGLE_SPELLING_PARSER).isSpellCheckEnabled()) {
            document.getTextArea().addParser(spellingParser);
        }
        return document;
    }

    /**
     * Makes the given document, already selected in the tabs, the one the
     * window works on: what depends on the current document is updated.
     *
     * @param document The document now shown.
     */
    private void showDocument(EditorDocument document) {
        EditorDocument previous = currentDocument;
        setCurrentDocument(document);

        // The results of the document are shown below its text
        if (workArea != null) {
            int dividerLocation = workArea.getDividerLocation();
            workArea.setBottomComponent(document.getResultScrollPane());
            workArea.setDividerLocation(dividerLocation);
        }

        if (menubar != null) {
            menubar.refreshEditOptions();
            menubar.selectSyntaxStyle(document.getTextArea().getSyntaxEditingStyle());
        }
        Actions.getInstance().validateActions();
        // The occurrences marked by the search follow the document shown
        SearchMarks.move(previous, document, findDialog == null ? null : findDialog.getSearchContext());
        if (caretListenerLabel != null) {
            caretListenerLabel.refresh(document.getTextArea());
        }
        SwingUtilities.invokeLater(() -> document.getTextArea().requestFocusInWindow());
    }

    /**
     * @return The name of a document: the name of the file it was opened from or
     *         saved in, or a name that tells apart the documents that are not
     *         in a file.
     */
    private String getDocumentName(EditorDocument document) {
        File file = document.getState().getOpenedFile();
        if (file != null) {
            return file.getName();
        }
        String untitled = LanguageManager.getInstance().getString("tab.untitled");
        return document.getNumber() <= 1 ? untitled : untitled + " " + document.getNumber();
    }

    /**
     * @return The title of the tab of a document: its name, marked with an
     *         asterisk if the text has been changed.
     */
    private String getDocumentTitle(EditorDocument document) {
        String name = getDocumentName(document);
        return document.isModified() ? "*" + name : name;
    }

    /**
     * Saves a document as the Save command does. If some text is selected, only
     * that is saved, in a file chosen by the user, see
     * {@link #saveDocumentAs(EditorDocument)}. Otherwise the whole text is
     * saved: in the file of the document, without asking for anything, if it
     * has one, else in a file chosen by the user, which becomes the file of the
     * document. The text is written as it is, whatever the name of the file
     * is. Can be called from any thread.
     *
     * @param document The document to save.
     * @return <code>false</code> if the user gave up, or if nothing has been
     *         saved.
     * @throws Exception If the file cannot be written: the document is left as
     *         it is.
     */
    public boolean saveDocument(final EditorDocument document) throws Exception {
        if (hasSelection(document)) {
            return saveSelection(document);
        }
        return saveWholeText(document);
    }

    /**
     * Saves the text of a document in a file chosen by the user, which is
     * always asked for, also when the document has a file already. If some text
     * is selected, only that is saved: the file does not hold the text of the
     * document then, so the document is not associated with it and no tab is
     * left alone (if the file is the one of the document, its tab asks whether
     * to load the file again, as any other tab holding it does, see
     * {@link FileIO#saveText(String, EditorDocument, boolean)}). Otherwise the
     * whole text is saved and the document becomes the one of that file. The
     * text is written as it is, whatever the name of the file is: a web page is
     * only made by {@link #exportDocumentAsHtml(EditorDocument)}. Can be called
     * from any thread.
     *
     * @param document The document to save.
     * @return <code>false</code> if the user gave up, or if nothing has been
     *         saved.
     * @throws Exception If the file cannot be written.
     */
    public boolean saveDocumentAs(final EditorDocument document) throws Exception {
        if (hasSelection(document)) {
            return saveSelection(document);
        }
        return saveWholeTextInChosenFile(document);
    }

    /**
     * Exports the text of a document as a web page that shows it with the
     * colors of its syntax highlighting, in a file chosen by the user: only the
     * selected text if there is some, otherwise all of it. The page is not the
     * text of the document, so the document is not associated with the file
     * and it is left as it is, see
     * {@link FileIO#exportHtml(String, EditorDocument, boolean)}. If the
     * document has a file, the name that is suggested is its name followed by
     * <code>.html</code>, so that the file itself is not the one suggested to
     * be replaced by the page. Can be called from any thread.
     *
     * @param document The document whose text is exported.
     * @return <code>false</code> if the user gave up, or if nothing has been
     *         exported.
     * @throws Exception If the file cannot be written.
     */
    public boolean exportDocumentAsHtml(final EditorDocument document) throws Exception {
        File openedFile = document.getState().getOpenedFile();
        return FileIO.exportHtml(openedFile == null ? "" : openedFile + ".html", document,
                hasSelection(document)) != null;
    }

    /**
     * @return <code>true</code> if some text is selected in the document. The
     *         selection is read on the thread that owns the text area.
     */
    private boolean hasSelection(final EditorDocument document) throws Exception {
        final boolean[] hasSelection = new boolean[1];
        FileIO.runOnEventThread(() -> {
            RSyntaxTextArea textArea = document.getTextArea();
            hasSelection[0] = textArea.getSelectionStart() != textArea.getSelectionEnd();
        });
        return hasSelection[0];
    }

    /**
     * Saves only the selected text of a document in a file chosen by the user.
     * The document is not associated with the file, see
     * {@link #saveDocumentAs(EditorDocument)}.
     *
     * @return <code>false</code> if the user gave up, or if nothing is selected
     *         anymore.
     */
    private boolean saveSelection(final EditorDocument document) throws Exception {
        File openedFile = document.getState().getOpenedFile();
        return FileIO.saveText(openedFile == null ? "" : openedFile.toString(), document, true) != null;
    }

    /**
     * Saves the whole text of a document, whatever is selected: in its own file
     * if it has one, otherwise in a file chosen by the user. This is also what
     * is done when the user wants to save the changes of a tab that is being
     * closed, as the question is about the text of the tab, not about a part of
     * it.
     *
     * @return <code>false</code> if the user gave up, and the text has not been
     *         saved.
     */
    private boolean saveWholeText(final EditorDocument document) throws Exception {
        File openedFile = document.getState().getOpenedFile();
        if (openedFile == null) {
            return saveWholeTextInChosenFile(document);
        }
        saveWholeTextInOpenedFile(document, openedFile);
        return true;
    }

    /**
     * Saves the whole text of a document in a file chosen by the user, in the
     * encoding chosen by the user, which become the file and the encoding of the
     * document, see {@link FileIO#saveText(String, EditorDocument, boolean)}.
     * The text is highlighted as the name of the file says or, when the name
     * does not tell, as the first line of the text does, if the name is another
     * kind of file than the document had, see
     * {@link FileSyntaxStyle#forSavedAs(File, File, String)}. The other
     * documents holding that file have an old text after that, see
     * {@link #fileWritten(File, EditorDocument)}:
     * {@link FileIO#saveText(String, EditorDocument, boolean)} tells it.
     *
     * @return <code>false</code> if the user gave up, and the text has not been
     *         saved.
     */
    private boolean saveWholeTextInChosenFile(final EditorDocument document) throws Exception {
        File openedFile = document.getState().getOpenedFile();
        final FileIO.SavedText saved = FileIO.saveText(openedFile == null ? "" : openedFile.toString(), document,
                false);
        if (saved == null) {
            return false;
        }
        final File file = saved.getFile();
        // The file is what the document holds now: this is what it is like, so
        // that it is not taken for a change made by someone else
        final FileSnapshot snapshot = FileSnapshot.tryRead(file);
        FileIO.runOnEventThread(() -> {
            document.getState().setOpenedFile(file);
            document.getState().setFileSnapshot(snapshot);
            // What the file is written in, is what the document is read and
            // written in from now on
            document.getState().setEncoding(saved.getEncoding());
            document.getState().setBom(saved.hasBom());
            document.setModified(false);
            document.setOutOfDate(false);
            // The file tells how the text is highlighted, if its name is
            // another kind of file than the document had. A text area is built
            // to look at the text, so it is done on this thread
            String syntaxStyle = FileSyntaxStyle.forSavedAs(openedFile, file, saved.getText());
            if (syntaxStyle != null) {
                changeSyntaxStyle(document, syntaxStyle);
            }
            refreshTabTitles();
        });
        return true;
    }

    /**
     * Writes the whole text of a document in its own file, replacing its
     * content, without asking for anything. The text is written as it is, in
     * the encoding of the document, whatever the name of the file is. Then the
     * document is not out of date anymore and, unless its text has been
     * changed while the file was being written, it is not modified anymore. The
     * other documents holding the file are told that it has been written, see
     * {@link #fileWritten(File, EditorDocument)}.
     *
     * @param document The document to save.
     * @param file The file of the document.
     * @throws Exception If the file cannot be written: the document is left as
     *         it is.
     */
    private void saveWholeTextInOpenedFile(final EditorDocument document, final File file) throws Exception {
        // The text is read, and how many times it has been changed with it, on
        // the thread that owns the text area
        final AtomicReference<String> textRef = new AtomicReference<>();
        final String[] encoding = new String[1];
        final boolean[] bom = new boolean[1];
        final LineEnding[] lineEnding = new LineEnding[1];
        final long[] changeCount = new long[1];
        FileIO.runOnEventThread(() -> {
            RSyntaxTextArea textArea = document.getTextArea();
            try {
                textRef.set(textArea.getDocument().getText(0, textArea.getDocument().getLength()));
            } catch (BadLocationException ble) {
                // The range comes from the text area itself
                throw new IllegalStateException(ble);
            }
            encoding[0] = document.getState().getEncoding();
            bom[0] = document.getState().hasBom();
            lineEnding[0] = document.getState().getLineEnding();
            changeCount[0] = document.getChangeCount();
        });
        // In the encoding the file was read in, with its BOM if it had one, and
        // with its line ending: it is the same file, but for what the user has
        // changed. Nothing is written if the text cannot be represented in that
        // encoding
        FileIO.writeFile(file, FileIO.encodeText(textRef.get(), lineEnding[0], encoding[0],
                TextFileCodec.writesBom(encoding[0], bom[0])));

        // The file is what the document holds: this is what it is like, so that
        // it is not taken for a change made by someone else
        final FileSnapshot snapshot = FileSnapshot.tryRead(file);
        FileIO.runOnEventThread(() -> {
            document.getState().setFileSnapshot(snapshot);
            // What has been typed while the file was being written is not in it.
            // The title of the tab follows the modified state, and the name of
            // the file does not change
            if (document.getChangeCount() == changeCount[0]) {
                document.setModified(false);
            }
            document.setOutOfDate(false);
        });
        // The other documents holding the file do not have this text
        FileIO.fileWritten(file, document);
    }

    /**
     * Tells that a file has been written, so that the documents holding it,
     * other than the one the text comes from, do not keep an old text unnoticed:
     * each of them asks the user, when it is shown, whether to load the file
     * again, see {@link DocumentTabs#fileWritten(File, EditorDocument)}. The
     * writers go through {@link FileIO#fileWritten(File, EditorDocument)}. Can be
     * called from any thread.
     *
     * @param file The file that has been written.
     * @param source The document whose text, or part of it, has been written, or
     *        <code>null</code>. It is left as it is.
     * @throws Exception If the event thread cannot be waited for.
     */
    public void fileWritten(final File file, final EditorDocument source) throws Exception {
        FileIO.runOnEventThread(() -> {
            // There are no documents until the window has been built
            if (documentTabs != null) {
                documentTabs.fileWritten(file, source);
            }
        });
    }

    /**
     * Shows the document of a file, if the file is open. Must be called from
     * the Swing event thread.
     *
     * @param file A file.
     * @return <code>true</code> if the file is open, and its document has been
     *         shown.
     */
    public boolean showOpenedFile(File file) {
        EditorDocument existing = documentTabs.findDocument(file);
        if (existing == null) {
            return false;
        }
        documentTabs.select(existing);
        return true;
    }

    /**
     * Chooses the document a file is going to be opened in: the one it is
     * already open in, which is shown, otherwise the current one if it is empty,
     * otherwise a new one, shown in a new tab. Must be called from the Swing
     * event thread. This is also done while an action is being executed, as
     * opening a file is one.
     *
     * @param file The file to open.
     * @return The document to load the file in, or <code>null</code> if the file
     *         is already open in a document, which has just been shown.
     */
    public EditorDocument getDocumentForOpening(File file) {
        if (showOpenedFile(file)) {
            return null;
        }
        EditorDocument current = documentTabs.getCurrent();
        if (current.isPristine()) {
            return current;
        }
        EditorDocument document = createAlignedDocument();
        documentTabs.add(document, true);
        return document;
    }

    /** What the tabs ask the window. */
    private final class DocumentTabsHost implements DocumentTabs.Host {

        @Override
        public EditorDocument createDocument() {
            return createAlignedDocument();
        }

        @Override
        public void documentShown(EditorDocument document) {
            showDocument(document);
        }

        @Override
        public boolean confirmClose(EditorDocument document) {
            if (!document.isModified()) {
                return true;
            }
            // The question is about this document, so show it: it is also the
            // one that is saved, if the user wants it
            documentTabs.select(document);
            LanguageManager languageManager = LanguageManager.getInstance();
            int answer = Dialog.show(languageManager.getString("dialog.warning.title"),
                    MessageFormat.format(languageManager.getString("tab.save_changes"), getDocumentName(document)),
                    Dialog.WARNING_MESSAGE, Dialog.YES_NO_CANCEL_OPTION);
            if (answer == Dialog.YES_OPTION) {
                try {
                    // The document is closed only if the text has been saved
                    return saveWholeText(document);
                } catch (Exception e) {
                    ExceptionDialog.showException(e);
                    return false;
                }
            }
            return answer == Dialog.NO_OPTION;
        }

        @Override
        public void documentClosed(EditorDocument document) {
            document.dispose();
        }

        @Override
        public boolean reloadOutOfDate(EditorDocument document) {
            File file = document.getState().getOpenedFile();
            if (file == null) {
                return true;
            }
            LanguageManager languageManager = LanguageManager.getInstance();
            // The changes made to the tab are lost if the file is loaded again
            boolean hasChanges = document.isModified();
            String message = MessageFormat.format(languageManager.getString(
                    hasChanges ? "tab.file_changed_discard_changes" : "tab.file_changed"), file.getName());
            int answer = Dialog.show(languageManager.getString("dialog.warning.title"), message,
                    hasChanges ? Dialog.WARNING_MESSAGE : Dialog.QUESTION_MESSAGE, Dialog.YES_NO_OPTION);
            if (answer != Dialog.YES_OPTION) {
                return false;
            }
            try {
                FileIO.reloadFile(document);
                // The file may be in another encoding or have another line
                // ending, and the tool tip of the tab tells them. The title
                // does not change if the tab was not modified, so it is not
                // refreshed by itself
                refreshTabTitles();
                return true;
            } catch (Exception e) {
                ExceptionDialog.showException(e);
                return false;
            }
        }

        @Override
        public boolean isBusy() {
            return ThreadedAction.isRunning();
        }

        @Override
        public String getTitle(EditorDocument document) {
            return getDocumentTitle(document);
        }

        @Override
        public String getToolTip(EditorDocument document) {
            DocumentState state = document.getState();
            LanguageManager languageManager = LanguageManager.getInstance();
            // The encoding has the name that the list of the encodings gives
            // it, so that the user reads the same thing in both
            String encoding = FileIO.getEncodingLabel(EncodingChoice.of(state.getEncoding(), state.hasBom()));
            return TabToolTip.build(state.getOpenedFile(),
                    languageManager.getString("dialog.encoding") + " " + encoding,
                    languageManager.getString("tab.line_ending") + " " + state.getLineEnding().getDisplayName());
        }

        @Override
        public String getCloseToolTip() {
            return LanguageManager.getInstance().getString("tab.close");
        }

        @Override
        public JPopupMenu createTabMenu(final EditorDocument document) {
            LanguageManager languageManager = LanguageManager.getInstance();
            JPopupMenu menu = new JPopupMenu();
            menu.add(new AbstractAction(languageManager.getString("menu.file.close_tab")) {
                private static final long serialVersionUID = 6120094755283013452L;

                @Override
                public void actionPerformed(ActionEvent e) {
                    documentTabs.close(document);
                }
            });
            JMenuItem closeOthers = menu.add(new AbstractAction(languageManager.getString("tab.close_others")) {
                private static final long serialVersionUID = -4417209580632148717L;

                @Override
                public void actionPerformed(ActionEvent e) {
                    documentTabs.closeOthers(document);
                }
            });
            closeOthers.setEnabled(getDocuments().size() > 1);
            menu.add(new AbstractAction(languageManager.getString("menu.file.close_all_tabs")) {
                private static final long serialVersionUID = 8874531190367452906L;

                @Override
                public void actionPerformed(ActionEvent e) {
                    documentTabs.closeAll();
                }
            });
            return menu;
        }
    }

    /**
     * Sets the Look and Feel for the open application instance.
     *
     * @param lnfClassName The class name of the Look and Feel to set.
     */
    public void setLookAndFeel(String lnfClassName) {
        // Only set the Look and Feel if we're not already using that Look.
        // Compare against currently active one, not the one we want to change
        // to on restart, seems more logical to the end-user
        String current = UIManager.getLookAndFeel().getClass().getName();

        if (lnfClassName != null && !current.equals(lnfClassName)) {
            try {
                // Use application's LaF class loader, not a system one, as it
                // can access any additional 3rd-party LaF jars that weren't on
                // the classpath when the application started. Also, don't
                // necessarily trust UIDefaults.get("ClassLoader") to be this
                // class loader, as on Windows if the user changes the UxTheme
                // the LaF is updated outside of this call, and the property
                // value is reset to null
                ClassLoader cl = getLookAndFeelManager().getLAFClassLoader();

                // If we're changing to a LAF that supports window decorations
                // and our current one doesn't, or vice versa, inform the user
                // that this change will occur on restart. Radiance seems to be
                // the only troublemaker here (Metal, for example, supports
                // window decorations, but works fine without special logic).
                // NOTE: checked by class name alone - no need to load and
                // instantiate the LAF just for this check, RadianceUtil
                // supports both
                boolean curRadiance = RadianceUtil.isRadianceInstalled();
                boolean nextRadiance = RadianceUtil.isARadianceLookAndFeel(lnfClassName);
                if (curRadiance != nextRadiance) {
                    String startupLookAndFeelProperty = "startup_lookandfeel_class";
                    try {
                        Config.saveSetting(startupLookAndFeelProperty, lnfClassName);
                    } catch (Exception e) {
                        ExceptionDialog.ignoreException(e);
                    }

                    String message = "The Look And Feel will be loaded on next startup.";
                    String title = "Look And Feel";
                    UISupport.getDialogs().showInfoMessage(message, title);
                    return;
                }

                // NOTE: this used to load the LAF class and instantiate it
                // manually (cl.loadClass(...) + Constructor#newInstance()),
                // which - for any JDK built-in LAF living in a package
                // java.desktop does not export, such as WindowsLookAndFeel -
                // triggers an "illegal reflective access" warning on every
                // switch (JDK-8136366: those packages were never exported/
                // opened to unnamed modules), exactly like the one already
                // fixed at startup in Main.java - see that method's comment
                // for the full story. The old comment above this method used
                // to say the LAF couldn't be loaded by its name here
                // ("Exceptions are thrown") - that was true only because the
                // context class loader was never pointed at cl first, which
                // is what lets UIManager.setLookAndFeel(String)'s own
                // internal class resolution (via Thread.currentThread().
                // getContextClassLoader()) find third-party LAF jars
                // (Radiance, Liquid, ...) exactly as the manual
                // cl.loadClass(...) call used to.
                ClassLoader previousContextCl = Thread.currentThread().getContextClassLoader();
                Thread.currentThread().setContextClassLoader(cl);
                try {
                    UIManager.setLookAndFeel(lnfClassName);
                } finally {
                    Thread.currentThread().setContextClassLoader(previousContextCl);
                }
                final LookAndFeel lnf = UIManager.getLookAndFeel();

                // Re-save the class loader BEFORE calling updateLookAndFeels(),
                // as the UIManager.setLookAndFeel() call above resets this
                // property to null, and we need this class loader to be set as
                // it's the one that's aware of our 3rd party JARs. Swing uses
                // this property (if non-null) to load classes from, and if we
                // don't set it, exceptions will be thrown
                UIManager.getLookAndFeelDefaults().put("ClassLoader", cl);
                UIUtil.installOsSpecificLafTweaks();
                Runnable updateUIRunnable = () -> {
                    updateLookAndFeel(lnf);
                };

                // Ensure we update Look and Feels on event dispatch thread
                SwingUtilities.invokeLater(updateUIRunnable);
            } catch (Exception e) {
                ExceptionDialog.showException(e);
            }

            String startupLookAndFeelProperty = "startup_lookandfeel_class";
            try {
                Config.saveSetting(startupLookAndFeelProperty, lnfClassName);
            } catch (Exception e) {
                ExceptionDialog.ignoreException(e);
            }
        }
    }

    /**
     * Returns the manager in charge of any 3rd-party LookAndFeels this
     * application is aware of.
     *
     * @return The manager, or <code>null</code> if there is none.
     * @see #initLookAndFeelManager(ThirdPartyLookAndFeelManager)
     */
    public ThirdPartyLookAndFeelManager getLookAndFeelManager() {
        return lafManager;
    }

    /**
     * Returns an array of info. for JAR files containing 3rd party Look and
     * Feels. These JAR files will be added to the <code>UIManager</code>'s
     * classpath so that these LnFs can be used in this GUI application.<p>
     *
     * For this method to return anything, you must install a {@link
     * ThirdPartyLookAndFeelManager}.
     *
     * @return An array of information on JAR files containing Look and Feels.
     * @see #initLookAndFeelManager(ThirdPartyLookAndFeelManager)
     */
    public ExtendedLookAndFeelInfo[] get3rdPartyLookAndFeelInfo() {
        return lafManager != null ? lafManager.get3rdPartyLookAndFeelInfo() : null;
    }

    public SchemaBrowser getObjectChooser() {
        return rightComponent == null ? null : (SchemaBrowser) rightComponent.getViewport().getComponent(0);
    }

    /** Sets the content in the text area. */
    public void setText(final String t) {
        SwingUtilities.invokeLater(() -> {
            getTextComponent().setText(t);
            refreshSourceTree();
        });
    }

    public boolean isFullScreenModeActive() {
        return fullScreenMode;
    }

    public void setFullScreenMode(boolean fullScreenMode) {
        this.fullScreenMode = fullScreenMode;
        displayChanger.setDisplayMode(this.fullScreenMode);
    }

    /** @return The SQL editor. */
    public OTVSyntaxTextArea getTextComponent() {
        return currentDocument == null ? null : currentDocument.getTextArea();
    }

    /** @return The help frame. */
    public HelpViewerWindow getHelpFrame() {
        return helpFrame;
    }

    /** @param helpFrame The help frame to set. */
    public void setHelpFrame(HelpViewerWindow helpFrame) {
        this.helpFrame = helpFrame;
    }

    /** @return The graphic viewer. */
    public GraphicViewer getGraphicViewer() {
        return graphicViewer;
    }

    /** @param graphicViewer The graphic viewer to set. */
    public void setGraphicViewer(GraphicViewer graphicViewer) {
        this.graphicViewer = graphicViewer;
    }

    /** @return The toolbar. */
    public ApplicationToolBar getToolbar() {
        return toolbar;
    }

    /** @param toolbar The toolbar to set. */
    public void setToolbar(ApplicationToolBar toolbar) {
        this.toolbar = toolbar;
    }

    /** @return The scroll pane of the SQL editor */
    public RTextScrollPane getTextScrollPane() {
        return currentDocument == null ? null : currentDocument.getScrollPane();
    }

    /** @return The menubar. */
    public ApplicationMenuBar getApplicationMenuBar() {
        return menubar;
    }

    /** @param menubar The menubar to set. */
    public void setApplicationMenuBar(ApplicationMenuBar menubar) {
        this.menubar = menubar;
        setJMenuBar(this.menubar);
    }

    /** @return The log of the application. */
    public LogPane getLog() {
        return log;
    }

    /** @return The window that shows the log. */
    public LogWindow getLogWindow() {
        return logWindow;
    }

    /** @return The window that holds the shell. */
    public ConsoleWindow getConsoleWindow() {
        return consoleWindow;
    }

    /** @return The panel that holds the main content and the docked windows. */
    public DockableWindowPanel getDockableWindowPanel() {
        return dockableWindowPanel;
    }

    /** @param log The log of the application to set. */
    private void setLog(LogPane log) {
        this.log = log;
    }

    /** @return The goto dialog. */
    public OTVGoToDialog getGoToDialog() {
        return _OTVGoToDialog;
    }

    /** @param _OTVGoToDialog The goto dialog to set. */
    private void setGoToDialog(OTVGoToDialog _OTVGoToDialog) {
        this._OTVGoToDialog = _OTVGoToDialog;
    }

    /**
     * Returns the application's "collapsible section panel"; that is, the panel
     * containing the main view and possible find/replace tool bars.
     *
     * @return The collapsible section panel.
     */
    public CollapsibleSectionPanel getCollapsibleSectionPanel() {
        return csp;
    }

    private void setCollapsibleSectionPanel(CollapsibleSectionPanel csp) {
        this.csp = csp;
    }

    public FindToolBar getFindToolBar() {
        return findToolBar;
    }

    private void setFindToolBar(FindToolBar findToolBar) {
        this.findToolBar = findToolBar;
    }

    public ReplaceToolBar getReplaceToolBar() {
        return replaceToolBar;
    }

    private void setReplaceToolBar(ReplaceToolBar replaceToolBar) {
        this.replaceToolBar = replaceToolBar;
    }

    public FindDialog getFindDialog() {
        return findDialog;
    }

    private void setFindDialog(FindDialog findDialog) {
        this.findDialog = findDialog;
    }

    public ReplaceDialog getReplaceDialog() {
        return replaceDialog;
    }

    private void setReplaceDialog(ReplaceDialog replaceDialog) {
        this.replaceDialog = replaceDialog;
    }

    public SpellingParser getSpellingParser() {
        return spellingParser;
    }

    private void setSpellingParser(SpellingParser spellingParser) {
        this.spellingParser = spellingParser;
    }

    /**
     * Called when we are made visible. Here we request that the {@link
     * SyntaxTextArea} is given focus.
     *
     * @param visible Whether this frame should be visible.
     */
    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (visible) {
            focusTextArea();
        }
    }

    public String getUserDirectory() {
        Properties properties = System.getProperties();
        String value = properties.getProperty("user.dir");
        return value;
    }

    public String getMacrosDirectory() {
        return getUserDirectory() + "/macros";
    }

    void loadMacros() {
        File macrosDirectory = new File(getInstance().getMacrosDirectory());
        if (macrosDirectory.exists()) {
            String[] macrosRelativePath = macrosDirectory.list();
            if (macrosRelativePath == null) {
                return;
            }
            for (String macroRelativePath : macrosRelativePath) {
                String macroAbsolutePath = macrosDirectory + File.separator + macroRelativePath;
                File macroFile = new File(macroAbsolutePath);
                if (macroFile.exists() && !macroFile.isDirectory()) {
                    Macro macro = new Macro();
                    macro.setFile(macroAbsolutePath);
                    macro.setName(macroRelativePath);
                    MacroManager.get().addMacro(macro);
                }
            }
        }
    }

    /**
     * Returns whether a file's size should be checked before it is opened.
     *
     * @return Whether a file's size is checked before it is opened.
     * @see #setDoFileSizeCheck(boolean)
     */
    public boolean getDoFileSizeCheck() {
        return doFileSizeCheck;
    }

    /**
     * Sets whether a file's size is checked before it is opened.
     *
     * @param doCheck Whether to check a file's size.
     * @see #getDoFileSizeCheck()
     */
    public void setDoFileSizeCheck(boolean doCheck) {
        if (doCheck != doFileSizeCheck) {
            doFileSizeCheck = doCheck;
        }
    }

    /**
     * If the user has set a maximum file size to open, they are prompted
     * whether they are "sure" they want to open the file if it is over
     * their set size.
     *
     * @param fileName The file to check.
     * @return If they do not want to check files of a certain size, this
     *         method will return <code>false</code>. Otherwise, it will
     *         return <code>true</code> if and only if this file is larger
     *         than their threshold and they chose not to open it.
     */
    private boolean getFileIsTooLarge(String fileName) throws Exception {
        if (getDoFileSizeCheck()) {
            File file = new File(fileName);
            float fileSizeMB = file.length() / 1000000.0f;
            float maxFileSizeMB = getMaxFileSize();
            if (fileSizeMB > maxFileSizeMB) {
                String desc = "The following file is very large and may cause problems in the editor:\n{0}\nAre you sure you want to open it?";
                final String message = MessageFormat.format(desc, file.getAbsolutePath());
                // Files are opened by actions, which run on a thread of their
                // own: the question must be asked on the event thread
                final int[] answer = new int[1];
                FileIO.runOnEventThread(() -> answer[0] = JOptionPane.showConfirmDialog(this, message,
                        Main.APPLICATION_NAME + " - Confirmation", JOptionPane.YES_NO_OPTION));
                if (answer[0] != JOptionPane.YES_OPTION) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * If file-size checking is enabled, this is the maximum size a
     * file can be before the user is prompted before opening it.
     *
     * @return The maximum file size.
     * @see #setMaxFileSize(float)
     * @see #getDoFileSizeCheck()
     */
    public float getMaxFileSize() {
        return maxFileSize;
    }

    /**
     * If file size checking is enabled, this is the maximum size a file
     * can be before the user is prompted before opening it.
     *
     * @param size The new maximum size for a file before the user is
     *        prompted before opening it.
     * @see #getMaxFileSize()
     * @see #setDoFileSizeCheck(boolean)
     */
    public void setMaxFileSize(float size) {
        if (maxFileSize != size) {
            maxFileSize = size;
        }
    }

    public void openFile(String filePath) throws Exception {
        FileLocation loc = FileLocation.create(filePath);
        openFile(loc);
    }

    public void openFile(FileLocation loc) throws Exception {
        openFile(loc, null);
    }

    /**
     * Opens a file in the editor, as {@link #openFile(FileLocation)} does,
     * reading it in a given encoding.
     *
     * @param loc The file to open.
     * @param encoding The name of the encoding to read the file in, or
     *        <code>null</code> if the encoding is to be guessed.
     * @throws Exception If the file cannot be read, or if it is not valid in the
     *         given encoding.
     * @see FileIO#openFile(File, String)
     */
    public void openFile(FileLocation loc, String encoding) throws Exception {
        String fileFullPath = loc.getFileFullPath();
        // If opening a local file that exists, or a remote file..
        if (loc.isLocalAndExists()) {
            if (loc.isLocal() && getFileIsTooLarge(fileFullPath)) {
                return;
            }
            FileIO.openFile(new File(fileFullPath), encoding);
        }
    }

    public void setDatabaseType(DatabaseType databaseType) {
        this.databaseType = databaseType;
    }

    public DatabaseType getDatabaseType() {
        return databaseType;
    }

    /**
     * Forcibly replaces a {@code private}/{@code protected} {@code static
     * final} field via reflection. Only ever used, here, on the two RSTAUI
     * classes described in {@link #refreshSearchComponentsLanguage()}.
     * <p>
     * This relies on implementation details of RSTAUI 3.3.x (the exact
     * field names below). The actual override uses {@code sun.misc.
     * Unsafe#putObject()}, which writes directly to the field's memory
     * location and so does not go through the {@code final} check at all -
     * unlike the older "strip the {@code final} modifier off the {@code
     * Field} object itself" trick, which relied on {@code java.lang.
     * reflect.Field} exposing its own modifiers as a plain {@code int}
     * field; that representation no longer exists as of some later JDKs
     * (verified: it is gone by JDK 21), which would silently make that
     * approach throw {@code NoSuchFieldException} and do nothing. The
     * {@code Unsafe}-based approach was verified, with a real reproduction
     * of this bug against the actual RSTAUI 3.3.2 classes, to work
     * correctly both under a JDK 21 runtime and under target/release 8
     * compilation. Re-verified after OTV's baseline moved from Java 8 to
     * Java 11: this mechanism is pure reflection with no compiled-in
     * reference to {@code sun.misc.Unsafe} (see the comment on {@code
     * unsafeClass} below), so it is unaffected by the compiled bytecode's
     * own target/release level, and is expected to keep working on OTV's
     * Java 11 baseline exactly as it did on Java 8. Should {@code sun.
     * misc.Unsafe} itself ever be removed in some future JDK, the method
     * falls back to the older, Java 8-only trick.
     * <p>
     * Either way, this should be re-verified against the actual RSTAUI
     * sources if that library, or OTV's Java baseline, is ever upgraded.
     * Failures are caught and logged rather than propagated, so a mismatch
     * degrades gracefully: the find/replace components simply keep the
     * previous language's wording until the application is restarted,
     * exactly as they did before this fix existed - it does not crash the
     * language switch.
     *
     * @param clazz     the class declaring the field
     * @param fieldName the field's name
     * @param newValue  the value to force into the field
     */
    private static void forceStaticFinalField(Class<?> clazz, String fieldName, Object newValue) {
        try {
            Field field = clazz.getDeclaredField(fieldName);
            field.setAccessible(true);
            try {
                // Accessed entirely via reflection - not a direct
                // "sun.misc.Unsafe" type reference - so this keeps
                // compiling even against a bootclasspath/release that
                // does not expose sun.misc at compile time.
                Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
                Field theUnsafeField = unsafeClass.getDeclaredField("theUnsafe");
                theUnsafeField.setAccessible(true);
                Object unsafe = theUnsafeField.get(null);
                Object base = unsafeClass.getMethod("staticFieldBase", Field.class).invoke(unsafe, field);
                long offset = (Long) unsafeClass.getMethod("staticFieldOffset", Field.class).invoke(unsafe, field);
                unsafeClass.getMethod("putObject", Object.class, long.class, Object.class).invoke(unsafe, base,
                        offset, newValue);
            } catch (ReflectiveOperationException unsafeUnavailable) {
                // Fallback for a JVM without sun.misc.Unsafe: the classic
                // "strip final off the Field object" trick, which only
                // works on Java 8 (see the class javadoc above)
                Field modifiersField = Field.class.getDeclaredField("modifiers");
                modifiersField.setAccessible(true);
                modifiersField.setInt(field, field.getModifiers() & ~Modifier.FINAL);
                field.set(null, newValue);
            }
        } catch (ReflectiveOperationException e) {
            System.err.println("[ApplicationFrame] Could not refresh RSTAUI search bundle field " + clazz.getName()
                    + "#" + fieldName + ": " + e);
        }
    }

    /**
     * Rebuilds the find/replace dialogs and search toolbars for the
     * current language.
     * <p>
     * RSTAUI's find/replace dialogs ({@code org.fife.rsta.ui.search.
     * AbstractSearchDialog}, the base class of {@link FindDialog} and
     * {@link ReplaceDialog}) and search toolbars ({@link FindToolBar}, the
     * base class of {@link ReplaceToolBar}) each cache their own internal
     * strings (Match Case, Whole word, Regex, Wrap, the Find/Replace
     * buttons, etc.) in {@code static final ResourceBundle} fields that
     * are resolved from {@code Locale.getDefault()} only once, the first
     * time either class is loaded by the JVM. Unlike OTV's own actions,
     * which listen for language changes and relabel themselves on every
     * change (see {@code LanguageManager.LanguageChangeListener}), RSTAUI
     * offers no public API to reload these bundles for a new locale -
     * calling {@code Locale.setDefault()} again has no effect on
     * components that were already built, nor on any new ones, since the
     * bundle is already permanently cached at the class level for the
     * life of the JVM.
     * <p>
     * The only way to make these components track OTV's own language
     * selector is to reflectively force the cached bundles to reload (see
     * {@link #forceStaticFinalField}) and then discard and reconstruct
     * every affected component, so each is built fresh against the newly
     * loaded bundle - exactly as {@link #initSearchDialogs()} does the
     * first time around. The current search options (match case, regex,
     * whole word, etc.) are preserved across the rebuild. The two
     * search-bar toggle menu items are then rebound to the new toolbar
     * instances via {@code ApplicationMenuBar.rebuildSearchBarBottomComponents()},
     * since their old actions stay bound to the now-discarded toolbars.
     */
    private void refreshSearchComponentsLanguage() {
        Locale locale = LanguageManager.getInstance().getCurrentLocale();
        if (locale == null) {
            return;
        }

        forceStaticFinalField(AbstractSearchDialog.class, "MSG",
                ResourceBundle.getBundle("org.fife.rsta.ui.search.Search", locale));
        forceStaticFinalField(FindToolBar.class, "SEARCH_MSG",
                ResourceBundle.getBundle("org.fife.rsta.ui.search.Search", locale));
        forceStaticFinalField(FindToolBar.class, "MSG",
                ResourceBundle.getBundle("org.fife.rsta.ui.search.SearchToolBar", locale));

        // Preserve the user's current search options across the rebuild
        SearchContext context = null;
        if (findDialog != null) {
            context = findDialog.getSearchContext();
        } else if (findToolBar != null) {
            context = findToolBar.getSearchContext();
        }

        // Hide the search bar, if visible, before swapping the component
        // underneath it
        if (csp != null) {
            csp.hideBottomComponent();
        }

        if (replaceDialog != null) {
            if (replaceDialog.isVisible()) {
                replaceDialog.setVisible(false);
            }
            replaceDialog.dispose();
        }
        if (findDialog != null) {
            if (findDialog.isVisible()) {
                findDialog.setVisible(false);
            }
            findDialog.dispose();
        }

        setFindDialog(new FindDialog(this, this));
        setReplaceDialog(new ReplaceDialog(this, this));
        setFindToolBar(new FindToolBar(this));
        setReplaceToolBar(new ReplaceToolBar(this));

        if (context == null) {
            context = findDialog.getSearchContext();
        }
        findDialog.setSearchContext(context);
        replaceDialog.setSearchContext(context);
        findToolBar.setSearchContext(context);
        replaceToolBar.setSearchContext(context);

        if (menubar != null) {
            menubar.rebuildSearchBarBottomComponents();
        }
    }

    /**
     * Refreshes the right-click context menu of every {@code RSyntaxTextArea}
     * in the application (in practice, the main SQL editor - see
     * {@link #getTextComponent()}) for the current language.
     * <p>
     * {@link RTextArea} and {@link RSyntaxTextArea} each cache the
     * Cut/Copy/Paste/Delete/Undo/Redo/Select All actions ({@code
     * RTextArea}) and the code-folding actions ({@code RSyntaxTextArea})
     * shown in every text area's right-click context menu in
     * package-private/protected {@code static} fields, created once - the
     * first time any {@code RTextArea} subclass is constructed anywhere in
     * the JVM (see {@code RTextArea#init()} /
     * {@code RSyntaxTextArea#createRstaPopupMenuActions()}) - using
     * whatever language was active at that moment. Unlike OTV's own
     * actions, these never listen for a language change and relabel
     * themselves; and since the fields are {@code static}, EVERY text area
     * in the application, not just the SQL editor, shares the very same
     * {@code Action} objects for its popup menu.
     * <p>
     * Rather than replace these {@code Action} objects - which would leave
     * any already-built popup menu's {@code JMenuItem}s, each bound to the
     * <em>old</em> {@code Action} instance via a
     * {@code PropertyChangeListener}, stuck on the old text - this mutates
     * their name/mnemonic/short description in place, via the actions' own
     * public {@code setProperties()} method (no reflective {@code final}
     * trickery needed here: these fields are plain {@code static}, not
     * {@code static final}). Since a {@code JMenuItem} built from an
     * {@code Action} listens for exactly this kind of change, every popup
     * menu that already exists picks up the new text immediately, and any
     * popup built later naturally uses the same, now-current, actions.
     * <p>
     * The one piece this does not cover is the "Folding" submenu's own
     * label, which - unlike its child items - is a plain, unbound
     * {@code JMenu}, stored in RSyntaxTextArea's private {@code
     * foldingMenu} instance field and built directly from a resource
     * bundle the one time {@code createPopupMenu()} runs for a given text
     * area. This is relabeled directly, in place, via reflection, for the
     * same reason the actions above are mutated rather than replaced.
     * <p>
     * An earlier version of this fix tried to force a rebuild instead, via
     * {@code RTextArea#setPopupMenu(null)}; that does not work and must
     * not be reintroduced - {@code getPopupMenu()} is guarded by a
     * separate {@code popupMenuCreated} boolean that {@code
     * setPopupMenu()} does not reset, so once a text area's popup has been
     * shown once, resetting the {@code popupMenu} field to {@code null}
     * this way only makes {@code getPopupMenu()} keep returning {@code
     * null} forever after - silently breaking the context menu entirely.
     * This was caught by actually reproducing the failure against the
     * real RSTA 3.3.2 classes before shipping it, not by reasoning about
     * the code alone.
     */
    private void refreshTextAreaPopupMenuLanguage() {
        Locale locale = LanguageManager.getInstance().getCurrentLocale();
        if (locale == null) {
            return;
        }

        ResourceBundle rTextAreaBundle = ResourceBundle.getBundle("org.fife.ui.rtextarea.RTextArea", locale);
        ResourceBundle rstaBundle = ResourceBundle.getBundle("org.fife.ui.rsyntaxtextarea.RSyntaxTextArea", locale);

        refreshRecordableAction(RTextArea.class, "cutAction", rTextAreaBundle, "Action.Cut");
        refreshRecordableAction(RTextArea.class, "copyAction", rTextAreaBundle, "Action.Copy");
        refreshRecordableAction(RTextArea.class, "pasteAction", rTextAreaBundle, "Action.Paste");
        refreshRecordableAction(RTextArea.class, "deleteAction", rTextAreaBundle, "Action.Delete");
        refreshRecordableAction(RTextArea.class, "undoAction", rTextAreaBundle, "Action.Undo");
        refreshRecordableAction(RTextArea.class, "redoAction", rTextAreaBundle, "Action.Redo");
        refreshRecordableAction(RTextArea.class, "selectAllAction", rTextAreaBundle, "Action.SelectAll");

        refreshRecordableAction(RSyntaxTextArea.class, "toggleCurrentFoldAction", rstaBundle,
                "Action.ToggleCurrentFold");
        refreshRecordableAction(RSyntaxTextArea.class, "collapseAllCommentFoldsAction", rstaBundle,
                "Action.CollapseCommentFolds");
        refreshRecordableAction(RSyntaxTextArea.class, "collapseAllFoldsAction", rstaBundle,
                "Action.CollapseAllFolds");
        refreshRecordableAction(RSyntaxTextArea.class, "expandAllFoldsAction", rstaBundle, "Action.ExpandAllFolds");

        // The "Folding" submenu's own label is not Action-bound (see the
        // method javadoc above), so relabel the copy of it that every document
        // of the editor has directly.
        for (EditorDocument document : getDocuments()) {
            JMenu foldingMenu = getFoldingMenu(document.getTextArea());
            if (foldingMenu != null) {
                foldingMenu.setText(rstaBundle.getString("ContextMenu.Folding"));
            }
        }
    }

    /**
     * @param textArea A text area of the editor.
     * @return The "Folding" submenu of the context menu of the text area, or
     *         <code>null</code> if it cannot be reached.
     */
    private JMenu getFoldingMenu(OTVSyntaxTextArea textArea) {
        try {
            Field foldingMenuField = RSyntaxTextArea.class.getDeclaredField("foldingMenu");
            foldingMenuField.setAccessible(true);
            Object foldingMenu = foldingMenuField.get(textArea);
            return foldingMenu instanceof JMenu ? (JMenu) foldingMenu : null;
        } catch (ReflectiveOperationException e) {
            System.err.println("[ApplicationFrame] Could not reach the Folding submenu of a text area: " + e);
            return null;
        }
    }

    /**
     * Reflectively refreshes one of RTextArea's/RSyntaxTextArea's cached
     * popup-menu actions in place. See
     * {@link #refreshTextAreaPopupMenuLanguage()} for why this is
     * necessary. Failures are caught and logged rather than propagated, so
     * a mismatch degrades gracefully: that one context-menu entry simply
     * keeps the previous language's wording, exactly as before this fix
     * existed - it does not crash the language switch.
     *
     * @param owner     the class declaring the static field ({@link
     *                  RTextArea} or {@link RSyntaxTextArea})
     * @param fieldName the field's name
     * @param bundle    the freshly loaded bundle for the current language
     * @param keyRoot   the key root passed to {@code setProperties()}
     *                  (e.g. {@code "Action.Cut"})
     */
    private static void refreshRecordableAction(Class<?> owner, String fieldName, ResourceBundle bundle,
                                                String keyRoot) {
        try {
            Field field = owner.getDeclaredField(fieldName);
            field.setAccessible(true);
            Object action = field.get(null);
            if (action instanceof RecordableTextAction) {
                ((RecordableTextAction) action).setProperties(bundle, keyRoot);
            }
        } catch (ReflectiveOperationException e) {
            System.err.println("[ApplicationFrame] Could not refresh RSTA popup menu action " + owner.getName()
                    + "#" + fieldName + ": " + e);
        }
    }

    /**
     * Called when the language changes. Automatically refreshes all GUI components.
     */
    @Override
    public void onLanguageChanged(Locale newLocale, ResourceBundle newBundle) {
        refreshLanguage();
    }

    /**
     * Refreshes the language for all GUI components recursively.
     */
    public void refreshLanguage() {
        LanguageManager langManager = LanguageManager.getInstance();

        // Update window title
        setTitle(langManager.getString("app.title"));

        // Update menu bar - THIS WAS MISSING!
        if (menubar != null) {
            menubar.refreshAllComponents();
        }

        // Update the log and the texts of the docked windows
        if (log != null) {
            log.refreshLanguage();
        }
        if (logWindow != null) {
            logWindow.refreshLanguage();
        }
        if (consoleWindow != null) {
            consoleWindow.refreshLanguage();
        }
        if (dockableWindowPanel != null) {
            dockableWindowPanel.refreshLanguage();
        }

        // Update help frame if visible
        if (helpFrame != null && helpFrame.isVisible()) {
            helpFrame.refreshLanguage();
        }

        // Update graphic viewer. It is pre-instantiated during application startup
        // (see the splash screen initialization sequence) and may still be hidden -
        // not yet opened by the user - when the language changes, so its language
        // must be refreshed unconditionally rather than only while visible, or it
        // will keep showing stale, pre-switch action names the first time it is
        // actually opened
        if (graphicViewer != null) {
            graphicViewer.refreshLanguage();
        }

        // Update toolbar
        if (toolbar != null) {
            toolbar.refreshLanguage();
        }

        // The Schema Browser toggle button is bound to Actions.SCHEMA_BROWSER
        // (see ApplicationToolBar's constructor), which is deliberately
        // shown as an icon-only button - setText(null) is applied once,
        // there. But since the button is bound to that Action via
        // setAction(), Swing's own AbstractButton.configurePropertiesFromAction()
        // automatically re-applies the Action's current NAME to the button
        // every time that property changes. Actions.SCHEMA_BROWSER relabels
        // itself on every language change via its own, independent
        // LanguageChangeListener (see CustomAction/SchemaBrowserAction),
        // which silently undoes the icon-only intent - so it has to be
        // re-applied here too, not just once at startup.
        //
        // Simply calling setText(null) inline, right here, is not enough:
        // ApplicationFrame registers itself as a LanguageChangeListener in
        // its constructor before ApplicationToolBar (and therefore the
        // Actions class, and SchemaBrowserAction's own listener) is even
        // constructed - see the constructor. LanguageManager notifies
        // listeners in registration order, so SchemaBrowserAction's
        // listener - registered later - always fires and relabels the
        // button *after* this method returns, undoing an inline fix here
        // every single time. This was caught by actually reproducing the
        // resulting behavior, not by reasoning about the code alone.
        // Deferring via invokeLater() sidesteps the ordering entirely: it
        // runs after every LanguageChangeListener for this event -
        // regardless of registration order, now or after some future
        // change elsewhere - has already had its say.
        if (schemaBrowserToggleButton != null) {
            SwingUtilities.invokeLater(() -> schemaBrowserToggleButton.setText(null));
        }

        // Rebuild the find/replace dialogs and search toolbars so their
        // internal RSTAUI-supplied strings (Match Case, Regex, Whole word,
        // the Find/Replace buttons, etc.) pick up the new language too -
        // see refreshSearchComponentsLanguage() for why a simple relabel
        // is not enough here, unlike every other component refreshed
        // above.
        refreshSearchComponentsLanguage();

        // Refresh the main SQL editor's right-click context menu (Cut,
        // Copy, Paste, Undo, Redo, Select All, and the Folding submenu) -
        // see refreshTextAreaPopupMenuLanguage() for why RSTA's own
        // caching means this needs its own explicit refresh too.
        refreshTextAreaPopupMenuLanguage();

        // Update the titles of the tabs ("Untitled") and their close tool tip
        refreshTabTitles();

        // Update dialogs
        if (findDialog != null) {
            findDialog.setTitle(langManager.getString("dialog.find.title"));
            SwingUtilities.updateComponentTreeUI(findDialog);
        }

        if (replaceDialog != null) {
            replaceDialog.setTitle(langManager.getString("dialog.replace.title"));
            SwingUtilities.updateComponentTreeUI(replaceDialog);
        }

        if (_OTVGoToDialog != null) {
            _OTVGoToDialog.setTitle(langManager.getString("dialog.goto.title"));
            SwingUtilities.updateComponentTreeUI(_OTVGoToDialog);
        }

        // Recursively update all text components in the frame
        SwingUtilities.updateComponentTreeUI(this);

        // Force menu bar update
        if (getJMenuBar() != null) {
            SwingUtilities.updateComponentTreeUI(getJMenuBar());
        }

        // Update owned windows
        for (Window window : getOwnedWindows()) {
            SwingUtilities.updateComponentTreeUI(window);
        }

        // Refresh the entire frame
        revalidate();
        repaint();
    }

    /**
     * Actually creates the GUI. This is called after the splash screen is
     * displayed via <code>SwingUtilities#invokeLater()</code>.
     *
     * @author D. Campione
     *
     */
    private class StartupRunnable implements Runnable {

        private SplashScreen splashScreen;

        private final List<File> filesToOpen;

        public StartupRunnable(SplashScreen splashScreen, List<File> filesToOpen) {
            this.splashScreen = splashScreen;
            this.filesToOpen = filesToOpen;
        }

        @Override
        public void run() {
            LanguageManager langManager = LanguageManager.getInstance();
            splashScreen.updateStatus(langManager.getString("splash.lookandfeel_installed"), 10);

            setIconImage(ImageManager.getImage("/icons/logo32.png").getImage());

            splashScreen.updateStatus(langManager.getString("splash.main_window"), 20);
            getContentPane().setLayout(new BorderLayout());
            UISupport.setMainFrame(getInstance());

            splashScreen.updateStatus(langManager.getString("splash.goto_dialog"), 25);
            setGoToDialog(new OTVGoToDialog(ApplicationFrame.this));
            splashScreen.updateStatus(langManager.getString("splash.search_toolbars"), 35);
            initSearchDialogs();
            setCollapsibleSectionPanel(new CollapsibleSectionPanel());

            splashScreen.updateStatus(langManager.getString("splash.work_area"), 40);
            JPanel globalPanel = new JPanel(new BorderLayout());
            globalPanel.add(createWorkArea(), BorderLayout.CENTER);
            // The user may give up closing the application, to save the documents
            // that have changes: closing the window must not hide it by itself
            setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
            addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    System.exit(0);
                }

                @Override
                public void windowClosing(WindowEvent e) {
                    if (documentTabs.confirmCloseAll()) {
                        handleWindowClose();
                    }
                }

                @Override
                public void windowActivated(WindowEvent e) {
                    // The user may be back from another program, which may have
                    // changed the files that the tabs hold
                    documentTabs.checkExternalChanges();
                }
            });

            // Create the log and configure it
            splashScreen.updateStatus(langManager.getString("splash.console"), 45);
            setLog(new LogPane(5, 30, MAX_CHARACTERS_LOG));
            getLog().setEditable(true);
            getLog().setCaretPosition(getLog().getDocument().getLength());
            DefaultCaret caret = (DefaultCaret) getLog().getCaret();
            caret.setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
            logWindow = new LogWindow(getLog());
            logWindow.setActive(true);
            // The console is hidden until the user shows it
            consoleWindow = new ConsoleWindow();

            splashScreen.updateStatus(langManager.getString("splash.work_panels"), 50);
            dockableWindowPanel = new DockableWindowPanel();
            dockableWindowPanel.setContentPanel(globalPanel);
            getContentPane().add(dockableWindowPanel, BorderLayout.CENTER);
            dockableWindowPanel.addDockableWindow(logWindow);
            dockableWindowPanel.addDockableWindow(consoleWindow);
            // The windows are where the user left them, and the commands that
            // show or hide them start from what is shown now
            restoreDockedWindows();
            Actions.VIEW_LOG.setLogWindow(logWindow);
            Actions.VIEW_CONSOLE.setConsoleWindow(consoleWindow);

            splashScreen.updateStatus(langManager.getString("splash.graphic_viewer"), 60);
            graphicViewer = new GraphicViewer();

            splashScreen.updateStatus(langManager.getString("splash.graphic_viewer_undo"), 65);
            GraphicViewerDocument graphicViewerDocument = graphicViewer.myView.getDocument();
            graphicViewerDocument.addDocumentListener(graphicViewer);
            graphicViewerDocument.setUndoManager(new UndoMgr());

            splashScreen.updateStatus(langManager.getString("splash.status_bar"), 75);
            getContentPane().add(new ApplicationStatusBar(), BorderLayout.PAGE_END);

            try {
                if (StringUtil.isEmpty(Config.getDrivers())) {
                    Config.saveDrivers("com.teradata.jdbc.TeraDriver");
                }

            } catch (Exception e) {
                ExceptionDialog.ignoreException(e);
            }

            splashScreen.updateStatus(langManager.getString("splash.display_changer"), 80);
            displayChanger = new DisplayChanger(ApplicationFrame.this);
            displayChanger.setExclusiveMode(false);

            splashScreen.updateStatus(langManager.getString("splash.menu_bar"), 85);
            setApplicationMenuBar(new ApplicationMenuBar());

            splashScreen.updateStatus(langManager.getString("splash.plugins"), 90);
            installPlugins();

            splashScreen.updateStatus(langManager.getString("splash.configuring"), 98);
            pack();
            double screenWidth = Toolkit.getDefaultToolkit().getScreenSize().getWidth();
            double screenHeight = Toolkit.getDefaultToolkit().getScreenSize().getHeight();

            // Fix HiDPI: Scale the hardcoded base size
            setSize(Math.min(SwingUtil.scale(1150), (int) (screenWidth * .8)), Math.min(SwingUtil.scale(720), (int) (screenHeight * .8)));

            setMinimumSize(new Dimension((int) (screenWidth * .2), (int) (screenHeight * .2)));
            SwingUtil.centerWithinScreen(ApplicationFrame.this);
            splashScreen.updateStatus(langManager.getString("splash.done"), 100);

            // Clean up the splash screen, if necessary
            if (splashScreen != null) {
                splashScreen.setVisible(false);
                splashScreen.dispose();
            }
            setVisible(true);

            // The files to open are opened by an action, as when the user
            // chooses them. It goes on while the connection dialog, shown by
            // the action below, waits for the user
            if (!filesToOpen.isEmpty()) {
                new ThreadedAction() {
                    @Override
                    protected void execute() throws Exception {
                        FileIO.openFiles(filesToOpen);
                    }
                };
            }

            Actions.CONNECT.actionPerformed(new ActionEvent(this, 0, null));
        }
    }

    /**
     *
     *
     * @author D. Campione
     *
     */
    class WallpaperLayerUI extends LayerUI<JComponent> {

        private static final long serialVersionUID = -8621209118099109672L;

        @Override
        public void paint(Graphics g, JComponent c) {
            super.paint(g, c);

            Graphics2D g2 = (Graphics2D) g.create();

            int w = c.getWidth();
            int h = c.getHeight();
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, .2f));
            g2.setPaint(new GradientPaint(0, 0, c.getBackground().darker(), w - 50, 0,
                    c.getBackground().brighter().brighter()));
            g2.fillRect(0, 0, w, h);

            g2.dispose();
        }
    }
}