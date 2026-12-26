package src;

// Made-up secrets shared by the tests. Never put real ones here.
class TestSecrets {
    static final String COLUMN_LABELS = "ABCDEFGHIJKLMNOP";
    static final String ROW_LABELS = "abcdefghijklmnop";
    // Every printable English character except " ` and ~, which stay out to test unsupported characters
    static final String SUPPORTED = supported();

    static Secrets create() {
        return new Secrets("user-a", "user-b", matrix(), COLUMN_LABELS, ROW_LABELS);
    }

    // The supported characters, repeated until the matrix is full
    static char[][] matrix() {
        char[][] matrix = new char[16][16];
        for (int i = 0; i < 256; i++) matrix[i / 16][i % 16] = SUPPORTED.charAt(i % SUPPORTED.length());
        return matrix;
    }

    private static String supported() {
        StringBuilder text = new StringBuilder();
        for (char c = ' '; c <= '}'; c++) {
            if (c != '"' && c != '`') text.append(c);
        }
        return text.toString();
    }
}
