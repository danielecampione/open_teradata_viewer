/*
 * Open Teradata Viewer ( util )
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

package net.sourceforge.open_teradata_viewer.util;

/**
 * Listens for lines being written to stdout and stderr by a
 * <code>ProcessRunner</code>.
 *
 * @author D. Campione
 *
 */
public interface ProcessRunnerOutputListener {

    /**
     * Called when output was written to stdout or stderr.
     *
     * @param p The process running.
     * @param output The output written.
     * @param stdout If <code>true</code>, this is stdout output. If
     *        <code>false</code>, it is stderr.
     */
    void outputWritten(Process p, String output, boolean stdout);

    /**
     * Called when the process completes.
     *
     * @param p The process that completed.
     * @param rc The return code, or {@link Integer#MIN_VALUE} if the process
     *        terminated abnormally.
     * @param e An exception. This will be <code>null</code> if the process
     *        terminated normally, or ended abruptly but somehow without
     *        throwing an exception.
     */
    void processCompleted(Process p, int rc, Throwable e);

}
