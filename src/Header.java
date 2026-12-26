package src;

import java.security.SecureRandom;

// Layout: 3 digits rotation + LETTER_COUNT random letters + 3 digits shift, e.g. "090QXJTKMZPLRAWCYHD037"
public record Header(int rotation, String letters, int shift) {
    private static final int SIZE = MatrixManager.SIZE;
    private static final int CELLS = MatrixManager.CELLS;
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
        return shift >= 0 && shift < CELLS;
    }

    public static Header parse(String text) {
        String number = "\\d{" + NUMBER_LENGTH + "}";
        if (!text.matches("(?s)" + number + "[A-Z]{" + LETTER_COUNT + "}" + number + ".*"))
            throw new IllegalArgumentException("message does not start with a valid header");
        int rotation = Integer.parseInt(text.substring(0, NUMBER_LENGTH));
        String letters = text.substring(NUMBER_LENGTH, LETTERS_END);
        int shift = Integer.parseInt(text.substring(LETTERS_END, LENGTH));
        return new Header(rotation, letters, shift);
    }

    private static String randomLetters() {
        SecureRandom random = new SecureRandom();
        StringBuilder letters = new StringBuilder();
        for (int i = 0; i < LETTER_COUNT; i++) letters.append((char) ('A' + random.nextInt(26)));
        return letters.toString();
    }

    public String format() {
        String number = "%0" + NUMBER_LENGTH + "d";
        return String.format(number + "%s" + number, rotation, letters, shift);
    }

    // Matrix position -> position after rotating clockwise, then shifting
    public int apply(int position) {
        for (int i = 0; i < rotation / 90; i++) {
            int row = position / SIZE;
            int col = position % SIZE;
            position = col * SIZE + (SIZE - 1 - row);
        }
        return (position + shift) % CELLS;
    }

    // Reverse of apply: un-shift, then un-rotate
    public int undo(int position) {
        position = Math.floorMod(position - shift, CELLS);
        for (int i = 0; i < rotation / 90; i++) {
            int row = position / SIZE;
            int col = position % SIZE;
            position = (SIZE - 1 - col) * SIZE + row;
        }
        return position;
    }
}
