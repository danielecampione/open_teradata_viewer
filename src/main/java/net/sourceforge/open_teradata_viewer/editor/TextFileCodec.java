/*
 * Open Teradata Viewer ( editor )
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

package net.sourceforge.open_teradata_viewer.editor;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CharsetDecoder;
import java.nio.charset.CharsetEncoder;
import java.nio.charset.CodingErrorAction;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Turns the bytes of a text file into text and back, in the way the editors of
 * text files usually do: a byte order mark (BOM) tells the encoding without
 * doubt; otherwise the encoding is a given one or, if none is given, it is
 * guessed (a UTF-16LE file that has no BOM can be told by the look of its
 * bytes). Nothing is ever replaced by a substitute character: a file that is
 * read and written back is the same file, and text that cannot be represented
 * in an encoding is reported instead of being written with question marks.
 *
 * @author D. Campione
 *
 */
public final class TextFileCodec {

    public static final String UTF_8 = "UTF-8";

    public static final String UTF_16LE = "UTF-16LE";

    private static final String ISO_8859_1 = "ISO-8859-1";

    private static final String WINDOWS_1252 = "windows-1252";

    private static final byte[] NO_BYTES = new byte[0];

    /** See {@link #getDefaultEncoding()}. */
    private static final Charset SYSTEM_CHARSET = findSystemCharset(System.getProperty("os.name"),
            System.getProperty("sun.jnu.encoding"), System.getProperty("native.encoding"), Charset.defaultCharset());

    private TextFileCodec() {
    }

    /** The text of a file, with how it has been encoded. */
    public static final class Decoded {

        private final String text;
        private final String encoding;
        private final boolean bom;

        private Decoded(String text, String encoding, boolean bom) {
            this.text = text;
            this.encoding = encoding;
            this.bom = bom;
        }

        /** @return The text, without the BOM. */
        public String getText() {
            return text;
        }

        /** @return The name of the encoding, as {@link Charset#name()} gives it. */
        public String getEncoding() {
            return encoding;
        }

        /** @return <code>true</code> if the file started with a BOM. */
        public boolean hasBom() {
            return bom;
        }
    }

    /**
     * @return The names of the encodings that can be used to read and to write
     *         a file, sorted.
     */
    public static List<String> getEncodings() {
        List<String> names = new ArrayList<>();
        for (Charset charset : Charset.availableCharsets().values()) {
            if (charset.canEncode()) {
                names.add(charset.name());
            }
        }
        Collections.sort(names, String.CASE_INSENSITIVE_ORDER);
        return names;
    }

    /**
     * @return The name of the encoding of the system, which is the one of the
     *         files that are not Unicode and that other programs of the same
     *         computer write: on Windows the ANSI code page, whatever the
     *         default encoding of Java is, and elsewhere the default encoding
     *         of Java. See {@link #findSystemCharset(String, String, String, Charset)}.
     */
    public static String getDefaultEncoding() {
        return SYSTEM_CHARSET.name();
    }

    /**
     * Tells which encoding the files that are not Unicode are expected to be
     * in. Elsewhere than on Windows it is the default encoding of Java.
     * <p>
     * On Windows it is not, as the default encoding of Java does not tell the
     * encoding of the files that the other programs write: it is UTF-8 from
     * Java 18 on, and before that the way the application is started can
     * change it (<code>-Dfile.encoding=UTF-8</code>, which Gradle gives to the
     * programs it runs when it is itself started with it). Those files are in
     * the ANSI code page of Windows, which is what Notepad++ uses too:
     * <code>sun.jnu.encoding</code> is that code page and the option above does
     * not change it. If Windows is set to use UTF-8 for all the programs, the
     * ANSI code page is UTF-8 and cannot be the encoding of a file that is not
     * valid UTF-8: the code page that the language of the user has is used
     * instead, which Java 17 and later tell as <code>native.encoding</code>,
     * and Windows-1252 when it is not known.
     * <p>
     * The values of the properties are given instead of being read, so that
     * the choice can be checked for a system other than the one that is
     * running.
     *
     * @param osName The <code>os.name</code> property.
     * @param jnuEncoding The <code>sun.jnu.encoding</code> property, or
     *        <code>null</code>.
     * @param nativeEncoding The <code>native.encoding</code> property, or
     *        <code>null</code> (it does not exist before Java 17).
     * @param defaultCharset The default encoding of Java.
     * @return The encoding.
     */
    public static Charset findSystemCharset(String osName, String jnuEncoding, String nativeEncoding,
                                            Charset defaultCharset) {
        if (osName == null || !osName.startsWith("Windows")) {
            return defaultCharset;
        }
        for (String name : new String[] { jnuEncoding, nativeEncoding }) {
            Charset charset = codePageOrNull(name);
            if (charset != null) {
                return charset;
            }
        }
        return Charset.forName(WINDOWS_1252);
    }

