package src;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SecretsTest {
    private static final String VALID = validFile();

    @TempDir
    Path folder;

    @Test
    void readsEveryValue() throws IOException {
        Secrets secrets = load(VALID);
        assertEquals("user-a", secrets.myId());
        assertEquals("user-b", secrets.theirId());
        assertEquals(TestSecrets.COLUMN_LABELS, secrets.columnLabels());
        assertEquals(TestSecrets.ROW_LABELS, secrets.rowLabels());
        assertArrayEquals(TestSecrets.matrix(), secrets.matrix());
    }

    @Test
    void acceptsWindowsLineEndings() throws IOException {
        assertArrayEquals(TestSecrets.matrix(), load(VALID.replace("\n", "\r\n")).matrix());
    }

    @Test
    void refusesAMissingFile() {
        assertThrows(IllegalArgumentException.class, () -> Secrets.load(folder.resolve("nothing.txt")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"[my-id]", "[their-id]", "[column-labels]", "[row-labels]", "[matrix]"})
    void refusesAMissingOrRepeatedSection(String name) {
        int start = VALID.indexOf(name);
        int end = VALID.indexOf("\n\n", start) + 2;
        String section = VALID.substring(start, end);
        assertRefused("secrets file is missing " + name, VALID.replace(section, ""));
        assertRefused("secrets file has " + name + " more than once", VALID + section);
    }

    @Test
    void refusesBlankIds() {
        assertRefused("secrets file has no value for [my-id]", VALID.replace("user-a", ""));
        assertRefused("secrets file has no value for [their-id]", VALID.replace("user-b", "  "));
    }

    @Test
    void refusesMatchingIds() {
        assertRefused("[my-id] and [their-id] in the secrets file must be different", VALID.replace("user-b", "user-a"));
    }

    @Test
    void refusesInvalidLabels() {
        String repeated = "AACDEFGHIJKLMNOP";
        String space = "A CDEFGHIJKLMNOP";
        String error = "[column-labels] in the secrets file must be 16 different characters, with no spaces";
        assertRefused(error, VALID.replace(TestSecrets.COLUMN_LABELS, repeated));
        assertRefused(error, VALID.replace(TestSecrets.COLUMN_LABELS, space));
    }

    @Test
    void refusesLinesOfTheWrongLength() {
        String row = new String(TestSecrets.matrix()[0]);
        String error = "secrets file line 16 must be exactly 16 characters, spaces included";
        assertRefused(error, VALID.replace(row, row.substring(1)));
        assertRefused(error, VALID.replace(row, row + "x"));
    }

    @Test
    void refusesUnknownSections() {
        assertRefused("secrets file line 1 is not a section name", "[sender-id]\nuser-a\n" + VALID);
    }

    @Test
    void doesNotPrintItsValues() {
        assertEquals("Secrets[hidden]", TestSecrets.create().toString());
    }

    private Secrets load(String text) throws IOException {
        return Secrets.load(Files.writeString(folder.resolve("secrets.txt"), text));
    }

    private void assertRefused(String message, String text) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, () -> load(text)).getMessage());
    }

    private static String validFile() {
        StringBuilder text = new StringBuilder("# A comment\n\n[my-id]\nuser-a\n\n[their-id]\nuser-b\n\n"
                + "[column-labels]\n" + TestSecrets.COLUMN_LABELS + "\n\n[row-labels]\n" + TestSecrets.ROW_LABELS + "\n\n[matrix]\n");
        for (char[] row : TestSecrets.matrix()) text.append(row).append('\n');
        return text.append('\n').toString();
    }
}
