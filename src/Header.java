package src;

import java.security.SecureRandom;

// Layout: 3 digits rotation + LETTER_COUNT random letters + 3 digits shift, e.g. "090QXJTKMZPLRAWCYHD037"
public record Header(int rotation, String letters, int shift) {
    private static final int SIZE = 16;
    private static final int NUMBER_LENGTH = 3; // Digits in the rotation, and in the shift
    // How many random letters to use. Changing this makes existing messages unreadable
    private static final int LETTER_COUNT = 16;
    private static final int LETTERS_END = NUMBER_LENGTH + LETTER_COUNT;
    public static final int LENGTH = LETTERS_END + NUMBER_LENGTH;
    public static final String REQUIREMENTS = """
            Header requirements:
              Rotation: 0, 90, 180 or 270
              Shift:    a whole number from 0 to 255
              (%d random letters are added between them for you)""".formatted(LETTER_COUNT);

    // Creates a header with new random letters
    public Header(int rotation, int shift) {
        this(rotation, randomLetters(), shift);
    }

    public Header {
        if (!isValidRotation(rotation))
            throw new IllegalArgumentException("rotation must be 0, 90, 180 or 270");
        if (!isValidShift(shift))
            throw new IllegalArgumentException("shift must be 0-255");
    }

    public static boolean isValidRotation(int rotation) {
        return rotation == 0 || rotation == 90 || rotation == 180 || rotation == 270;
    }

    public static boolean isValidShift(int shift) {
        return shift >= 0 && shift < SIZE * SIZE;
    }

    public static Header parse(String text) {
        if (!text.matches("(?s)\\d{" + NUMBER_LENGTH + "}[A-Z]{" + LETTER_COUNT + "}\\d{" + NUMBER_LENGTH + "}.*"))
            throw new IllegalArgumentException("message does not start with a valid header");
        return new Header(Integer.parseInt(text.substring(0, NUMBER_LENGTH)), text.substring(NUMBER_LENGTH, LETTERS_END),
                          Integer.parseInt(text.substring(LETTERS_END, LENGTH)));
    }

    private static String randomLetters() {
        SecureRandom random = new SecureRandom();
        StringBuilder filler = new StringBuilder();
        for (int i = 0; i < LETTER_COUNT; i++) filler.append((char) ('A' + random.nextInt(26)));
        return filler.toString();
    }

    public String format() {
        return String.format("%0" + NUMBER_LENGTH + "d%s%0" + NUMBER_LENGTH + "d", rotation, letters, shift);
    }

    // original matrix position -> position after rotating, then shifting
    public int[] apply(int row, int col) {
        for (int i = 0; i < rotation / 90; i++) {
            int oldRow = row;
            row = col;
            col = SIZE - 1 - oldRow;
        }
        int index = (row * SIZE + col + shift) % (SIZE * SIZE);
        return new int[]{index / SIZE, index % SIZE};
    }

    // reverse of apply: un-shift, then un-rotate
    public int[] undo(int row, int col) {
        int index = Math.floorMod(row * SIZE + col - shift, SIZE * SIZE);
        row = index / SIZE;
        col = index % SIZE;
        for (int i = 0; i < rotation / 90; i++) {
            int oldRow = row;
            row = SIZE - 1 - col;
            col = oldRow;
        }
        return new int[]{row, col};
    }
}