    /**
     * @param name The name of an encoding, or <code>null</code>.
     * @return The encoding, or <code>null</code> if there is no name, if this
     *         Java platform does not know it or if it is one of Unicode, which
     *         is not a code page.
     */
    private static Charset codePageOrNull(String name) {
        if (name == null) {
            return null;
        }
        try {
            Charset charset = Charset.forName(name);
            return charset.name().startsWith("UTF-") ? null : charset;
        } catch (IllegalArgumentException iae) {
            // An empty name, or one that this Java platform does not know
            return null;
        }
    }

    /**
     * Reads the text of a file, guessing its encoding: the one of the BOM, if
     * there is one; otherwise UTF-16LE, if the bytes look like the text of a
     * UTF-16LE file that has no BOM (as Notepad++ takes it, with stricter
     * conditions: a file is not taken for it unless it clearly is one);
     * otherwise UTF-8, if the bytes are valid UTF-8 (this is the case of every
     * file that holds only ASCII characters, too); otherwise the encoding of
     * the system, if the bytes are valid in it (see
     * {@link #getDefaultEncoding()}); otherwise ISO-8859-1, which accepts every
     * byte. So the text is always read without losing anything.
     *
     * @param bytes The content of the file.
     * @return The text, and how it was encoded.
     */
    public static Decoded decode(byte[] bytes) {
        return decode(bytes, SYSTEM_CHARSET);
    }

    /**
     * Like {@link #decode(byte[])}, but the encoding that is tried after UTF-8
     * is the given one instead of the one of the system.
     *
     * @param bytes The content of the file.
     * @param platformCharset The encoding the non Unicode files are expected to
     *        be in.
     * @return The text, and how it was encoded.
     */
    public static Decoded decode(byte[] bytes, Charset platformCharset) {
        Decoded decoded = decodeIfRecognized(bytes);
        if (decoded != null) {
            return decoded;
        }
        for (String name : new String[] { UTF_8, platformCharset.name(), ISO_8859_1 }) {
            try {
                return decode(bytes, 0, Charset.forName(name), false);
            } catch (CharacterCodingException cce) {
                // The next one
            }
        }
        // ISO-8859-1 accepts every byte
        throw new IllegalStateException();
    }

    /**
     * Reads the text of a file in a given encoding, which is used only if the
     * file does not start with a BOM: the BOM tells the encoding without doubt.
     *
     * @param bytes The content of the file.
     * @param encoding The name of the encoding.
     * @return The text, and how it was encoded.
     * @throws CharacterCodingException If the file is not valid in the
     *         encoding. Nothing is replaced with a substitute character, as it
     *         would be lost writing the file back.
     */
    public static Decoded decode(byte[] bytes, String encoding) throws CharacterCodingException {
        Decoded decoded = decodeWithBom(bytes);
        if (decoded != null) {
            return decoded;
        }
        return decode(bytes, 0, Charset.forName(encoding), false);
    }

    /**
     * Reads again the text of a file that has already been read: the encoding
     * it had is kept, unless the file now starts with a BOM, or looks like a
     * UTF-16LE file that has no BOM (a file that someone has written again in
     * that encoding is read as such, whatever it was), or it is not valid in
     * that encoding anymore (then it is guessed, see {@link #decode(byte[])}).
     *
     * @param bytes The content of the file.
     * @param encoding The encoding the file had.
     * @return The text, and how it was encoded.
     */
    public static Decoded decodeAgain(byte[] bytes, String encoding) {
        Decoded decoded = decodeIfRecognized(bytes);
        if (decoded != null) {
            return decoded;
        }
        try {
            return decode(bytes, 0, Charset.forName(encoding), false);
        } catch (CharacterCodingException cce) {
            return decode(bytes);
        }
    }

