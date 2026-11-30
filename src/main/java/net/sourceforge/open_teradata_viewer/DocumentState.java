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

import java.io.File;
import java.sql.ResultSet;
import java.sql.Statement;

import net.sourceforge.open_teradata_viewer.editor.DefaultEncoding;
import net.sourceforge.open_teradata_viewer.editor.EncodingChoice;
import net.sourceforge.open_teradata_viewer.editor.FileSnapshot;
import net.sourceforge.open_teradata_viewer.editor.LineEnding;

/**
 * What an editor document holds besides its text: the file it was opened from
 * and what that file was like, the last query run on it and the results of that
 * query.
 * <p>
 * Everything that is shared by all the documents, like the database connection,
 * stays in {@link Context}, which exposes the state of the document currently
 * shown through its own accessors.
 *
 * @author D. Campione
 */
public final class DocumentState {

    private ResultSet resultSet;
    private int[] columnTypes;
    private String[] columnTypeNames;
    private String query;
    private File openedFile;
    private FileSnapshot fileSnapshot;
    private String encoding;
    private boolean bom;
    private LineEnding lineEnding = LineEnding.getDefault();
    private byte[][] savedLobs;

    public DocumentState() {
        // The encoding and the BOM are taken together: they are the ones that
        // were chosen together
        EncodingChoice defaultChoice = DefaultEncoding.getChoice();
        encoding = defaultChoice.getEncoding();
        bom = defaultChoice.hasBom();
    }

    public ResultSet getResultSet() {
        return resultSet;
    }

    /**
     * Replaces the currently held {@link ResultSet}, if any, with a new one
     * (or with <code>null</code>).
     * <p>
     * Before the reference is actually replaced, the {@link Statement} that
     * produced the <em>previous</em> {@link ResultSet} (if different from
     * the new one) is closed - which, per the JDBC specification, also
     * closes the {@link ResultSet} itself and releases the corresponding
     * server-side cursor. Without this, every successive query execution
     * (e.g. through <code>RunAction</code>) silently abandoned the previous
     * query's <code>Statement</code>/<code>ResultSet</code>, leaking JDBC
     * resources for the whole duration of the session.
     * <p>
     * The <em>current</em> {@link ResultSet} is never touched here, so
     * in-place grid editing/deletion (e.g. <code>DeleteAction</code>), which
     * relies on it staying open, is unaffected.
     *
     * @param resultSet the new {@link ResultSet} to hold, or
     *        <code>null</code>.
     */
    public void setResultSet(ResultSet resultSet) {
        if (this.resultSet != null && this.resultSet != resultSet) {
            try {
                Statement previousStatement = this.resultSet.getStatement();
                if (previousStatement != null) {
                    previousStatement.close();
                }
            } catch (Throwable t) {
                ExceptionDialog.hideException(t);
            }
        }
        this.resultSet = resultSet;
    }

    public int[] getColumnTypes() {
        return columnTypes;
    }

    public void setColumnTypes(int[] columnTypes) {
        this.columnTypes = columnTypes;
    }

    public String[] getColumnTypeNames() {
        return columnTypeNames;
    }

    public void setColumnTypeNames(String[] columnTypeNames) {
        this.columnTypeNames = columnTypeNames;
    }

    public String getQuery() {
        return query;
    }

    public void setQuery(String query) {
        this.query = query;
    }

    public File getOpenedFile() {
        return openedFile;
    }

    /**
     * Sets the file of the document. What was known about the previous file is
     * forgotten: {@link #setFileSnapshot(FileSnapshot)} has to be called
     * afterwards, once the file has been read or written.
     *
     * @param openedFile The file the document was opened from or saved in, or
     *        <code>null</code> if there is none.
     */
    public void setOpenedFile(File openedFile) {
        this.openedFile = openedFile;
        this.fileSnapshot = null;
    }

    /**
     * @return What the file of the document was like when the document read it
     *         or wrote it, or <code>null</code> if there is no file or it is not
     *         known. Whoever changes the file of the document, or changes what
     *         the file holds, has to keep it up to date.
     */
    public FileSnapshot getFileSnapshot() {
        return fileSnapshot;
    }

    /**
     * @param fileSnapshot What the file of the document is like, which is what
     *        the document holds of it, or <code>null</code> if it is not known.
     */
    public void setFileSnapshot(FileSnapshot fileSnapshot) {
        this.fileSnapshot = fileSnapshot;
    }

    /**
     * @return The name of the encoding the text of the document is read and
     *         written in: the one that new files are saved in (see
     *         {@link DefaultEncoding}) when the document was created, unless
     *         the file it comes from is in another one, or the document has
     *         been saved in a file in another one.
     */
    public String getEncoding() {
        return encoding;
    }

    public void setEncoding(String encoding) {
        this.encoding = encoding;
    }

    /**
     * @return <code>true</code> if the file the text comes from has a BOM or,
     *         for a document that has no file yet, if UTF-8 or UTF-16LE with a
     *         BOM is what new files are saved in (see {@link DefaultEncoding}).
     */
    public boolean hasBom() {
        return bom;
    }

    public void setBom(boolean bom) {
        this.bom = bom;
    }

    /**
     * @return The line ending the text of the document is written with: the
     *         one of the file it comes from or, for a document that has no file
     *         yet, the one of the files that are written on this platform. The
     *         text itself never holds carriage returns, see
     *         {@link LineEnding}.
     */
    public LineEnding getLineEnding() {
        return lineEnding;
    }

    public void setLineEnding(LineEnding lineEnding) {
        this.lineEnding = lineEnding;
    }

    public byte[][] getSavedLobs() {
        return savedLobs;
    }

    public void setSavedLobs(byte[][] savedLobs) {
        this.savedLobs = savedLobs;
    }
}
