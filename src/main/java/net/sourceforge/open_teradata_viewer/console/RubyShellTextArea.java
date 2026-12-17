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

import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.util.regex.Pattern;

import javax.script.Bindings;
import javax.script.ScriptContext;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import org.fife.ui.rsyntaxtextarea.SyntaxConstants;

import net.sourceforge.open_teradata_viewer.ApplicationFrame;
import net.sourceforge.open_teradata_viewer.ExceptionDialog;

/**
 * A shell that lets the user work with the running application through Ruby,
 * evaluated by JRuby. The variables {@link #APP_VARIABLE} and
 * {@link #TEXT_AREA_VARIABLE} give access to the main window and to the editor
 * that is in use, and {@link #LAST_RESULT_VARIABLE} holds the value of the
 * previous command; any other variable that the user defines is kept from a
 * command to the next one.
 * <p>
 * JRuby is only used through the standard scripting API, so nothing here
 * depends on its classes: should it be missing, only this shell is affected.
 *
 * @author D. Campione
 */
class RubyShellTextArea extends ConsoleTextArea {

    private static final long serialVersionUID = -2874603941758320615L;

    /** The variable that refers to the main window of the application. */
    static final String APP_VARIABLE = JavaScriptShellTextArea.APP_VARIABLE;

    /** The variable that refers to the editor that is in use. */
    static final String TEXT_AREA_VARIABLE = JavaScriptShellTextArea.TEXT_AREA_VARIABLE;

    /** The variable that refers to the value of the previous command. */
    static final String LAST_RESULT_VARIABLE = "_";

    /**
     * The version of Ruby that the JRuby of the build supports, shown in the
     * usage note. The 9.4 line of JRuby, the last one that runs on Java 11, is
     * Ruby 3.1: it has to be changed together with the version of JRuby in
     * build.gradle.
     */
    static final String RUBY_VERSION = "3.1";

    /** The name that the JRuby engine is registered with. */
    private static final String ENGINE_NAME = "jruby";

    /**
     * The system property that tells JRuby what to do with the variables of
     * the scripts, and the value that this shell needs: the variables of a
     * command are kept for the next ones, and the variables that the shell
     * itself sets are plain local variables. With the default behavior
     * ("persistent") JRuby copies its own top level constants into the
     * bindings and sets them back before every command, and after a command
     * as common as <code>Object.new</code> the constant Object itself is nil
     * for the rest of the session, so that even require stops working.
     */
    private static final String LOCAL_VARIABLE_BEHAVIOR_PROPERTY = "org.jruby.embed.localvariable.behavior";
    private static final String LOCAL_VARIABLE_BEHAVIOR = "bsf";

    /** Loads the Java integration of JRuby. */
    private static final String INITIALIZATION_CODE = "require 'java'";

    /**
     * What the exception of a script that failed starts with, after the name
     * of the file and the line where the error was found: the first part of
     * the message of the error is that, and the second part is the error as
     * Ruby tells it.
     */
    private static final Pattern EVALUATION_ERROR_START = Pattern
            .compile("^Error during evaluation of Ruby in .*? at line \\d+: ");

    /** What the message of a syntax error starts with. */
    private static final String SYNTAX_ERROR_START = "org.jruby.exceptions.SyntaxError: ";

    /**
     * The engine, or null if it has not been initialized yet or could not be.
     */
    private transient ScriptEngine engine;

    /** Cached script bindings. */
    private transient Bindings bindings;

    /** The value of the previous command. */
    private transient Object lastResult;

    /** Whether the engine has been initialized (or its initialization tried). */
    private boolean initialized;

    private transient ConsoleWriter stdout;

    private transient ConsoleWriter stderr;

    RubyShellTextArea() {
    }

    @Override
    public void appendPrompt() {
        appendImpl("ruby> ", STYLE_PROMPT);
    }

    @Override
    protected String getSyntaxStyle() {
        return SyntaxConstants.SYNTAX_STYLE_RUBY;
    }

    @Override
    protected String getUsageNote() {
        return getString("console.usage_ruby_shell", RUBY_VERSION);
    }

    /** Submits the entered Ruby code. */
    @Override
    protected void handleSubmit(String text) {
        try {
            possiblyInitialize();
        } catch (Throwable t) {
            // The engine relies on internals of the JVM, so every detail is
            // needed to understand what is wrong with a new version of it
            ExceptionDialog.showException(t);
        }

        // Failed to initialize
        if (engine == null) {
            append(getString("console.error_ruby_not_initialized"), STYLE_STDERR);
            appendPrompt();
            return;
        }

        evaluate(text);
        appendPrompt();
    }