    /**
     * Reads the text of a file whose bytes tell the encoding by themselves.
     *
     * @param bytes The content of the file.
     * @return The text, and how it was encoded, or <code>null</code> if the
     *         file has no BOM and does not look like UTF-16LE text.
     */
    private static Decoded decodeIfRecognized(byte[] bytes) {
        Decoded decoded = decodeWithBom(bytes);
        return decoded != null ? decoded : decodeUtf16LeWithoutBom(bytes);
    }

    private static Decoded decodeWithBom(byte[] b) {
        String name = null;
        int length = 0;
        if (b.length >= 4 && b[0] == 0 && b[1] == 0 && b[2] == (byte) 0xFE && b[3] == (byte) 0xFF) {
            name = "UTF-32BE";
            length = 4;
        } else if (b.length >= 4 && b[0] == (byte) 0xFF && b[1] == (byte) 0xFE && b[2] == 0 && b[3] == 0) {
            name = "UTF-32LE";
            length = 4;
        } else if (b.length >= 3 && b[0] == (byte) 0xEF && b[1] == (byte) 0xBB && b[2] == (byte) 0xBF) {
            name = UTF_8;
            length = 3;
        } else if (b.length >= 2 && b[0] == (byte) 0xFE && b[1] == (byte) 0xFF) {
            name = "UTF-16BE";
            length = 2;
        } else if (b.length >= 2 && b[0] == (byte) 0xFF && b[1] == (byte) 0xFE) {
            name = "UTF-16LE";
            length = 2;
        }
        if (name == null) {
            return null;
        }
        try {
            return decode(b, length, Charset.forName(name), true);
        } catch (CharacterCodingException cce) {
            // A BOM followed by something that is not valid: it was not a BOM
            return null;
        }
    }

    /**
     * Tells whether the bytes of a file that has no BOM are those of a
     * UTF-16LE text, and reads it if they are. Notepad++ does it too, asking
     * for an even length, a first byte that is not 0, a second byte that is 0
     * and the statistical test <code>IsTextUnicode</code> of Windows, which
     * Java does not have. It is done here before the file is taken for UTF-8,
     * as a UTF-16LE file that holds only ASCII characters is valid UTF-8 (every
     * second byte is a NUL).
     * <p>
     * A file that is wrongly taken for another encoding is still read without
     * losing anything, whereas a file that is wrongly taken for UTF-16LE is not
     * shown as it is, so a file is recognized only if everything agrees:
     * <ul>
     * <li>it has an even number of bytes, two characters at least (one is not
     * enough to see a pattern), and it starts with a character of the Latin-1
     * range (its second byte is 0), which is the condition of Notepad++;
     * <li>it has no control character other than the tab, the line feed, the
     * carriage return and the form feed, the NUL character included (which
     * leaves out UTF-32LE without BOM and binary files), and no U+FFFE or
     * U+FFFF, which are not characters;
     * <li>the upper bytes of its characters are almost always the same few, as
     * they are in the texts of the alphabetic scripts (the Latin, Greek,
     * Cyrillic, ... letters are in a few blocks of 256 characters): the three
     * upper bytes that are the most frequent are those of 90 percent of the
     * characters at least. This leaves out UTF-16BE read the wrong way round,
     * whose upper bytes are the ASCII letters, and also the texts that are
     * mostly in Chinese, Japanese or Korean, whose characters are spread over
     * many blocks: those are not recognized;
     * <li>it is valid UTF-16, with no surrogate that is not paired.
     * </ul>
     *
     * @param b The content of the file.
     * @return The text, as UTF-16LE without BOM, or <code>null</code> if the
     *         file does not look like it.
     */
    private static Decoded decodeUtf16LeWithoutBom(byte[] b) {
        if (b.length < 4 || (b.length & 1) != 0 || b[1] != 0) {
            return null;
        }
        int[] upperBytes = new int[256];
        for (int i = 0; i < b.length; i += 2) {
            int unit = (b[i] & 0xFF) | ((b[i + 1] & 0xFF) << 8);
            // The NUL character is a control character as well
            boolean allowedControl = unit == '\t' || unit == '\n' || unit == '\f' || unit == '\r';
            if (unit == 0xFFFE || unit == 0xFFFF || (Character.isISOControl(unit) && !allowedControl)) {
                return null;
            }
            upperBytes[b[i + 1] & 0xFF]++;
        }
        Arrays.sort(upperBytes);
        long mostFrequent = (long) upperBytes[255] + upperBytes[254] + upperBytes[253];
        if (mostFrequent * 10 < (long) (b.length / 2) * 9) {
            return null;
        }
        try {
            return decode(b, 0, Charset.forName(UTF_16LE), false);
        } catch (CharacterCodingException cce) {
            // A surrogate that is alone: not text
            return null;
        }
    }

