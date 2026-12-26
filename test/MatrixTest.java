package src;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

// Tests for MatrixManager and MatrixShuffle
class MatrixTest {
    private final MatrixManager matrix = new MatrixManager(TestSecrets.create());

    @Test
    void findsEveryPlaceOfALetter() {
        // The test matrix repeats its 92 characters, and starts with a space
        assertEquals(List.of(0, 92, 184), matrix.positionsOf(' '));
        assertEquals(List.of(), matrix.positionsOf('~'));
    }

    @Test
    void pairIsColumnLabelThenRowLabel() {
        assertEquals("Aa", matrix.pairAt(0));
        assertEquals("Pa", matrix.pairAt(15));
        assertEquals("Ab", matrix.pairAt(16));
    }

    @Test
    void positionOfPairReversesPairAt() {
        for (int position = 0; position < 256; position++)
            assertEquals(position, matrix.positionOfPair(matrix.pairAt(position)));
    }

    @Test
    void refusesUnknownPairs() {
        assertThrows(IllegalArgumentException.class, () -> matrix.positionOfPair("aA"));
    }

    @Test
    void shuffleMovesEveryPositionSomewhereDifferentAndBack() {
        MatrixShuffle shuffle = new MatrixShuffle(new byte[32]);
        for (int round = 0; round < 10; round++) {
            Set<Integer> used = new HashSet<>();
            for (int position = 0; position < 256; position++) {
                int moved = shuffle.apply(position);
                assertTrue(used.add(moved), "two positions moved to " + moved);
                assertEquals(position, shuffle.undo(moved));
            }
            shuffle.next();
        }
    }

    @Test
    void sameKeyGivesTheSameShuffles() {
        MatrixShuffle first = new MatrixShuffle(new byte[32]);
        MatrixShuffle second = new MatrixShuffle(new byte[32]);
        for (int round = 0; round < 10; round++) {
            assertArrayEquals(arrangement(first), arrangement(second));
            first.next();
            second.next();
        }
    }

    @Test
    void nextAndADifferentKeyBothChangeTheShuffle() {
        MatrixShuffle shuffle = new MatrixShuffle(new byte[32]);
        int[] before = arrangement(shuffle);
        shuffle.next();
        assertFalse(java.util.Arrays.equals(before, arrangement(shuffle)));

        byte[] otherKey = new byte[32];
        otherKey[31] = 1;
        assertFalse(java.util.Arrays.equals(before, arrangement(new MatrixShuffle(otherKey))));
    }

    private static int[] arrangement(MatrixShuffle shuffle) {
        int[] positions = new int[256];
        for (int i = 0; i < 256; i++) positions[i] = shuffle.apply(i);
        return positions;
    }
}
