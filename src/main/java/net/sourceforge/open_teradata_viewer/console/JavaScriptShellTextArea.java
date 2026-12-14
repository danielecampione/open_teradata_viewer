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

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.nio.charset.Charset;

import org.fife.ui.rsyntaxtextarea.SyntaxConstants;
import org.graalvm.polyglot.Context;
import org.graalvm.polyglot.PolyglotException;
import org.graalvm.polyglot.Value;

import net.sourceforge.open_teradata_viewer.ApplicationFrame;
import net.sourceforge.open_teradata_viewer.ExceptionDialog;

/**
 * A shell that lets the user work with the running application through
 * JavaScript, evaluated by the GraalVM JavaScript engine. The variables
 * {@link #APP_VARIABLE} and {@link #TEXT_AREA_VARIABLE} give access to the main
 * window and to the editor that is in use; any other variable that the user
 * defines is kept from a command to the next one.
 *
 * @author D. Campione
 */
class JavaScriptShellTextArea extends ConsoleTextArea {

    private static final long serialVersionUID = 4203518864173027759L;

    /** The variable that refers to the main window of the application. */
    static final String APP_VARIABLE = "app";

    /** The variable that refers to the editor that is in use. */
    static final String TEXT_AREA_VARIABLE = "textArea";

    /** The language id of JavaScript in the polyglot API. */
    private static final String LANGUAGE_ID = "js";

    /**
     * The engine, or null if it has not been initialized yet or could not be.
     */
    private transient Engine engine;

    /** Whether the engine has been initialized (or its initialization tried). */
    private boolean initialized;

    JavaScriptShellTextArea() {
    }

    @Override
    public void appendPrompt() {
        appendImpl("js> ", STYLE_PROMPT);
    }

    @Override
    protected String getSyntaxStyle() {
        return SyntaxConstants.SYNTAX_STYLE_JAVASCRIPT;
    }

    @Override
    protected String getUsageNote() {
        return getString("console.usage_js_shell");
    }

    /** Submits the entered JavaScript code. */
    @Override
    protected void handleSubmit(String text) {
        handleSubmitImpl(text, true);
    }

    /**
     * Submits the entered JavaScript code.
     *
     * @param code The text to submit.
     * @param appendPrompt Whether another prompt should be added to the text
     *        area after the command completes.
     */
    private void handleSubmitImpl(String code, boolean appendPrompt) {
        try {
            possiblyInitialize();
        } catch (Throwable t) {
            // The engine relies on internals of the JVM, so every detail is
            // needed to understand what is wrong with a new version of it
            ExceptionDialog.showException(t);
        }

        // Failed to initialize
        if (engine == null) {
            if (appendPrompt) {
                append(getString("console.error_js_not_initialized"), STYLE_STDERR);
                appendPrompt();
            }
            return;
        }

        engine.eval(code);

        if (appendPrompt) {
            appendPrompt();
        }
    }

    /**
     * Initializes the scripting engine, if it hasn't already been initialized.
     */
    private void possiblyInitialize() {
        if (initialized) {
            return;
        }
        initialized = true;

        engine = new Engine();
    }

    /**
     * The JavaScript engine. It is the only place that uses the classes of
     * GraalVM, and it is loaded the first time that a command is submitted:
     * should the engine be missing or fail to load, only this shell is
     * affected and the Console itself is still created.
     */
    private final class Engine {

        /** The JavaScript context. */
        private final Context context;

        /** Cached script bindings. */
        private final Value bindings;

        private final ConsoleOutputStream stdout;

        private final ConsoleOutputStream stderr;

        Engine() {
            stdout = new ConsoleOutputStream(STYLE_STDOUT);
            stderr = new ConsoleOutputStream(STYLE_STDERR);

            context = Context.newBuilder(LANGUAGE_ID).allowAllAccess(true)
                    // There is no compiler on a standard JVM: say nothing about it
                    .option("engine.WarnInterpreterOnly", "false").out(stdout).err(stderr).build();
            bindings = context.getBindings(LANGUAGE_ID);
        }

        /**
         * Evaluates the code and shows its output, its result or the error
         * that it caused.
         *
         * @param code The code to evaluate.
         */
        void eval(String code) {
            try {
                // The two variables below are always set again, but any other
                // variable defined by the user is kept
                ApplicationFrame app = ApplicationFrame.getInstance();
                bindings.putMember(APP_VARIABLE, app);
                bindings.putMember(TEXT_AREA_VARIABLE, app.getTextComponent());

                Value obj = context.eval(LANGUAGE_ID, code);
                stdout.flush();
                stderr.flush();

                if (obj != null) {
                    append(obj.toString(), STYLE_RESULT);
                }
            } catch (PolyglotException pe) {
                append(pe.getMessage(), STYLE_STDERR);
            } catch (Exception e) {
                StringWriter sw = new StringWriter();
                e.printStackTrace(new PrintWriter(sw));
                append(sw.toString(), STYLE_STDERR);
            }
        }
    }

    /** Listens for the output of the script and shows it in this console. */
    private class ConsoleOutputStream extends OutputStream {

        private final ByteArrayOutputStream baos;
        private final String style;

        ConsoleOutputStream(String style) {
            this.style = style;
            baos = new ByteArrayOutputStream();
        }

        @Override
        public void close() {
            // Do nothing
        }

        @Override
        public void flush() {
            if (baos.size() > 0) {
                // The engine writes in the default encoding of the JVM
                String content = baos.toString(Charset.defaultCharset());
                append(content, style);
                baos.reset();
            }
        }

        @Override
        public void write(int b) {
            baos.write(b);
            // Show every line as soon as it is complete. This assumes that
            // the output is ASCII based, but the flush that follows the
            // evaluation takes care of anything that is not
            if (b == '\n') {
                flush();
            }
        }

        @Override
        public void write(byte[] b, int off, int len) {
            baos.write(b, off, len);
        }
    }
}