    private static Decoded decode(byte[] bytes, int offset, Charset charset, boolean bom)
            throws CharacterCodingException {
        CharsetDecoder decoder = charset.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        String text = decoder.decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset)).toString();
        return new Decoded(text, charset.name(), bom);
    }

    /**
     * @param encoding The name of an encoding.
     * @param hadBom <code>true</code> if the file the text comes from started
     *        with a BOM.
     * @return <code>true</code> if {@link #encode(String, String, boolean)}
     *         must be told to write a BOM: the one the file had, if it is
     *         UTF-8 or UTF-16LE, whose files are found both with and without
     *         one, so that a file that is read and written back is the same
     *         file; always, for the other flavors of Unicode that have one,
     *         as an editor that does not write it makes the file unreadable
     *         to the programs that expect it.
     */
    public static boolean writesBom(String encoding, boolean hadBom) {
        switch (Charset.forName(encoding).name()) {
            case UTF_8:
            case UTF_16LE:
                return hadBom;
            case "UTF-16BE":
            case "UTF-32":
            case "UTF-32LE":
            case "UTF-32BE":
                return true;
            default:
                // "UTF-16" is written with its BOM by the encoder itself
                return false;
        }
    }

    /**
     * Turns some text into the bytes of a file.
     *
     * @param text The text.
     * @param encoding The name of the encoding.
     * @param bom <code>true</code> to write the BOM of the encoding first, if
     *        it has one.
     * @return The bytes.
     * @throws CharacterCodingException If the text has characters that cannot
     *         be represented in the encoding: no <code>?</code> is written in
     *         their place.
     */
    public static byte[] encode(String text, String encoding, boolean bom) throws CharacterCodingException {
        Charset charset = Charset.forName(encoding);
        CharsetEncoder encoder = charset.newEncoder().onMalformedInput(CodingErrorAction.REPORT)
                .onUnmappableCharacter(CodingErrorAction.REPORT);
        ByteBuffer buffer = encoder.encode(CharBuffer.wrap(text));
        byte[] body = new byte[buffer.remaining()];
        buffer.get(body);
        byte[] prefix = bom ? bomOf(charset.name()) : NO_BYTES;
        if (prefix.length == 0) {
            return body;
        }
        byte[] bytes = new byte[prefix.length + body.length];
        System.arraycopy(prefix, 0, bytes, 0, prefix.length);
        System.arraycopy(body, 0, bytes, prefix.length, body.length);
        return bytes;
    }

    private static byte[] bomOf(String name) {
        switch (name) {
            case UTF_8:
                return new byte[] { (byte) 0xEF, (byte) 0xBB, (byte) 0xBF };
            case UTF_16LE:
                return new byte[] { (byte) 0xFF, (byte) 0xFE };
            case "UTF-16BE":
                return new byte[] { (byte) 0xFE, (byte) 0xFF };
            case "UTF-32LE":
                return new byte[] { (byte) 0xFF, (byte) 0xFE, 0, 0 };
            case "UTF-32":
            case "UTF-32BE":
                return new byte[] { 0, 0, (byte) 0xFE, (byte) 0xFF };
            default:
                return NO_BYTES;
        }
    }
}
