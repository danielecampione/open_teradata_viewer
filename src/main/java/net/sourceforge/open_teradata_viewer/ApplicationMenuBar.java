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

import java.awt.event.KeyEvent;
import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.Vector;

import javax.swing.AbstractButton;
import javax.swing.Action;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import javax.swing.MenuElement;
import javax.swing.UIManager;
import javax.swing.event.MenuEvent;
import javax.swing.event.MenuListener;

import org.fife.rsta.ui.CollapsibleSectionPanel;
import org.fife.ui.rsyntaxtextarea.RSyntaxTextArea;
import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.fife.ui.rtextarea.RTextArea;
import org.fife.ui.rtextarea.RTextScrollPane;

import net.sourceforge.open_teradata_viewer.actions.Actions;
import net.sourceforge.open_teradata_viewer.actions.ChangeLineEndingAction;
import net.sourceforge.open_teradata_viewer.actions.ChangeSyntaxStyleAction;
import net.sourceforge.open_teradata_viewer.actions.FancyCellRenderingAction;
import net.sourceforge.open_teradata_viewer.actions.LookAndFeelAction;
import net.sourceforge.open_teradata_viewer.actions.MatchedBracketPopupAction;
import net.sourceforge.open_teradata_viewer.actions.ParameterAssistanceAction;
import net.sourceforge.open_teradata_viewer.actions.RunMacroAction;
import net.sourceforge.open_teradata_viewer.actions.ShowDescriptionWindowAction;
import net.sourceforge.open_teradata_viewer.actions.ThemeAction;
import net.sourceforge.open_teradata_viewer.editor.EditorDocument;
import net.sourceforge.open_teradata_viewer.editor.LineEnding;
import net.sourceforge.open_teradata_viewer.editor.macros.Macro;
import net.sourceforge.open_teradata_viewer.editor.macros.MacroManager;
import net.sourceforge.open_teradata_viewer.i18n.LanguageManager;
import net.sourceforge.open_teradata_viewer.util.array.StringList;

/**
 *
 *
 * @author D. Campione
 *
 */
