package src;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

// Tests for Encoder, Decoder, MessageKeys and MessageTag
class MessageTest {
    private static final Secrets SECRETS = TestSecrets.create();
    private static final Header HEADER = new Header(90, "QXJTKMZPLRAWCYHD", 37);
    private static final String PASSPHRASE = "blue tiger";
    private static final String TEXT = "Meet at 9, usual place!";
    // TEXT from alice to bob, using HEADER and PASSPHRASE. If this stops decrypting, so do users' existing messages
    private static final String ENCRYPTED = "090QXJTKMZPLRAWCYHD037"
            + "AnGkGjJjNnAlNbFgFaInOePpInPbBkIdPgOgJgCmEiPmDd" + "b4fc6f0ab4a5cc82e261ee761b50d240";
    private static final int TAG_START = ENCRYPTED.length() - MessageTag.LENGTH;

    // --- Encrypting and decrypting ---

    @ParameterizedTest
    @CsvSource({"0, 0", "0, 255", "90, 37", "180, 1", "270, 154"})
    void decryptsWhatWasEncrypted(int rotation, int shift) {
        String encrypted = encrypt(TestSecrets.SUPPORTED, new Header(rotation, shift));
        assertEquals(TestSecrets.SUPPORTED, decrypt(encrypted));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", "  spaces at both ends  "})
    void keepsEmptyMessagesAndSpaces(String text) {
        assertEquals(text, decrypt(encrypt(text, HEADER)));
    }

    @Test
    void decryptsAnExistingMessage() {
        assertEquals(TEXT, decrypt(ENCRYPTED));
    }

    @Test
    void lengthIsHeaderPlusPairsPlusTag() {
        assertEquals(22 + 2 * TEXT.length() + 32, encrypt(TEXT, HEADER).length());
    }

    @Test
    void theSameLetterKeepsChanging() {
        String encrypted = encrypt("e".repeat(100), HEADER);
        Set<String> pairs = new HashSet<>();
        for (int i = Header.LENGTH; i < encrypted.length() - MessageTag.LENGTH; i += 2)
            pairs.add(encrypted.substring(i, i + 2));
        // Without reshuffling there would be at most 3, the number of times e is in the test matrix
        assertTrue(pairs.size() > 20, "only " + pairs.size() + " different pairs");
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"", "`", "~", "\n", "é"})
    void refusesUnsupportedCharacters(String text) {
        Exception e = assertThrows(IllegalArgumentException.class, () -> encrypt(text, HEADER));
        assertEquals("Unsupported character: " + text, e.getMessage());
    }

    // --- Changed messages ---

    @Test
    void refusesChangesToEachPartOfTheMessage() {
        String pairs = ENCRYPTED.substring(Header.LENGTH, TAG_START);
        String tag = ENCRYPTED.substring(TAG_START);
        assertChangeDetected("180QXJTKMZPLRAWCYHD037" + pairs + tag); // Rotation
        assertChangeDetected("090AXJTKMZPLRAWCYHD037" + pairs + tag); // Letters
        assertChangeDetected("090QXJTKMZPLRAWCYHD038" + pairs + tag); // Shift
        assertChangeDetected(HEADER.format() + "Bb" + pairs.substring(2) + tag); // Pair changed
        assertChangeDetected(HEADER.format() + pairs.substring(2) + tag); // Pair removed
        assertChangeDetected(HEADER.format() + pairs.substring(2, 4) + pairs.substring(0, 2) + pairs.substring(4) + tag); // Swapped
        assertChangeDetected(HEADER.format() + pairs + "0" + tag.substring(1)); // Tag
        assertChangeDetected(HEADER.format() + pairs); // Tag removed
    }

    @Test
    void refusesIncompleteMessages() {
        for (String text : new String[]{HEADER.format(), ENCRYPTED.substring(0, ENCRYPTED.length() - 1)}) {
            Exception e = assertThrows(IllegalArgumentException.class, () -> decrypt(text));
            assertEquals("encrypted message is incomplete", e.getMessage());
        }
    }

    @Test
    void refusesTheWrongPassphrase() {
        assertThrows(IllegalArgumentException.class, () -> Decoder.decode(ENCRYPTED, "Blue tiger", SECRETS, "alice", "bob"));
    }

    @ParameterizedTest
    @CsvSource({"bob, alice", "alice, carol", "carol, bob"})
    void refusesTheWrongIds(String sender, String receiver) {
        assertThrows(IllegalArgumentException.class, () -> Decoder.decode(ENCRYPTED, PASSPHRASE, SECRETS, sender, receiver));
    }

    // Checks the tag directly, which skips the slow passphrase step
    @Test
    void tagDetectsAChangeToAnyCharacter() {
        byte[] key = new byte[32];
        String untagged = ENCRYPTED.substring(0, TAG_START);
        String tag = MessageTag.create(key, "alice", "bob", untagged);
        assertTrue(MessageTag.matches(tag, key, "alice", "bob", untagged));
        for (int i = 0; i < untagged.length(); i++)
            assertFalse(MessageTag.matches(tag, key, "alice", "bob", changeAt(untagged, i)), "untagged character " + i);
        for (int i = 0; i < tag.length(); i++)
            assertFalse(MessageTag.matches(changeAt(tag, i), key, "alice", "bob", untagged), "tag character " + i);
    }

    @Test
    void tagKeepsTheIdsSeparate() {
        byte[] key = new byte[32];
        assertNotEquals(MessageTag.create(key, "ab", "c", ""), MessageTag.create(key, "a", "bc", ""));
    }

    // --- Fixed values, worked out separately with Python ---

    @Test
    void keysMatchThePythonValues() {
        MessageKeys keys = new MessageKeys(PASSPHRASE, HEADER);
        assertEquals("1d9b5703d5339f2cc4375458c7701fe8c774e1fd5f1f65ec76729c2bbb0e2fb1", HashManager.bytesToHex(keys.shuffleKey()));
        assertEquals("6ab5d7e961cc7e459fb202df66a53c0954da8a3c3539146e3ba9b14d52f38095", HashManager.bytesToHex(keys.tagKey()));
    }

    @Test
    void tagMatchesThePythonValue() {
        byte[] tagKey = new MessageKeys(PASSPHRASE, HEADER).tagKey();
        assertEquals("ff9a73a563c04705eb6153a3828f5e2c", MessageTag.create(tagKey, "alice", "bob", HEADER.format() + "{]12"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void refusesABlankPassphrase(String passphrase) {
        assertThrows(IllegalArgumentException.class, () -> new MessageKeys(passphrase, HEADER));
    }

    private static String encrypt(String text, Header header) {
        return Encoder.encodeMsg(text, header, PASSPHRASE, SECRETS, "alice", "bob");
    }

    private static String decrypt(String encrypted) {
        return Decoder.decode(encrypted, PASSPHRASE, SECRETS, "alice", "bob");
    }

    private static void assertChangeDetected(String changed) {
        Exception e = assertThrows(IllegalArgumentException.class, () -> decrypt(changed));
        assertEquals("wrong passphrase or IDs, or the message was changed", e.getMessage());
    }

    private static String changeAt(String text, int index) {
        char changed = text.charAt(index) == '0' ? '1' : '0';
        return text.substring(0, index) + changed + text.substring(index + 1);
    }
}
