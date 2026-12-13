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

package net.sourceforge.open_teradata_viewer.util;

/**
 * An enumeration of operating systems. Also provides a means of getting the
 * current operating system.
 *
 * @author D. Campione
 */
public enum OS {

    /**
     * Any Windows variant.
     */
    WINDOWS(false),

    /**
     * Any version of OS X.
     */
    MAC_OS_X(false),

    /**
     * Any Linux variant.
     */
    LINUX(true),

    /**
     * Solaris.
     */
    SOLARIS(true),

    /**
     * Any Operating System that does not match any of the other values in
     * this enum, such as z/OS.
     */
    OTHER(true);

    private final boolean caseSensitive;

    private static OS os;

    OS(boolean caseSensitive) {
        this.caseSensitive = caseSensitive;
    }

    /**
     * Returns the current OS. This can be handy for special-case situations
     * such as Mac OS X (special application registration) or Windows (allow
     * mixed case, etc.).
     *
     * @return The OS we're running on.
     */
    public static OS get() {
        return os;
    }

    /**
     * Returns whether the OS is case-sensitive.
     *
     * @return Whether the OS is case-sensitive.
     */
    public boolean isCaseSensitive() {
        return caseSensitive;
    }

    static {
        os = OTHER;
        String osName = System.getProperty("os.name");
        if (osName != null) { // Should always be true.
            osName = osName.toLowerCase();
            if (osName.contains("windows"))
                os = WINDOWS;
            else if (osName.contains("mac os x"))
                os = MAC_OS_X;
            else if (osName.contains("linux"))
                os = LINUX;
            else
                os = OTHER;
        }
    }

}
