/*
 * Open Teradata Viewer ( test editor )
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

package test.net.sourceforge.open_teradata_viewer.editor;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import net.sourceforge.open_teradata_viewer.editor.LineEnding;
import net.sourceforge.open_teradata_viewer.editor.TextFileCodec;
import net.sourceforge.open_teradata_viewer.editor.TextFileCodec.Decoded;

/**
 *
 *
 * @author D. Campione
 *
 */
public class TestTextFileCodec {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    private static byte[] bytes(int... values) {
        byte[] bytes = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            bytes[i] = (byte) values[i];
        }
        return bytes;
    }

    @Test
    public void asciiAndEmptyFilesAreUtf8() {
        Decoded ascii = TextFileCodec.decode("select 1;".getBytes(StandardCharsets.US_ASCII), WINDOWS_1252);
        assertEquals("UTF-8", ascii.getEncoding());
        assertFalse(ascii.hasBom());
        assertEquals("select 1;", ascii.getText());

        Decoded empty = TextFileCodec.decode(new byte[0], WINDOWS_1252);
        assertEquals("UTF-8", empty.getEncoding());
        assertEquals("", empty.getText());
    }

    @Test
    public void validUtf8IsPreferredToThePlatformEncoding() {
        Decoded decoded = TextFileCodec.decode("\u00e8\u20ac\uD83D\uDE00".getBytes(StandardCharsets.UTF_8), WINDOWS_1252);
        assertEquals("UTF-8", decoded.getEncoding());
        assertEquals("\u00e8\u20ac\uD83D\uDE00", decoded.getText());
    }

    @Test
    public void bomTellsTheEncodingAndIsNotPartOfTheText() {
        Object[][] cases = {
                { bytes(0xEF, 0xBB, 0xBF, 'a', 0xC3, 0xA8), "UTF-8", "a\u00e8" },
                { bytes(0xFF, 0xFE, 'a', 0, 0xAC, 0x20), "UTF-16LE", "a\u20ac" },
                { bytes(0xFE, 0xFF, 0, 'a', 0x20, 0xAC), "UTF-16BE", "a\u20ac" },
                { bytes(0xFF, 0xFE, 0, 0, 'a', 0, 0, 0), "UTF-32LE", "a" },
                { bytes(0, 0, 0xFE, 0xFF, 0, 0, 0, 'a'), "UTF-32BE", "a" } };
        for (Object[] c : cases) {
            Decoded decoded = TextFileCodec.decode((byte[]) c[0], WINDOWS_1252);
            assertEquals(c[1], decoded.getEncoding());
            assertTrue(decoded.hasBom());
            assertEquals(c[2], decoded.getText());
        }
    }

    @Test
    public void whatIsNotUtf8IsReadInThePlatformEncodingOrInLatin1() {
        Decoded decoded = TextFileCodec.decode(bytes('a', 0xE8, 0x80), WINDOWS_1252);
        assertEquals("windows-1252", decoded.getEncoding());
        assertEquals("a\u00e8\u20ac", decoded.getText());

        // 0x81 has no character in windows-1252: nothing is replaced, so the
        // encoding that has all of them is used
        Decoded undefined = TextFileCodec.decode(bytes('a', 0x81), WINDOWS_1252);
        assertEquals("ISO-8859-1", undefined.getEncoding());
        assertEquals("a\u0081", undefined.getText());

        Decoded utf8Platform = TextFileCodec.decode(bytes('a', 0xE8), StandardCharsets.UTF_8);
        assertEquals("ISO-8859-1", utf8Platform.getEncoding());
        assertEquals("a\u00e8", utf8Platform.getText());
    }

    @Test
    public void readingAndWritingBackGivesTheSameBytes() throws Exception {
        Random random = new Random(20261108L);
        for (int i = 0; i < 2000; i++) {
            byte[] original = new byte[random.nextInt(40)];
            random.nextBytes(original);
            // Some files start with a BOM, as real ones do
            if (i % 5 == 0 && original.length >= 4) {
                byte[][] boms = { bytes(0xEF, 0xBB, 0xBF), bytes(0xFF, 0xFE), bytes(0xFE, 0xFF) };
                byte[] bom = boms[i % 3];
                System.arraycopy(bom, 0, original, 0, bom.length);
            }
            for (Charset platform : new Charset[] { WINDOWS_1252, StandardCharsets.UTF_8 }) {
                Decoded decoded = TextFileCodec.decode(original, platform);
                byte[] written = TextFileCodec.encode(decoded.getText(), decoded.getEncoding(),
                        TextFileCodec.writesBom(decoded.getEncoding(), decoded.hasBom()));
                assertArrayEquals(original, written, "iteration " + i + ", " + platform);
            }
        }
    }

    @Test
    public void aGivenEncodingIsUsedWhenThereIsNoBom() throws Exception {
        Decoded decoded = TextFileCodec.decode(bytes('a', 0xE8), "windows-1252");
        assertEquals("windows-1252", decoded.getEncoding());
        assertEquals("a\u00e8", decoded.getText());

        // The BOM wins
        Decoded withBom = TextFileCodec.decode(bytes(0xEF, 0xBB, 0xBF, 'a'), "windows-1252");
        assertEquals("UTF-8", withBom.getEncoding());
        assertTrue(withBom.hasBom());
    }

    @Test
    public void aFileThatIsNotValidInTheGivenEncodingIsReportedNotReplaced() {
        assertThrows(CharacterCodingException.class, () -> TextFileCodec.decode(bytes('a', 0xE8), "UTF-8"));
        assertThrows(CharacterCodingException.class, () -> TextFileCodec.decode(bytes('a', 0x81), "windows-1252"));
    }

    @Test
    public void readingAgainKeepsTheEncodingWhileItIsValid() {
        Decoded kept = TextFileCodec.decodeAgain(bytes('a', 0xE8), "windows-1252");
        assertEquals("windows-1252", kept.getEncoding());

        Decoded guessed = TextFileCodec.decodeAgain(bytes('a', 0xE8), "UTF-8");
        assertFalse("UTF-8".equals(guessed.getEncoding()));
        assertEquals("a\u00e8", guessed.getText());

        Decoded bom = TextFileCodec.decodeAgain(bytes(0xFF, 0xFE, 'a', 0), "windows-1252");
        assertEquals("UTF-16LE", bom.getEncoding());
    }

    @Test
    public void textThatDoesNotFitIsReportedNotWrittenAsQuestionMarks() {
        assertThrows(CharacterCodingException.class, () -> TextFileCodec.encode("a\u20ac", "ISO-8859-1", false));
        assertThrows(CharacterCodingException.class, () -> TextFileCodec.encode("\uD83D", "UTF-8", false));
        assertThrows(CharacterCodingException.class, () -> TextFileCodec.encode("\u00e8", "US-ASCII", false));
    }

    @Test
    public void bomIsWrittenWhenAskedAndOnlyOnce() throws Exception {
        assertArrayEquals(bytes(0xEF, 0xBB, 0xBF, 'a'), TextFileCodec.encode("a", "UTF-8", true));
        assertArrayEquals(bytes('a'), TextFileCodec.encode("a", "UTF-8", false));
        assertArrayEquals(bytes(0xFF, 0xFE, 'a', 0), TextFileCodec.encode("a", "UTF-16LE", true));
        assertArrayEquals(bytes(0xFE, 0xFF, 0, 'a'), TextFileCodec.encode("a", "UTF-16BE", true));
        assertArrayEquals(bytes(0xFF, 0xFE, 0, 0, 'a', 0, 0, 0), TextFileCodec.encode("a", "UTF-32LE", true));
        assertArrayEquals(bytes(0, 0, 0xFE, 0xFF, 0, 0, 0, 'a'), TextFileCodec.encode("a", "UTF-32BE", true));
        assertArrayEquals(bytes(0, 0, 0xFE, 0xFF, 0, 0, 0, 'a'), TextFileCodec.encode("a", "UTF-32", true));
        // The encoder of UTF-16 writes it by itself
        assertArrayEquals(bytes(0xFE, 0xFF, 0, 'a'), TextFileCodec.encode("a", "UTF-16", false));
        assertArrayEquals(bytes(0xE8), TextFileCodec.encode("\u00e8", "ISO-8859-1", true));
    }

    @Test
    public void bomRules() {
        // The BOM that the file had is the one that is written, for these
        for (String name : new String[] { "UTF-8", "UTF-16LE" }) {
            assertTrue(TextFileCodec.writesBom(name, true), name);
            assertFalse(TextFileCodec.writesBom(name, false), name);
        }
        // The BOM of these cannot be left out
        for (String name : new String[] { "UTF-16BE", "UTF-32", "UTF-32LE", "UTF-32BE" }) {
            assertTrue(TextFileCodec.writesBom(name, false), name);
            assertTrue(TextFileCodec.writesBom(name, true), name);
        }
        assertFalse(TextFileCodec.writesBom("UTF-16", false));
        assertFalse(TextFileCodec.writesBom("windows-1252", true));
    }

    @Test
    public void aUtf16LeFileWithoutABomIsWrittenBackWithoutOne() throws Exception {
        byte[] original = bytes('a', 0, 0xAC, 0x20, '\r', 0, '\n', 0);
        Decoded decoded = TextFileCodec.decode(original, "UTF-16LE");
        assertEquals("UTF-16LE", decoded.getEncoding());
        assertFalse(decoded.hasBom());
        assertEquals("a\u20ac\r\n", decoded.getText());
        assertArrayEquals(original, TextFileCodec.encode(decoded.getText(), decoded.getEncoding(),
                TextFileCodec.writesBom(decoded.getEncoding(), decoded.hasBom())));

        // And the one that has a BOM keeps it
        byte[] withBom = bytes(0xFF, 0xFE, 'a', 0, 0xAC, 0x20);
        Decoded decodedWithBom = TextFileCodec.decode(withBom, "UTF-16LE");
        assertTrue(decodedWithBom.hasBom());
        assertArrayEquals(withBom, TextFileCodec.encode(decodedWithBom.getText(), decodedWithBom.getEncoding(),
                TextFileCodec.writesBom(decodedWithBom.getEncoding(), decodedWithBom.hasBom())));
    }

    @Test
    public void aUtf16LeFileWithoutABomKeepsItsLineEndingsToo() throws Exception {
        // What the editor does with a file: the text of the document has only
        // line feeds, and the line ending of the file is given back
        for (String lineEnding : new String[] { "\r\n", "\n", "\r" }) {
            byte[] original = TextFileCodec.encode("select 1" + lineEnding + "from t" + lineEnding, "UTF-16LE", false);
            Decoded decoded = TextFileCodec.decode(original, "UTF-16LE");
            LineEnding detected = LineEnding.detect(decoded.getText());
            String text = LineEnding.normalize(decoded.getText());
            assertEquals("select 1\nfrom t\n", text);
            byte[] written = TextFileCodec.encode(detected.toFile(text), decoded.getEncoding(),
                    TextFileCodec.writesBom(decoded.getEncoding(), decoded.hasBom()));
            assertArrayEquals(original, written, "line ending " + lineEnding.length());
        }
    }

    @Test
    public void utf16LeTextIsWrittenBackToTheSameBytesWithAndWithoutABom() throws Exception {
        Random random = new Random(20261129L);
        for (int i = 0; i < 500; i++) {
            StringBuilder text = new StringBuilder();
            int length = random.nextInt(30);
            for (int j = 0; j < length; j++) {
                int codePoint;
                do {
                    codePoint = random.nextInt(0x110000);
                    // What cannot be written is not a character of a text
                } while (codePoint >= 0xD800 && codePoint <= 0xDFFF);
                text.appendCodePoint(codePoint);
            }
            for (boolean bom : new boolean[] { false, true }) {
                byte[] original = TextFileCodec.encode(text.toString(), "UTF-16LE", bom);
                Decoded decoded = TextFileCodec.decode(original, "UTF-16LE");
                assertEquals(text.toString(), decoded.getText(), "iteration " + i);
                assertEquals(bom, decoded.hasBom(), "iteration " + i);
                assertArrayEquals(original, TextFileCodec.encode(decoded.getText(), decoded.getEncoding(),
                        TextFileCodec.writesBom(decoded.getEncoding(), decoded.hasBom())), "iteration " + i);
            }
        }
    }

    /** The bytes of a text in UTF-16LE, without BOM. */
    private static byte[] utf16Le(String text) throws Exception {
        return TextFileCodec.encode(text, "UTF-16LE", false);
    }

    private static void assertRecognized(byte[] file, String expectedText, String message) {
        for (Charset system : new Charset[] { StandardCharsets.UTF_8, WINDOWS_1252, StandardCharsets.ISO_8859_1 }) {
            Decoded decoded = TextFileCodec.decode(file, system);
            assertEquals("UTF-16LE", decoded.getEncoding(), message + " " + system);
            assertFalse(decoded.hasBom(), message);
            assertEquals(expectedText, decoded.getText(), message);
        }
    }

    private static void assertNotRecognized(byte[] file, String message) {
        for (Charset system : new Charset[] { StandardCharsets.UTF_8, WINDOWS_1252 }) {
            assertFalse("UTF-16LE".equals(TextFileCodec.decode(file, system).getEncoding()), message);
        }
    }

    @Test
    public void aUtf16LeFileWithoutABomIsRecognized() throws Exception {
        // Only ASCII characters: it is valid UTF-8 too, with a NUL after each
        // character, and it is recognized all the same
        assertRecognized(bytes('a', 0, 'b', 0), "ab", "ascii");
        assertRecognized(utf16Le("select 1;"), "select 1;", "ascii, one line");
        assertRecognized(utf16Le("select *\r\nfrom t\r\n"), "select *\r\nfrom t\r\n", "crlf");
        assertRecognized(utf16Le("a\tb\fc\n"), "a\tb\fc\n", "tab and form feed");
        // Characters of the Latin-1 range and a few more, which a file that
        // is valid in no Unicode encoding would not have: the file used to be
        // read as Windows-1252 or ISO-8859-1, NULs included
        assertRecognized(utf16Le("caff\u00e8\r\n"), "caff\u00e8\r\n", "accented letter");
        assertRecognized(utf16Le("a \u20ac \u201cb\u201d \u2013 \u00e8"), "a \u20ac \u201cb\u201d \u2013 \u00e8",
                "euro, quotes, dash");
        assertRecognized(utf16Le("price \u0141\u00f3d\u017a \u0105\u0119"), "price \u0141\u00f3d\u017a \u0105\u0119",
                "latin extended");
        // The scripts that are written with a few blocks of characters, when
        // the file starts with an ASCII character
        assertRecognized(utf16Le("-- \u041f\u0440\u0438\u0432\u0435\u0442 \u043c\u0438\u0440\r\n"),
                "-- \u041f\u0440\u0438\u0432\u0435\u0442 \u043c\u0438\u0440\r\n", "cyrillic");
        assertRecognized(utf16Le("-- \u0393\u03b5\u03b9\u03b1 \u03c3\u03bf\u03c5 \u03ba\u03cc\u03c3\u03bc\u03b5\r\n"),
                "-- \u0393\u03b5\u03b9\u03b1 \u03c3\u03bf\u03c5 \u03ba\u03cc\u03c3\u03bc\u03b5\r\n", "greek");
        assertRecognized(utf16Le("-- \u05e9\u05dc\u05d5\u05dd \u05e2\u05d5\u05dc\u05dd\r\n"),
                "-- \u05e9\u05dc\u05d5\u05dd \u05e2\u05d5\u05dc\u05dd\r\n", "hebrew");
        assertRecognized(utf16Le("-- \u0645\u0631\u062d\u0628\u0627 \u0628\u0627\u0644\u0639\u0627\u0644\u0645\r\n"),
                "-- \u0645\u0631\u062d\u0628\u0627 \u0628\u0627\u0644\u0639\u0627\u0644\u0645\r\n", "arabic");
        // A pair of surrogates is one character (an emoji, here)
        assertRecognized(utf16Le("ok \uD83D\uDE00"), "ok \uD83D\uDE00", "surrogate pair");
        // Only a little of other scripts in a text that is mostly Latin
        StringBuilder mostlyLatin = new StringBuilder("-- ");
        for (int i = 0; i < 20; i++) {
            mostlyLatin.append("select a, b, c from t where x = 1;\r\n");
        }
        mostlyLatin.append("-- \u4f60\u597d\u4e16\u754c\r\n");
        assertRecognized(utf16Le(mostlyLatin.toString()), mostlyLatin.toString(), "a few chinese characters");
    }

    @Test
    public void aRecognizedUtf16LeFileIsWrittenBackToTheSameBytes() throws Exception {
        // What the editor does with a file that is opened and saved again
        for (String lineEnding : new String[] { "\r\n", "\n", "\r" }) {
            byte[] original = utf16Le("select 1" + lineEnding + "-- caff\u00e8 \u20ac" + lineEnding + "from t" + lineEnding);
            Decoded decoded = TextFileCodec.decode(original, WINDOWS_1252);
            assertEquals("UTF-16LE", decoded.getEncoding());
            assertFalse(decoded.hasBom());
            LineEnding detected = LineEnding.detect(decoded.getText());
            String text = LineEnding.normalize(decoded.getText());
            byte[] written = TextFileCodec.encode(detected.toFile(text), decoded.getEncoding(),
                    TextFileCodec.writesBom(decoded.getEncoding(), decoded.hasBom()));
            assertArrayEquals(original, written, "line ending " + lineEnding.length());
        }
    }

    @Test
    public void randomTextOfAnAlphabeticScriptIsRecognizedAndWrittenBackToTheSameBytes() throws Exception {
        // Ranges of characters: ASCII, Latin-1 and Latin Extended letters,
        // Greek, Cyrillic and the punctuation that texts have
        int[][] ranges = { { 0x20, 0x7E }, { 0xA0, 0xFF }, { 0x100, 0x17F }, { 0x391, 0x3C9 }, { 0x410, 0x44F },
                { 0x2013, 0x2026 } };
        Random random = new Random(20261130L);
        for (int i = 0; i < 2000; i++) {
            StringBuilder text = new StringBuilder();
            // The file starts with a character of the Latin-1 range
            text.append((char) ('a' + random.nextInt(26)));
            int length = 1 + random.nextInt(200);
            // A text is written in one script, with the ASCII characters of
            // the punctuation and of the digits (most of the characters in
            // the first and in the last block of the Latin letters)
            int script = random.nextInt(ranges.length);
            for (int j = 0; j < length; j++) {
                int[] range = random.nextInt(4) == 0 ? ranges[0] : ranges[script];
                text.append((char) (range[0] + random.nextInt(range[1] - range[0] + 1)));
            }
            byte[] original = utf16Le(text.toString());
            Decoded decoded = TextFileCodec.decode(original, WINDOWS_1252);
            if ("UTF-16LE".equals(decoded.getEncoding())) {
                assertFalse(decoded.hasBom(), "iteration " + i);
                assertEquals(text.toString(), decoded.getText(), "iteration " + i);
                assertArrayEquals(original, TextFileCodec.encode(decoded.getText(), decoded.getEncoding(),
                        TextFileCodec.writesBom(decoded.getEncoding(), decoded.hasBom())), "iteration " + i);
            } else {
                // Not recognized, because the text has too many different
                // upper bytes: it must be a text with the characters of three
                // blocks or more in the same proportions
                assertTrue(script >= 2 || text.length() < 3, "iteration " + i + " script " + script);
            }
        }
    }

    @Test
    public void aFileThatIsNotUtf16LeTextIsNotRecognizedAsSuch() throws Exception {
        // UTF-16BE without BOM, which starts with a NUL
        assertNotRecognized(bytes(0, 'a', 0, 'b', 0, 'c'), "utf-16be, ascii");
        // UTF-16BE that has no NUL as first byte and a NUL as second byte, so
        // that it passes the conditions on the start of the file: it read
        // the wrong way round gives characters of the CJK block. Only the
        // concentration of the upper bytes tells it is not UTF-16LE
        StringBuilder bigEndian = new StringBuilder();
        bigEndian.append((char) 0x2000);
        for (char c = 'a'; c <= 'z'; c++) {
            bigEndian.append(c);
        }
        byte[] backwards = TextFileCodec.encode(bigEndian.toString(), "UTF-16BE", false);
        assertEquals(0x20, backwards[0]);
        assertEquals(0, backwards[1]);
        assertNotRecognized(backwards, "utf-16be, starting with a NUL-ended pair");
        // UTF-32LE without BOM
        assertNotRecognized(TextFileCodec.encode("ab", "UTF-32LE", false), "utf-32le");
        assertNotRecognized(TextFileCodec.encode("select 1", "UTF-32LE", false), "utf-32le, longer");
        // A NUL, wherever it is
        assertNotRecognized(bytes('a', 0, 'b', 0, 0, 0, 'c', 0), "nul inside");
        assertNotRecognized(bytes('a', 0, 'b', 0, 'c', 0, 0, 0), "nul at the end");
        // An odd number of bytes: truncated
        assertNotRecognized(bytes('a', 0, 'b', 0, 'c'), "odd length");
        // Not even two characters
        assertNotRecognized(bytes('a', 0), "one character");
        assertNotRecognized(bytes(), "empty");
        // The first character is not of U+0001 to U+00FF (as in Notepad++)
        assertNotRecognized(utf16Le("\u041f\u0440\u0438\u0432\u0435\u0442"), "cyrillic first");
        assertNotRecognized(utf16Le("\u0141\u00f3d\u017a"), "latin extended first");
        // The first byte is a NUL
        assertNotRecognized(bytes(0, 0, 'a', 0), "nul first");
    }

    @Test
    public void controlCharactersAndNonCharactersAreNotText() throws Exception {
        for (int control : new int[] { 0x01, 0x07, 0x08, 0x0B, 0x1B, 0x1F, 0x7F, 0x85, 0x9F }) {
            assertNotRecognized(utf16Le("ab" + (char) control + "cd"), "control " + control);
        }
        assertNotRecognized(utf16Le("ab\uFFFEcd"), "U+FFFE");
        assertNotRecognized(utf16Le("ab\uFFFFcd"), "U+FFFF");
        // A control character at the start of the file as well
        assertNotRecognized(bytes(0x01, 0, 'a', 0), "control first");
        // The control characters that a text has are text
        assertRecognized(utf16Le("a\tb\nc\rd\fe"), "a\tb\nc\rd\fe", "tab, lf, cr and ff");
    }

    @Test
    public void aSurrogateThatIsAloneIsNotText() throws Exception {
        assertNotRecognized(bytes('a', 0, 'b', 0, 0x3D, 0xD8, 'c', 0), "high surrogate alone");
        assertNotRecognized(bytes('a', 0, 'b', 0, 0x00, 0xDE, 'c', 0), "low surrogate alone");
        assertNotRecognized(bytes('a', 0, 'b', 0, 0x00, 0xDE, 0x3D, 0xD8), "surrogates the wrong way round");
        // At the end, too
        assertNotRecognized(bytes('a', 0, 'b', 0, 'c', 0, 0x3D, 0xD8), "high surrogate at the end");
    }

    @Test
    public void textThatIsMostlyChineseJapaneseOrKoreanIsNotRecognized() throws Exception {
        // Its characters are spread over many blocks of 256 characters:
        // accepted, the file is read as it was before (and Notepad++ asks for
        // the statistical test of Windows, which is not known here)
        StringBuilder text = new StringBuilder("-- ");
        for (int i = 0; i < 200; i++) {
            text.append((char) (0x4E00 + i * 37));
        }
        assertNotRecognized(utf16Le(text.toString()), "cjk");
        // The same text with its ASCII characters would have been recognized
        // if the characters that are not ASCII were not that many
        StringBuilder ascii = new StringBuilder("-- ");
        for (int i = 0; i < 200; i++) {
            ascii.append((char) ('a' + i % 26));
        }
        assertRecognized(utf16Le(ascii.toString()), ascii.toString(), "ascii only");
    }

    @Test
    public void theUpperBytesThatAreTheMostFrequentDecideAtNinetyPercent() throws Exception {
        // 100 characters: the first one (ASCII), then groups of characters of
        // the blocks U+01xx, U+02xx, U+03xx (the three most frequent upper
        // bytes with 0x00) and of other blocks
        for (int otherBlocks : new int[] { 0, 5, 10, 11, 12, 25 }) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < 100; i++) {
                if (i >= 100 - otherBlocks) {
                    // A different block for each one of these
                    text.append((char) (0x0500 + (i - (100 - otherBlocks)) * 0x0100 + 0x41));
                } else {
                    // The three most frequent upper bytes: 0x00, 0x01, 0x02
                    text.append((char) (((i % 3) << 8) + 'a' + (i % 26)));
                }
            }
            // The first character is ASCII, the other ones can be anything
            text.setCharAt(0, 'a');
            byte[] file = utf16Le(text.toString());
            // 100 characters, otherBlocks of which have a rare upper byte
            boolean recognized = "UTF-16LE".equals(TextFileCodec.decode(file, WINDOWS_1252).getEncoding());
            assertEquals(otherBlocks <= 10, recognized, otherBlocks + " characters of other blocks");
        }
    }

    @Test
    public void binaryDataIsNotRecognized() {
        Random random = new Random(20261130L);
        for (int i = 0; i < 5000; i++) {
            byte[] data = new byte[40 + 2 * random.nextInt(200)];
            random.nextBytes(data);
            // It passes the conditions on the start of the file
            if (data[0] == 0) {
                data[0] = 1;
            }
            data[1] = 0;
            assertFalse("UTF-16LE".equals(TextFileCodec.decode(data, WINDOWS_1252).getEncoding()), "iteration " + i);
        }
    }

    @Test
    public void anEncodingThatIsGivenIsNeverReplacedByTheLookOfTheBytes() throws Exception {
        byte[] file = utf16Le("select 1;\r\n");
        // What the user chooses is obeyed, as a file that is not valid in it
        // is reported and not read in another one
        Decoded utf8 = TextFileCodec.decode(file, "UTF-8");
        assertEquals("UTF-8", utf8.getEncoding());
        // The characters of the file, each one followed by a NUL
        StringBuilder withNuls = new StringBuilder();
        for (char c : "select 1;\r\n".toCharArray()) {
            withNuls.append(c).append('\u0000');
        }
        assertEquals(withNuls.toString(), utf8.getText());
        assertEquals("windows-1252", TextFileCodec.decode(file, "windows-1252").getEncoding());
        Decoded utf16 = TextFileCodec.decode(file, "UTF-16LE");
        assertEquals("UTF-16LE", utf16.getEncoding());
        assertFalse(utf16.hasBom());
        assertEquals("select 1;\r\n", utf16.getText());
    }

    @Test
    public void aBomStillComesBeforeTheLookOfTheBytes() throws Exception {
        // A file that starts with the BOM of UTF-16LE is UTF-16LE with BOM
        byte[] withBom = TextFileCodec.encode("select 1;", "UTF-16LE", true);
        Decoded decoded = TextFileCodec.decode(withBom, WINDOWS_1252);
        assertEquals("UTF-16LE", decoded.getEncoding());
        assertTrue(decoded.hasBom());
        assertEquals("select 1;", decoded.getText());
        // And the BOM of UTF-32LE, which starts as the one of UTF-16LE, is
        // not taken for the text of a UTF-16LE file
        Decoded utf32 = TextFileCodec.decode(bytes(0xFF, 0xFE, 0, 0, 'a', 0, 0, 0), WINDOWS_1252);
        assertEquals("UTF-32LE", utf32.getEncoding());
        assertTrue(utf32.hasBom());
    }

    @Test
    public void aFileThatIsReadAgainAndHasBecomeUtf16LeIsRecognized() throws Exception {
        byte[] file = utf16Le("select 1;\r\n");
        // Whatever encoding the document had: the file now looks like UTF-16LE
        for (String had : new String[] { "UTF-8", "windows-1252", "ISO-8859-1", "UTF-16LE", "UTF-16BE", "US-ASCII" }) {
            Decoded decoded = TextFileCodec.decodeAgain(file, had);
            assertEquals("UTF-16LE", decoded.getEncoding(), had);
            assertFalse(decoded.hasBom(), had);
            assertEquals("select 1;\r\n", decoded.getText(), had);
        }
        // And it is so also with letters that are not ASCII, which made the
        // file invalid UTF-8
        byte[] accented = utf16Le("caff\u00e8\r\n");
        assertEquals("caff\u00e8\r\n", TextFileCodec.decodeAgain(accented, "UTF-8").getText());
        assertEquals("UTF-16LE", TextFileCodec.decodeAgain(accented, "UTF-8").getEncoding());
        // A file that is not like that keeps the encoding it had
        Decoded kept = TextFileCodec.decodeAgain(bytes('a', 0xE8, 0x80), "windows-1252");
        assertEquals("windows-1252", kept.getEncoding());
        Decoded utf8 = TextFileCodec.decodeAgain("select 1;".getBytes(StandardCharsets.US_ASCII), "UTF-8");
        assertEquals("UTF-8", utf8.getEncoding());
        // A UTF-16LE file that keeps looking like one is the same
        Decoded same = TextFileCodec.decodeAgain(file, "UTF-16LE");
        assertEquals("UTF-16LE", same.getEncoding());
        assertFalse(same.hasBom());
    }

    @Test
    public void encodingsToChooseFrom() {
        List<String> names = TextFileCodec.getEncodings();
        assertTrue(names.contains("UTF-8"));
        assertTrue(names.contains("ISO-8859-1"));
        assertTrue(names.contains("windows-1252"));
        for (int i = 1; i < names.size(); i++) {
            assertTrue(names.get(i - 1).compareToIgnoreCase(names.get(i)) <= 0, names.get(i));
        }
        for (String name : names) {
            assertTrue(Charset.forName(name).canEncode(), name);
        }
        assertTrue(Charset.isSupported(TextFileCodec.getDefaultEncoding()));
    }

    @Test
    public void onWindowsTheSystemEncodingIsTheAnsiCodePage() {
        Charset utf8 = StandardCharsets.UTF_8;
        // The default encoding of Java does not matter: with -Dfile.encoding=UTF-8
        // (or from Java 18 on) it is UTF-8, the code page is what is asked for
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 10", "Cp1252", null, utf8));
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 11", "Cp1252", "Cp1252", utf8));
        assertEquals(Charset.forName("windows-1250"),
                TextFileCodec.findSystemCharset("Windows 11", "Cp1250", "Cp1252", utf8));
        assertEquals(Charset.forName("MS932"), TextFileCodec.findSystemCharset("Windows 10", "MS932", null, utf8));
        assertEquals(WINDOWS_1252,
                TextFileCodec.findSystemCharset("Windows Server 2022", "Cp1252", null, StandardCharsets.ISO_8859_1));
    }

    @Test
    public void onWindowsSetToUtf8TheCodePageOfTheLanguageIsUsed() {
        Charset utf8 = StandardCharsets.UTF_8;
        // Java 17 and later tell it as native.encoding
        assertEquals(Charset.forName("windows-1250"),
                TextFileCodec.findSystemCharset("Windows 11", "UTF-8", "Cp1250", utf8));
        // Java 11 does not: Windows-1252
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 11", "UTF-8", null, utf8));
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 11", "UTF-8", "UTF-8", utf8));
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 11", "UTF-8", "UTF-16LE", utf8));
    }

    @Test
    public void onWindowsAnUnknownCodePageIsSkipped() {
        Charset utf8 = StandardCharsets.UTF_8;
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 10", null, null, utf8));
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 10", "", "", utf8));
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 10", "NoSuchCodePage", null, utf8));
        assertEquals(WINDOWS_1252, TextFileCodec.findSystemCharset("Windows 10", "not a name!", "?", utf8));
        assertEquals(Charset.forName("windows-1251"),
                TextFileCodec.findSystemCharset("Windows 10", "NoSuchCodePage", "Cp1251", utf8));
    }

    @Test
    public void elsewhereTheSystemEncodingIsTheDefaultOfJava() {
        // What Windows would say is not looked at
        for (String os : new String[] { "Linux", "Mac OS X", "FreeBSD", "SunOS", "" }) {
            assertEquals(StandardCharsets.UTF_8,
                    TextFileCodec.findSystemCharset(os, "Cp1252", "Cp1252", StandardCharsets.UTF_8), os);
            assertEquals(StandardCharsets.ISO_8859_1,
                    TextFileCodec.findSystemCharset(os, "Cp1252", "Cp1252", StandardCharsets.ISO_8859_1), os);
        }
        assertEquals(StandardCharsets.UTF_8,
                TextFileCodec.findSystemCharset(null, "Cp1252", "Cp1252", StandardCharsets.UTF_8));
    }

    @Test
    public void aWindows1252FileIsReadAsSuchEvenIfJavaDefaultsToUtf8() {
        // Euro sign, curly quotes and en dash: the bytes 0x80 to 0x9F, which
        // ISO-8859-1 reads as control characters
        byte[] file = bytes('a', ' ', 0x80, ' ', 0x93, 'b', 0x94, ' ', 0x96, ' ', 0xE8);
        Charset system = TextFileCodec.findSystemCharset("Windows 10", "Cp1252", null, StandardCharsets.UTF_8);
        Decoded decoded = TextFileCodec.decode(file, system);
        assertEquals("windows-1252", decoded.getEncoding());
        assertEquals("a \u20ac \u201cb\u201d \u2013 \u00e8", decoded.getText());

        Decoded before = TextFileCodec.decode(file, StandardCharsets.UTF_8);
        assertEquals("ISO-8859-1", before.getEncoding());
        assertEquals("a \u0080 \u0093b\u0094 \u0096 \u00e8", before.getText());
    }

    @Test
    public void theSystemEncodingOfThisJavaIsTheOneThatIsGuessed() {
        Charset system = TextFileCodec.findSystemCharset(System.getProperty("os.name"),
                System.getProperty("sun.jnu.encoding"), System.getProperty("native.encoding"), Charset.defaultCharset());
        assertEquals(system.name(), TextFileCodec.getDefaultEncoding());
        byte[] file = bytes('a', 0xE8, 0x80);
        Decoded guessed = TextFileCodec.decode(file);
        Decoded expected = TextFileCodec.decode(file, system);
        assertEquals(expected.getEncoding(), guessed.getEncoding());
        assertEquals(expected.getText(), guessed.getText());
    }
}