public class ApplicationMenuBar extends JMenuBar
        implements PropertyChangeListener, LanguageManager.LanguageChangeListener {

    private static final long serialVersionUID = -3435078396857591267L;

    /**
     * Client property key used to tag each <code>JMenu</code> with the i18n
     * resource key it was built from, so its text can be refreshed on a language
     * change by looking the key up directly instead of trying to recognize the menu
     * from its currently displayed (and possibly already translated) text.
     */
    private static final String I18N_KEY_PROPERTY = "otvI18nKey";

    protected JCheckBoxMenuItem cbViewLineHighlight = new JCheckBoxMenuItem(Actions.VIEW_LINE_HIGHLIGHT);
    protected JCheckBoxMenuItem cbFadeCurrentLineHighlight = new JCheckBoxMenuItem(Actions.FADE_CURRENT_LINE_HIGHLIGHT);
    protected JCheckBoxMenuItem cbViewLineNumbers = new JCheckBoxMenuItem(Actions.VIEW_LINE_NUMBERS);
    protected JCheckBoxMenuItem cbBookmarks = new JCheckBoxMenuItem(Actions.BOOKMARKS);
    protected JCheckBoxMenuItem cbWordWrap = new JCheckBoxMenuItem(Actions.WORD_WRAP);
    protected JCheckBoxMenuItem cbAntialiasing = new JCheckBoxMenuItem(Actions.ANTIALIASING);
    protected JCheckBoxMenuItem cbMarkOccurrences = new JCheckBoxMenuItem(Actions.MARK_OCCURRENCES);
    protected JCheckBoxMenuItem cbRightToLeft = new JCheckBoxMenuItem(Actions.RIGHT_TO_LEFT);
    protected JCheckBoxMenuItem cbTabLines = new JCheckBoxMenuItem(Actions.TAB_LINES);
    protected JCheckBoxMenuItem cbAnimateBracketMatching = new JCheckBoxMenuItem(Actions.ANIMATE_BRACKET_MATCHING);
    protected JCheckBoxMenuItem cbPaintMatchedBracketPair = new JCheckBoxMenuItem(Actions.PAINT_MATCHED_BRACKET_PAIR);
    protected JCheckBoxMenuItem cbTabsEmulatedBySpaces = new JCheckBoxMenuItem(Actions.TABS_EMULATED_BY_SPACES);
    private JCheckBoxMenuItem cbCellRendering = new JCheckBoxMenuItem(Actions.FANCY_CELL_RENDERING);
    private JCheckBoxMenuItem cbShowDescriptionWindow = new JCheckBoxMenuItem(Actions.SHOW_DESCRIPTION_WINDOW);
    private JCheckBoxMenuItem cbParamAssistanceItem = new JCheckBoxMenuItem(Actions.PARAMETER_ASSISTANCE);
    private JCheckBoxMenuItem cbMatchedBracketPopupItem = new JCheckBoxMenuItem(Actions.MATCHED_BRACKET_POPUP);
    private JScrollMenu macrosMenu;

    /**
     * The items of the menu that shows the syntax style of the text, by style,
     * and the group that holds their selection.
     */
    private final Map<String, JRadioButtonMenuItem> syntaxItems = new HashMap<>();
    private ButtonGroup syntaxGroup;

    /**
     * The items of the menu that shows the line ending of the text, by line
     * ending, and the group that holds their selection.
     */
    private final Map<LineEnding, JRadioButtonMenuItem> lineEndingItems = new EnumMap<>(LineEnding.class);
    private ButtonGroup lineEndingGroup;

    /**
     * These two toggle actions are created by RSTAUI's
     * {@link CollapsibleSectionPanel#addBottomComponent(KeyStroke, java.awt.Component)},
     * not by one of OTV's own {@code Action} subclasses, so they don't
     * self-register with {@link LanguageManager} the way every other menu
     * action does. Their display name has to be re-applied explicitly on
     * every language change (see {@link #refreshAllComponents()}), otherwise
     * they stay stuck in whichever language was active when this menu bar
     * was built.
     * <p>
     * Worse, {@link ApplicationFrame} has to entirely discard and rebuild
     * the underlying find/replace toolbars on every language change (see
     * {@code ApplicationFrame#refreshSearchComponentsLanguage()}), which
     * means these actions - each tied to one specific toolbar instance -
     * go stale too. {@link #rebuildSearchBarBottomComponents()} re-creates
     * them against the new toolbars and rebinds the two menu items below
     * to the new actions.
     */
    private Action showFindSearchBarAction;
    private Action showReplaceSearchBarAction;
    private JMenuItem showFindSearchBarMenuItem;
    private JMenuItem showReplaceSearchBarMenuItem;

    public ApplicationMenuBar() {
        JMenu menu;
        JMenu subMenu;

        ApplicationFrame applicationFrame = ApplicationFrame.getInstance();

        // Register for language change notifications
        LanguageManager.getInstance().addLanguageChangeListener(this);

        menu = createMenu("menu.connection");
        add(menu);
        menu.add(Actions.CONNECT);
        menu.add(Actions.DISCONNECT);
        menu.addSeparator();
        menu.add(Actions.COMMIT);
        menu.add(Actions.ROLLBACK);

        menu = createMenu("menu.file");
        add(menu);
        menu.add(Actions.FILE_NEW_TAB);
        menu.add(Actions.FILE_CLOSE_TAB);
        menu.add(Actions.FILE_CLOSE_ALL_TABS);
        menu.addSeparator();
        menu.add(Actions.FILE_NEXT_TAB);
        menu.add(Actions.FILE_PREVIOUS_TAB);
        menu.addSeparator();
        menu.add(Actions.FILE_OPEN);
        menu.add(Actions.FILE_SAVE);
        menu.add(Actions.FILE_SAVE_AS);
        menu.add(Actions.FILE_EXPORT_HTML);
        menu.add(Actions.FILE_DEFAULT_ENCODING);
        menu.addSeparator();
        menu.add(Actions.CALCULATE_MD5_CHECKSUM);
        menu.add(Actions.CALCULATE_SHA1_CHECKSUM_OF_A_FILE);
        menu.add(Actions.CALCULATE_SHA1_CHECKSUM_OF_A_TEXT);
        menu.addSeparator();
        menu.add(Actions.PRINT_PREVIEW);
        menu.addSeparator();
        menu.add(Actions.FAVORITES);

        menu = createMenu("menu.edit");
        add(menu);
        menu.add(Actions.UNDO);
        menu.add(Actions.REDO);
        menu.addSeparator();
        menu.add(Actions.CUT);
        menu.add(Actions.COPY);
        menu.add(Actions.COPY_AS_STYLED_TEXT);
        menu.add(Actions.CUT_AS_STYLED_TEXT);
        menu.add(Actions.PASTE);
        menu.addSeparator();
        menu.add(RTextArea.getAction(RTextArea.DELETE_ACTION));
        menu.add(RTextArea.getAction(RTextArea.SELECT_ALL_ACTION));
        menu.addSeparator();
        menu.add(Actions.DATE_TIME);
        menu.addSeparator();
        subMenu = createMenu("menu.folding");
        menu.add(subMenu);
        subMenu.add(Actions.TOGGLE_CURRENT_FOLD);
        subMenu.add(Actions.COLLAPSE_ALL_COMMENT_FOLDS);
        subMenu.add(Actions.COLLAPSE_ALL_FOLDS);
        subMenu.add(Actions.EXPAND_ALL_FOLDS);
        menu.addSeparator();
        menu.add(Actions.FORMAT_SQL);
        menu.add(Actions.FORMAT_DDL);
        subMenu = createMenu("menu.xml_tools");
        menu.add(subMenu);
        subMenu.add(Actions.INDENT_XML);
        menu.addSeparator();
        subMenu = createMenu("menu.view");
        menu.add(subMenu);
        subMenu.add(cbViewLineHighlight);
        subMenu.add(cbFadeCurrentLineHighlight);
        subMenu.add(cbViewLineNumbers);
        subMenu.add(cbBookmarks);
        subMenu.add(cbWordWrap);
        subMenu.add(cbAntialiasing);
        subMenu.add(cbMarkOccurrences);
        subMenu.add(cbRightToLeft);
        subMenu.add(cbTabLines);
        subMenu.add(cbAnimateBracketMatching);
        subMenu.add(cbPaintMatchedBracketPair);
        subMenu.add(cbTabsEmulatedBySpaces);
        menu.addSeparator();
        subMenu = createMenu("menu.text");
        menu.add(subMenu);
        subMenu.add(Actions.COMMENT);
        subMenu.add(Actions.UNCOMMENT);
        subMenu.addSeparator();
        subMenu.add(Actions.INVERT_SELECTION_CASE);
        subMenu.add(Actions.UPPER_SELECTION_CASE);
        subMenu.add(Actions.LOWER_SELECTION_CASE);
        subMenu = createMenu("menu.indent");
        menu.add(subMenu);
        subMenu.add(Actions.INCREASE_INDENT);
        subMenu.add(Actions.DECREASE_INDENT);
        subMenu = createMenu("menu.eol_conversion");
        menu.add(subMenu);
        lineEndingGroup = new ButtonGroup();
        addLineEndingItem(LineEnding.WINDOWS, subMenu);
        addLineEndingItem(LineEnding.UNIX, subMenu);
        addLineEndingItem(LineEnding.MAC, subMenu);
        // The line ending is a property of each document, and it also changes
        // when a file is opened or loaded again: the item that shows it is
        // selected whenever the menu is about to be shown
        subMenu.addMenuListener(new MenuListener() {

            @Override
            public void menuSelected(MenuEvent e) {
                selectLineEnding();
            }

            @Override
            public void menuDeselected(MenuEvent e) {
            }

            @Override
            public void menuCanceled(MenuEvent e) {
            }
        });
        menu.add(Actions.INCREASE_FONT_SIZES);
        menu.add(Actions.DECREASE_FONT_SIZES);
        menu.addSeparator();
        JCheckBoxMenuItem cbItemToggleSpellingParser = new JCheckBoxMenuItem(Actions.TOGGLE_SPELLING_PARSER);
        cbItemToggleSpellingParser.setSelected(true);
        menu.add(cbItemToggleSpellingParser);
        menu.addSeparator();
        menu.add(Actions.HISTORY_PREVIOUS);
        menu.add(Actions.HISTORY_NEXT);

        refreshEditOptions();

        menu = createMenu("menu.search");
        add(menu);
        menu.add(Actions.SHOW_FIND_DIALOG);
        menu.add(Actions.SHOW_REPLACE_DIALOG);
        menu.addSeparator();
        showFindSearchBarMenuItem = new JMenuItem();
        menu.add(showFindSearchBarMenuItem);
        showReplaceSearchBarMenuItem = new JMenuItem();
        menu.add(showReplaceSearchBarMenuItem);
        rebuildSearchBarBottomComponents();
        menu.addSeparator();
        menu.add(Actions.GO_TO_LINE);

        menu = createMenu("menu.schema_browser");
        add(menu);
        menu.add(Actions.SCHEMA_BROWSER);
        menu.add(Actions.FETCH_LIMIT);
        menu.add(Actions.SELECT_FROM);
        menu.addSeparator();
        menu.add(Actions.DRIVERS);
        menu.addSeparator();
        menu.add(Actions.INSERT);
        menu.add(Actions.DELETE);
        menu.add(Actions.EDIT);
        menu.add(Actions.DUPLICATE);
        menu.addSeparator();
        subMenu = createMenu("menu.lob");
        menu.add(subMenu);
        subMenu.add(Actions.LOB_EXPORT);
        subMenu.add(Actions.LOB_IMPORT);
        subMenu.add(Actions.LOB_COPY);
        subMenu.add(Actions.LOB_PASTE);
        subMenu = createMenu("menu.export");
        menu.add(subMenu);
        subMenu.add(Actions.EXPORT_EXCEL);
        subMenu.add(Actions.EXPORT_PDF);
        subMenu.add(Actions.EXPORT_FLAT_FILE);
        subMenu.add(Actions.EXPORT_INSERTS);
        subMenu = createMenu("menu.show");
        menu.add(subMenu);
        subMenu.add(Actions.SHOW_TABLE);
        subMenu.add(Actions.SHOW_VIEW);
        subMenu.add(Actions.SHOW_PROCEDURE);
        subMenu.add(Actions.SHOW_MACRO);
        menu.addSeparator();
        menu.add(Actions.EXPLAIN_REQUEST);
        menu.add(Actions.ANALYZE_QUERY);
        menu.addSeparator();
        menu.add(Actions.RUN);
        menu.add(Actions.RUN_SCRIPT);

        JScrollMenu menu2 = createScrollMenu("menu.lookandfeel");
        // The list of the Look and Feels is long: let it use most of the height
        // of the screen (still leaving some room), instead of showing just a
        // few rows
        menu2.setMaximumScreenHeightRatio(0.9d);
        add(menu2);
        ButtonGroup buttonGroupEditorTheme = new ButtonGroup();
        subMenu = createMenu("menu.editor_theme");
        addThemeItem("Default", "/res/themes/default.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("Default (Alternative Version)", "/res/themes/default-alt.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("Dark", "/res/themes/dark.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("Druid", "/res/themes/druid.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("Eclipse", "/res/themes/eclipse.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("IDEA", "/res/themes/idea.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("Monokai", "/res/themes/monokai.xml", buttonGroupEditorTheme, subMenu);
        addThemeItem("Visual Studio", "/res/themes/vs.xml", buttonGroupEditorTheme, subMenu);
        menu2.add(subMenu);
        menu2.addSeparator();
        UIManager.LookAndFeelInfo[] lafInfo = UIManager.getInstalledLookAndFeels();
        StringList completePathOfLafClasses = new StringList(true, lafInfo.length);
        ButtonGroup buttonGroupLookAndFeel = new ButtonGroup();
        Vector<JRadioButtonMenuItem> _mnuAvailableLookAndFeel = new Vector<>(lafInfo.length, 1);
        for (int i = 0; i < lafInfo.length; i++) {
            String name = lafInfo[i].getName();
            _mnuAvailableLookAndFeel.add(new JRadioButtonMenuItem(name));
            completePathOfLafClasses.add(lafInfo[i].getClassName());
            buttonGroupLookAndFeel.add(_mnuAvailableLookAndFeel.elementAt(i));
            menu2.add(_mnuAvailableLookAndFeel.elementAt(i));
            _mnuAvailableLookAndFeel.elementAt(i)
                    .addActionListener(new LookAndFeelAction(completePathOfLafClasses.get(i)));
            if (completePathOfLafClasses.get(i)
                    .equals(UIManager.getLookAndFeel().getClass().toString().substring("class ".length()))) {
                _mnuAvailableLookAndFeel.elementAt(i).setSelected(true);
            }
        }

        // Add any 3rd party Look and Feels in the installation directory
        ExtendedLookAndFeelInfo[] info = applicationFrame.get3rdPartyLookAndFeelInfo();
        if (info != null) {
            for (int i = 0; i < info.length; i++) {
                if (!completePathOfLafClasses.exists(info[i].getClassName())) {
                    _mnuAvailableLookAndFeel.add(new JRadioButtonMenuItem(info[i].getName()));
                    completePathOfLafClasses.add(info[i].getClassName());
                    buttonGroupLookAndFeel.add(_mnuAvailableLookAndFeel.elementAt(completePathOfLafClasses.size() - 1));
                    menu2.add(_mnuAvailableLookAndFeel.elementAt(completePathOfLafClasses.size() - 1));
                    _mnuAvailableLookAndFeel.elementAt(completePathOfLafClasses.size() - 1).addActionListener(
                            new LookAndFeelAction(completePathOfLafClasses.get(completePathOfLafClasses.size() - 1)));
                    if (completePathOfLafClasses.get(completePathOfLafClasses.size() - 1)
                            .equals(UIManager.getLookAndFeel().getClass().toString().substring("class ".length()))) {
                        _mnuAvailableLookAndFeel.elementAt(completePathOfLafClasses.size() - 1).setSelected(true);
                    }
                }
            }
        }

        menu = createMenu("menu.view_main");
        add(menu);
        JScrollMenu subMenu2 = createScrollMenu("menu.view.highlighting");
        // Same as the Look and Feel menu: the list of the syntax styles is
        // long, so let it use most of the height of the screen instead of
        // showing just a few rows
        subMenu2.setMaximumScreenHeightRatio(0.9d);
        ButtonGroup bg = new ButtonGroup();
        syntaxGroup = bg;
        addSyntaxItem("SQL", SyntaxConstants.SYNTAX_STYLE_SQL, bg, subMenu2);
        addSyntaxItem("ActionScript", SyntaxConstants.SYNTAX_STYLE_ACTIONSCRIPT, bg, subMenu2);
        addSyntaxItem("Assembler (6502)", SyntaxConstants.SYNTAX_STYLE_ASSEMBLER_6502, bg, subMenu2);
        addSyntaxItem("Assembler (x86)", SyntaxConstants.SYNTAX_STYLE_ASSEMBLER_X86, bg, subMenu2);
        addSyntaxItem("BBCode", SyntaxConstants.SYNTAX_STYLE_BBCODE, bg, subMenu2);
        addSyntaxItem("C", SyntaxConstants.SYNTAX_STYLE_C, bg, subMenu2);
        addSyntaxItem("C++", SyntaxConstants.SYNTAX_STYLE_CPLUSPLUS, bg, subMenu2);
        addSyntaxItem("CSS", SyntaxConstants.SYNTAX_STYLE_CSS, bg, subMenu2);
        addSyntaxItem("CSV", SyntaxConstants.SYNTAX_STYLE_CSV, bg, subMenu2);
        addSyntaxItem("C#", SyntaxConstants.SYNTAX_STYLE_CSHARP, bg, subMenu2);
        addSyntaxItem("Clojure", SyntaxConstants.SYNTAX_STYLE_CLOJURE, bg, subMenu2);
        addSyntaxItem("D", SyntaxConstants.SYNTAX_STYLE_D, bg, subMenu2);
        addSyntaxItem("Dart", SyntaxConstants.SYNTAX_STYLE_DART, bg, subMenu2);
        addSyntaxItem("Delphi", SyntaxConstants.SYNTAX_STYLE_DELPHI, bg, subMenu2);
        addSyntaxItem("Docker", SyntaxConstants.SYNTAX_STYLE_DOCKERFILE, bg, subMenu2);
        addSyntaxItem("DTD", SyntaxConstants.SYNTAX_STYLE_DTD, bg, subMenu2);
        addSyntaxItem("Fortran", SyntaxConstants.SYNTAX_STYLE_FORTRAN, bg, subMenu2);
        addSyntaxItem("Go", SyntaxConstants.SYNTAX_STYLE_GO, bg, subMenu2);
        addSyntaxItem("Groovy", SyntaxConstants.SYNTAX_STYLE_GROOVY, bg, subMenu2);
        addSyntaxItem("Handlebars", SyntaxConstants.SYNTAX_STYLE_HANDLEBARS, bg, subMenu2);
        addSyntaxItem("Hosts", SyntaxConstants.SYNTAX_STYLE_HOSTS, bg, subMenu2);
        addSyntaxItem(".htaccess", SyntaxConstants.SYNTAX_STYLE_HTACCESS, bg, subMenu2);
        addSyntaxItem("HTML", SyntaxConstants.SYNTAX_STYLE_HTML, bg, subMenu2);
        addSyntaxItem("INI", SyntaxConstants.SYNTAX_STYLE_INI, bg, subMenu2);
        addSyntaxItem("Java", SyntaxConstants.SYNTAX_STYLE_JAVA, bg, subMenu2);
        addSyntaxItem("JavaScript", SyntaxConstants.SYNTAX_STYLE_JAVASCRIPT, bg, subMenu2);
        addSyntaxItem("JSON", SyntaxConstants.SYNTAX_STYLE_JSON, bg, subMenu2);
        addSyntaxItem("JSON with Comments", SyntaxConstants.SYNTAX_STYLE_JSON_WITH_COMMENTS, bg, subMenu2);
        addSyntaxItem("JSP", SyntaxConstants.SYNTAX_STYLE_JSP, bg, subMenu2);
        addSyntaxItem("Kotlin", SyntaxConstants.SYNTAX_STYLE_KOTLIN, bg, subMenu2);
        addSyntaxItem("LaTeX", SyntaxConstants.SYNTAX_STYLE_LATEX, bg, subMenu2);
        addSyntaxItem("Less", SyntaxConstants.SYNTAX_STYLE_LESS, bg, subMenu2);
        addSyntaxItem("Lisp", SyntaxConstants.SYNTAX_STYLE_LISP, bg, subMenu2);
        addSyntaxItem("Lua", SyntaxConstants.SYNTAX_STYLE_LUA, bg, subMenu2);
        addSyntaxItem("Makefile", SyntaxConstants.SYNTAX_STYLE_MAKEFILE, bg, subMenu2);
        addSyntaxItem("Markdown", SyntaxConstants.SYNTAX_STYLE_MARKDOWN, bg, subMenu2);
        addSyntaxItem("MXML", SyntaxConstants.SYNTAX_STYLE_MXML, bg, subMenu2);
        addSyntaxItem("NSIS", SyntaxConstants.SYNTAX_STYLE_NSIS, bg, subMenu2);
        addSyntaxItem("Perl", SyntaxConstants.SYNTAX_STYLE_PERL, bg, subMenu2);
        addSyntaxItem("PHP", SyntaxConstants.SYNTAX_STYLE_PHP, bg, subMenu2);
        addSyntaxItem("PowerShell", SyntaxConstants.SYNTAX_STYLE_POWERSHELL, bg, subMenu2);
        addSyntaxItem("Properties", SyntaxConstants.SYNTAX_STYLE_PROPERTIES_FILE, bg, subMenu2);
        addSyntaxItem("Proto", SyntaxConstants.SYNTAX_STYLE_PROTO, bg, subMenu2);
        addSyntaxItem("Python", SyntaxConstants.SYNTAX_STYLE_PYTHON, bg, subMenu2);
        addSyntaxItem("Ruby", SyntaxConstants.SYNTAX_STYLE_RUBY, bg, subMenu2);
        addSyntaxItem("Rust", SyntaxConstants.SYNTAX_STYLE_RUST, bg, subMenu2);
        addSyntaxItem("SAS", SyntaxConstants.SYNTAX_STYLE_SAS, bg, subMenu2);
        addSyntaxItem("Scala", SyntaxConstants.SYNTAX_STYLE_SCALA, bg, subMenu2);
        addSyntaxItem("Tcl", SyntaxConstants.SYNTAX_STYLE_TCL, bg, subMenu2);
        addSyntaxItem("TypeScript", SyntaxConstants.SYNTAX_STYLE_TYPESCRIPT, bg, subMenu2);
        addSyntaxItem("Unix Shell", SyntaxConstants.SYNTAX_STYLE_UNIX_SHELL, bg, subMenu2);
        addSyntaxItem("VHDL", SyntaxConstants.SYNTAX_STYLE_VHDL, bg, subMenu2);
        addSyntaxItem("Visual Basic", SyntaxConstants.SYNTAX_STYLE_VISUAL_BASIC, bg, subMenu2);
        addSyntaxItem("Windows batch", SyntaxConstants.SYNTAX_STYLE_WINDOWS_BATCH, bg, subMenu2);
        addSyntaxItem("XML", SyntaxConstants.SYNTAX_STYLE_XML, bg, subMenu2);
        addSyntaxItem("YAML", SyntaxConstants.SYNTAX_STYLE_YAML, bg, subMenu2);
        addSyntaxItem("No Highlighting", SyntaxConstants.SYNTAX_STYLE_NONE, bg, subMenu2);
        JRadioButtonMenuItem radioButtonMenu = (JRadioButtonMenuItem) subMenu2.getSubElements()[0].getSubElements()[0];
        radioButtonMenu.setSelected(true);
        menu.add(subMenu2);
        subMenu = createMenu("menu.view.docked_windows");
        subMenu.add(new JCheckBoxMenuItem(Actions.VIEW_CONSOLE));
        subMenu.add(new JCheckBoxMenuItem(Actions.VIEW_LOG));
        menu.add(subMenu);
        subMenu = createMenu("menu.view.focus_dockable_windows");
        subMenu.add(createMenuItem(Actions.MOVE_FOCUS_LEFT));
        subMenu.add(createMenuItem(Actions.MOVE_FOCUS_RIGHT));
        subMenu.add(createMenuItem(Actions.MOVE_FOCUS_UP));
        subMenu.add(createMenuItem(Actions.MOVE_FOCUS_DOWN));
        menu.add(subMenu);
        menu.addSeparator();
        cbCellRendering
                .setSelected(((FancyCellRenderingAction) Actions.FANCY_CELL_RENDERING).isFancyCellRenderingActivated());
        menu.add(cbCellRendering);
        cbShowDescriptionWindow
                .setSelected(((ShowDescriptionWindowAction) Actions.SHOW_DESCRIPTION_WINDOW).isVisible());
        menu.add(cbShowDescriptionWindow);
        cbParamAssistanceItem
                .setSelected(((ParameterAssistanceAction) Actions.PARAMETER_ASSISTANCE).isParameterAssistanceEnabled());
        menu.add(cbParamAssistanceItem);
        cbMatchedBracketPopupItem.setSelected(
                ((MatchedBracketPopupAction) Actions.MATCHED_BRACKET_POPUP).isMatchedBracketPopupEnabled());
        menu.add(cbMatchedBracketPopupItem);
        menu.addSeparator();
        JCheckBoxMenuItem fullScreenMenuItem = new JCheckBoxMenuItem(Actions.FULL_SCREEN);
        menu.add(fullScreenMenuItem);

        // Language menu
        menu = createMenu("menu.language");
        add(menu);
        LanguageManager langManager = LanguageManager.getInstance();
        ButtonGroup languageGroup = new ButtonGroup();
        LanguageManager.Language[] supportedLanguages = langManager.getSupportedLanguages();
        for (LanguageManager.Language language : supportedLanguages) {
            JRadioButtonMenuItem langItem = new JRadioButtonMenuItem(language.getNativeName());
            langItem.setSelected(language.getCode().equals(langManager.getCurrentLanguageCode()));
            langItem.addActionListener(e -> {
                // Clicking the already-active language is a no-op: keep it selected and
                // skip the confirmation dialog entirely, since there is nothing to confirm
                // or to switch
                if (language.getCode().equals(langManager.getCurrentLanguageCode())) {
                    return;
                }

                // Show confirmation dialog for language change
                String title = langManager.getString("dialog.language_change");
                String message = langManager.getString("message.language_change");

                int result = JOptionPane.showConfirmDialog(applicationFrame, message, title,
                        JOptionPane.INFORMATION_MESSAGE);

                if (result == JOptionPane.YES_OPTION) {
                    langManager.setLanguage(language.getCode());
                } else {
                    // User clicked No, revert the selection
                    langItem.setSelected(false);
                    // Find and select the current language item
                    for (AbstractButton button : java.util.Collections.list(languageGroup.getElements())) {
                        JRadioButtonMenuItem item = (JRadioButtonMenuItem) button;
                        if (item.getText().equals(langManager.getCurrentLanguage().getNativeName())) {
                            item.setSelected(true);
                            break;
                        }
                    }
                }
            });
            languageGroup.add(langItem);
            menu.add(langItem);
        }

        menu = createMenu("menu.help");
        add(menu);
        menu.add(Actions.HELP);
        menu.addSeparator();
        menu.add(Actions.ABOUT);

        macrosMenu = createScrollMenu("menu.macros");
        add(macrosMenu);
        macrosMenu.add(Actions.NEW_MACRO);
        macrosMenu.add(Actions.EDIT_MACRO);
        applicationFrame.loadMacros();
        refreshMacrosMenu();

        new UpdateChecker(this).check();

        setMnemonics(this);
    }

    private void setMnemonics(MenuElement menuElement) {
        Set<Character> used = new HashSet<>();
        MenuElement[] subElements = menuElement.getSubElements();
        for (MenuElement subElement : subElements) {
            AbstractButton item = (AbstractButton) subElement;
            char[] chars = item.getText().toCharArray();
            for (char aChar : chars) {
                if (used.add(aChar)) {
                    item.setMnemonic(aChar);
                    break;
                }
            }
            if (item instanceof JMenu) {
                setMnemonics(((JMenu) item).getPopupMenu());
            }
        }
    }

    public void refreshEditOptions() {
        ApplicationFrame applicationFrame = ApplicationFrame.getInstance();
        RSyntaxTextArea _OTVSyntaxTextArea = applicationFrame.getTextComponent();
        RTextScrollPane textScrollPane = applicationFrame.getTextScrollPane();

        cbViewLineHighlight.setSelected(_OTVSyntaxTextArea.getHighlightCurrentLine());
        cbFadeCurrentLineHighlight.setSelected(_OTVSyntaxTextArea.getFadeCurrentLineHighlight());
        cbViewLineNumbers.setSelected(textScrollPane.getLineNumbersEnabled());
        cbBookmarks.setSelected(textScrollPane.isIconRowHeaderEnabled());
        cbWordWrap.setSelected(_OTVSyntaxTextArea.getLineWrap());
        cbAntialiasing.setSelected(_OTVSyntaxTextArea.getAntiAliasingEnabled());
        cbMarkOccurrences.setSelected(_OTVSyntaxTextArea.getMarkOccurrences());
        cbRightToLeft.setSelected(!textScrollPane.getComponentOrientation().isLeftToRight());
        cbTabLines.setSelected(_OTVSyntaxTextArea.getPaintTabLines());
        cbAnimateBracketMatching.setSelected(_OTVSyntaxTextArea.getAnimateBracketMatching());
        cbPaintMatchedBracketPair.setSelected(_OTVSyntaxTextArea.getPaintMatchedBracketPair());
        cbTabsEmulatedBySpaces.setSelected(_OTVSyntaxTextArea.getTabsEmulated());
    }

    private void addThemeItem(String name, String themeXml, ButtonGroup bg, JMenu menu, boolean isSelected) {
        JRadioButtonMenuItem item = new JRadioButtonMenuItem(new ThemeAction(name, themeXml));
        bg.add(item);
        item.setSelected(isSelected);
        menu.add(item);
    }

    private void addThemeItem(String name, String themeXml, ButtonGroup bg, JMenu menu) {
        addThemeItem(name, themeXml, bg, menu, ThemeAction.DEFAULT_THEME_XML.equals(themeXml));
    }

    private void addSyntaxItem(String name, String style, ButtonGroup bg, JScrollMenu menu) {
        JRadioButtonMenuItem item = new JRadioButtonMenuItem(new ChangeSyntaxStyleAction(name, style));
        bg.add(item);
        menu.add(item);
        syntaxItems.put(style, item);
    }

    /**
     * Selects, in the menu that shows the syntax style of the text, the item of
     * the given style. The style is a property of each document, so this is
     * called when another document is shown.
     *
     * @param style The syntax style, one of {@link SyntaxConstants}.
     */
    public void selectSyntaxStyle(String style) {
        JRadioButtonMenuItem item = style == null ? null : syntaxItems.get(style);
        if (item != null) {
            item.setSelected(true);
        } else if (syntaxGroup != null) {
            syntaxGroup.clearSelection();
        }
    }

    private void addLineEndingItem(LineEnding lineEnding, JMenu menu) {
        JRadioButtonMenuItem item = new JRadioButtonMenuItem(
                new ChangeLineEndingAction(lineEnding.getDisplayName(), lineEnding));
        lineEndingGroup.add(item);
        menu.add(item);
        lineEndingItems.put(lineEnding, item);
    }

    /**
     * Selects, in the menu that shows the line ending of the text, the item of
     * the line ending of the document that is shown.
     */
    private void selectLineEnding() {
        EditorDocument document = ApplicationFrame.getInstance().getCurrentDocument();
        JRadioButtonMenuItem item = document == null ? null : lineEndingItems.get(document.getState().getLineEnding());
        if (item != null) {
            item.setSelected(true);
        } else {
            lineEndingGroup.clearSelection();
        }
    }

    /** {@inheritDoc} */
    @Override
    public void propertyChange(PropertyChangeEvent e) {
        String prop = e.getPropertyName();

        if (MacroManager.PROPERTY_MACROS.equals(prop)) {
            refreshMacrosMenu();
        }
    }

    /**
     * Refreshes the elements in the Macros menu to be in sync with the macros the
     * user has defined.
     */
    public void refreshMacrosMenu() {
        JScrollPopupMenu menu = (JScrollPopupMenu) macrosMenu.getSubElements()[0];
        while (menu.getSubElements().length > 2) {
            menu.remove(2);
        }

        macrosMenu.addSeparator();
        if (MacroManager.get().getMacroCount() > 0) {
            Iterator<Macro> i = MacroManager.get().getMacroIterator();
            while (i.hasNext()) {
                Macro macro = i.next();
                RunMacroAction a = new RunMacroAction(macro);
                macrosMenu.add(createMenuItem(a));
            }
        } else {
            String text = LanguageManager.getInstance().getString("menu.macros.no_macros_defined");
            JMenuItem item = new JMenuItem(text);
            item.setEnabled(false);
            macrosMenu.add(item);
        }

        remove(macrosMenu);
        add(macrosMenu);
    }

    public JMenu getMacrosMenu() {
        return macrosMenu;
    }

    /**
     * Creates a menu item from an action, with no tool tip.
     *
     * @param a The action.
     * @return The menu item.
     */
    private static final JMenuItem createMenuItem(Action a) {
        JMenuItem item = new JMenuItem(a);
        item.setToolTipText(null);
        return item;
    }

    /**
     * Creates a top-level or nested <code>JMenu</code> whose text comes from the
     * given i18n resource key, and tags it with that key (see
     * {@link #I18N_KEY_PROPERTY}) so it can be refreshed later on a language
     * change.
     */
    private JMenu createMenu(String i18nKey) {
        JMenu newMenu = new JMenu(LanguageManager.getInstance().getString(i18nKey));
        newMenu.putClientProperty(I18N_KEY_PROPERTY, i18nKey);
        return newMenu;
    }

    /**
     * Same as {@link #createMenu(String)}, but for a {@link JScrollMenu}.
     */
    private JScrollMenu createScrollMenu(String i18nKey) {
        JScrollMenu newMenu = new JScrollMenu(LanguageManager.getInstance().getString(i18nKey));
        newMenu.putClientProperty(I18N_KEY_PROPERTY, i18nKey);
        return newMenu;
    }

    /**
     * Called when the language changes. Automatically refreshes all GUI components.
     */
    @Override
    public void onLanguageChanged(java.util.Locale newLocale, java.util.ResourceBundle newBundle) {
        refreshAllComponents();
    }

    /**
     * (Re)registers the find/replace search-bar toggle actions with the
     * {@link CollapsibleSectionPanel}, and rebinds the two corresponding
     * menu items to them.
     * <p>
     * Called once from the constructor to set things up initially, and
     * again by {@code ApplicationFrame#refreshSearchComponentsLanguage()}
     * every time the language changes, since that method has to entirely
     * discard and rebuild the find/replace toolbars (RSTAUI caches their
     * internal strings in a way that can't otherwise be refreshed for a
     * new locale - see its javadoc for the full explanation). The old
     * actions returned by {@code addBottomComponent()} stay permanently
     * bound, via RSTAUI's own internal bookkeeping, to whichever toolbar
     * instance was current when they were created, so simply relabeling
     * them (as {@link #refreshAllComponents()} does) is not enough once
     * that instance has been thrown away - they have to be recreated
     * against the new one.
     * <p>
     * Re-adding the same keystroke ({@code Ctrl+F}/{@code Ctrl+R}) via
     * {@code addBottomComponent()} again simply overwrites its previous
     * binding in the panel's {@code InputMap}/{@code ActionMap}, so the
     * shortcut keeps working correctly; the old, now-unreferenced
     * {@code BottomComponentInfo} entry for the discarded toolbar is
     * harmless, since nothing looks it up by identity again.
     */
    public void rebuildSearchBarBottomComponents() {
        ApplicationFrame applicationFrame = ApplicationFrame.getInstance();
        CollapsibleSectionPanel csp = applicationFrame.getCollapsibleSectionPanel();
        int default_modifier = getToolkit().getMenuShortcutKeyMask();

        KeyStroke ks = KeyStroke.getKeyStroke(KeyEvent.VK_F, default_modifier);
        Action a = csp.addBottomComponent(ks, applicationFrame.getFindToolBar());
        a.putValue(Action.NAME, LanguageManager.getInstance().getString("menu.search.show_find_search_bar"));
        showFindSearchBarAction = a;
        if (showFindSearchBarMenuItem != null) {
            showFindSearchBarMenuItem.setAction(a);
        }

        ks = KeyStroke.getKeyStroke(KeyEvent.VK_R, default_modifier);
        a = csp.addBottomComponent(ks, applicationFrame.getReplaceToolBar());
        a.putValue(Action.NAME, LanguageManager.getInstance().getString("menu.search.show_replace_search_bar"));
        showReplaceSearchBarAction = a;
        if (showReplaceSearchBarMenuItem != null) {
            showReplaceSearchBarMenuItem.setAction(a);
        }
    }

    /**
     * Refreshes all GUI components to reflect the current language.
     */
    public void refreshAllComponents() {
        LanguageManager langManager = LanguageManager.getInstance();

        // Update menu texts
        updateMenuTexts(langManager);

        // These two actions come from RSTAUI's CollapsibleSectionPanel, not
        // from one of OTV's own Action subclasses, so they don't listen for
        // language changes on their own (see the field javadoc) and must be
        // refreshed here explicitly.
        if (showFindSearchBarAction != null) {
            showFindSearchBarAction.putValue(Action.NAME, langManager.getString("menu.search.show_find_search_bar"));
        }
        if (showReplaceSearchBarAction != null) {
            showReplaceSearchBarAction.putValue(Action.NAME,
                    langManager.getString("menu.search.show_replace_search_bar"));
        }

        // Repaint the menu bar
        revalidate();
        repaint();
    }

    /**
     * Updates all menu texts with localized strings.
     */
    private void updateMenuTexts(LanguageManager langManager) {
        // Get all menus and update their texts
        for (int i = 0; i < getMenuCount(); i++) {
            JMenu menu = getMenu(i);
            if (menu != null) {
                updateMenuText(menu, langManager);
            }
        }
    }

    /**
     * Recursively updates menu and menu item texts.
     *
     * The text is looked up through the i18n key stored on each menu via
     * {@link #I18N_KEY_PROPERTY} (set by {@link #createMenu(String)} /
     * {@link #createScrollMenu(String)} at construction time), rather than by
     * trying to recognize the menu from its currently displayed text: that text is
     * only in English before the very first language switch, so matching against
     * hardcoded English literals silently stops working on every switch after the
     * first one (and never covered submenus to begin with, since only the 10
     * top-level menus had a matching case).
     */
    private void updateMenuText(JMenu menu, LanguageManager langManager) {
        Object i18nKey = menu.getClientProperty(I18N_KEY_PROPERTY);
        if (i18nKey instanceof String) {
            menu.setText(langManager.getString((String) i18nKey));
        }

        // Update menu items recursively
        for (int i = 0; i < menu.getItemCount(); i++) {
            JMenuItem item = menu.getItem(i);
            if (item instanceof JMenu) {
                updateMenuText((JMenu) item, langManager);
            }
        }
    }
}