    /**
     * Initializes the scripting engine, if it hasn't already been initialized.
     */
    private void possiblyInitialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        // The engine reads this when it is created. It is a property of the
        // whole JVM, but nothing else in the application uses JRuby
        System.setProperty(LOCAL_VARIABLE_BEHAVIOR_PROPERTY, LOCAL_VARIABLE_BEHAVIOR);

        ScriptEngine rubyEngine = new ScriptEngineManager().getEngineByName(ENGINE_NAME);
        if (rubyEngine == null) {
            return;
        }
        bindings = rubyEngine.createBindings();
        rubyEngine.setBindings(bindings, ScriptContext.ENGINE_SCOPE);

        // Write stdout and stderr to this console. These must be wrapped in
        // PrintWriters for the standard print and puts methods to work
        stdout = new ConsoleWriter(STYLE_STDOUT);
        stderr = new ConsoleWriter(STYLE_STDERR);
        ScriptContext context = rubyEngine.getContext();
        context.setWriter(new PrintWriter(stdout));
        context.setErrorWriter(new PrintWriter(stderr));
        engine = rubyEngine;

        // Evaluating it is what starts JRuby, which takes a few seconds the
        // first time. What it returns is not for the user
        try {
            engine.eval(INITIALIZATION_CODE);
        } catch (ScriptException se) {
            append(massageScriptException(se), STYLE_STDERR);
        }
        showOutput();
    }

    /**
     * Evaluates the code and shows its output, its result or the error that it
     * caused.
     *
     * @param code The code to evaluate.
     */
    private void evaluate(String code) {
        String error = null;
        String result = null;
        try {
            // The two variables below are always set again, but any other
            // variable defined by the user is kept
            ApplicationFrame app = ApplicationFrame.getInstance();
            bindings.put(APP_VARIABLE, app);
            bindings.put(TEXT_AREA_VARIABLE, app.getTextComponent());
            bindings.put(LAST_RESULT_VARIABLE, lastResult);

            lastResult = engine.eval(code);
            if (lastResult != null) {
                // Ruby tells a float from an integer, so the result is shown
                // as it is: 2.0 is not 2
                result = lastResult.toString();
            }
        } catch (ScriptException se) {
            error = massageScriptException(se);
        } catch (Exception e) {
            StringWriter sw = new StringWriter();
            e.printStackTrace(new PrintWriter(sw));
            error = sw.toString();
        }

        // What the script wrote comes first, even if it was not a whole line
        showOutput();
        if (error != null) {
            append(error, STYLE_STDERR);
        } else if (result != null) {
            append(result, STYLE_RESULT);
        }
    }

    /** Shows what the script has written and is still waiting for its end of line. */
    private void showOutput() {
        stdout.finishLine();
        stderr.finishLine();
    }

    /**
     * Tries to strip what the scripting API adds in front of the error that
     * Ruby reports: the name of the exception that was wrapped by the
     * <code>javax.script.ScriptException</code> for a syntax error, and the
     * place where the error was found for any other. What is left starts with
     * the class of the Ruby error, as in <code>(NameError) undefined local
     * variable or method...</code>.
     *
     * @param e The exception to massage.
     * @return The error to show in the console.
     */
    static String massageScriptException(ScriptException e) {
        String text = e.getMessage();
        if (text == null) {
            return e.toString();
        }

        if (text.startsWith(SYNTAX_ERROR_START)) {
            return text.substring(SYNTAX_ERROR_START.length());
        }
        return EVALUATION_ERROR_START.matcher(text).replaceFirst("");
    }

    /**
     * Listens for the output of the script and shows it in this console. The
     * text is shown a line at a time, as soon as the line is complete: a
     * script writes a line with two calls, the text and the end of line (for
     * example <code>puts</code> does it), and showing each call on its own
     * would also add a line after the text. The last line, if the script did
     * not end it, is shown by {@link #finishLine()}.
     */
    private final class ConsoleWriter extends Writer {

        private final StringBuilder pending = new StringBuilder();
        private final String style;

        ConsoleWriter(String style) {
            this.style = style;
        }

        @Override
        public void close() {
            // Do nothing
        }

        /**
         * Does nothing: a script flushes its output when it likes (a
         * <code>$stdout.flush</code> in the middle of a line, for example),
         * which is not the end of the line.
         */
        @Override
        public void flush() {
            // Do nothing
        }

        @Override
        public synchronized void write(char[] buf, int off, int len) {
            pending.append(buf, off, len);
            int end = pending.lastIndexOf("\n");
            if (end >= 0) {
                String lines = pending.substring(0, end + 1);
                pending.delete(0, end + 1);
                // Not append(...): Writer has methods of that name
                RubyShellTextArea.this.append(lines, style);
            }
        }

        /** Shows the line that has been started and not ended. */
        synchronized void finishLine() {
            if (pending.length() > 0) {
                RubyShellTextArea.this.append(pending.toString(), style);
                pending.setLength(0);
            }
        }
    }
}
