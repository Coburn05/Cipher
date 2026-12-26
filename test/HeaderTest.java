package src;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HeaderTest {
    private static final String LETTERS = "QXJTKMZPLRAWCYHD";

    @Test
    void formatPadsNumbersWithZeros() {
        assertEquals("090" + LETTERS + "007", new Header(90, LETTERS, 7).format());
    }

    @Test
    void parseReadsBackWhatFormatWrote() {
        Header header = new Header(270, 255);
        assertEquals(header, Header.parse(header.format() + "the rest of the message"));
    }

    @Test
    void newHeadersGetDifferentLetters() {
        assertNotEquals(new Header(0, 0).letters(), new Header(0, 0).letters());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "hello",
            "090QXJTK037",               // Old header with 5 letters
            "090QXJTKMZPLRAWCYHD03",     // Too short
            "090qxjtkmzplrawcyhd037",    // Small letters
            "045QXJTKMZPLRAWCYHD037",    // Rotation not allowed
            "090QXJTKMZPLRAWCYHD256",    // Shift too large
            " 090QXJTKMZPLRAWCYHD037"    // Doesn't start with the header
    })
    void parseRefusesInvalidHeaders(String text) {
        assertThrows(IllegalArgumentException.class, () -> Header.parse(text));
    }

    @ParameterizedTest
    @ValueSource(ints = {-90, 45, 360})
    void refusesInvalidRotations(int rotation) {
        assertThrows(IllegalArgumentException.class, () -> new Header(rotation, 0));
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 256})
    void refusesInvalidShifts(int shift) {
        assertThrows(IllegalArgumentException.class, () -> new Header(0, shift));
    }

    @Test
    void rotatesClockwiseThenShifts() {
        // The top left corner moves to the top right, then along by the shift
        assertEquals(15, new Header(90, 0).apply(0));
        assertEquals(255, new Header(180, 0).apply(0));
        assertEquals(240, new Header(270, 0).apply(0));
        assertEquals(17, new Header(90, 2).apply(0));
        assertEquals(1, new Header(180, 2).apply(0)); // Wraps around
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 90, 180, 270})
    void undoReversesApplyForEveryShiftAndPosition(int rotation) {
        for (int shift = 0; shift < 256; shift++) {
            Header header = new Header(rotation, LETTERS, shift);
            for (int position = 0; position < 256; position++)
                assertEquals(position, header.undo(header.apply(position)));
        }
    }
}
