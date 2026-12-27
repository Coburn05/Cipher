package src;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The user's matrix of characters, and the labels on its columns and rows.
// A place in the matrix is a position from 0 to 255, counted along each row from the top left.
public class MatrixManager {
    public static final int SIZE = 16; // Rows, and columns
    public static final int CELLS = SIZE * SIZE;

    private final char[][] letters;
    private final String columnLabels;
    private final String rowLabels;
    private final Map<Character, List<Integer>> positions = new HashMap<>(); // Letter -> everywhere it appears

    public MatrixManager(Secrets secrets) {
        letters = secrets.matrix();
        columnLabels = secrets.columnLabels();
        rowLabels = secrets.rowLabels();
        for (int position = 0; position < CELLS; position++)
            positions.computeIfAbsent(letterAt(position), letter -> new ArrayList<>()).add(position);
    }

    // Every position that holds the letter. Empty if the letter isn't in the matrix
    public List<Integer> positionsOf(char letter) {
        return positions.getOrDefault(letter, List.of());
    }

    public char letterAt(int position) {
        return letters[position / SIZE][position % SIZE];
    }

    // A pair is the column label, then the row label
    public String pairAt(int position) {
        return "" + columnLabels.charAt(position % SIZE) + rowLabels.charAt(position / SIZE);
    }

    public int positionOfPair(String pair) {
        int col = columnLabels.indexOf(pair.charAt(0));
        int row = rowLabels.indexOf(pair.charAt(1));
        if (row == -1 || col == -1)
            throw new IllegalArgumentException("Invalid character pair: " + pair);
        return row * SIZE + col;
    }
}
