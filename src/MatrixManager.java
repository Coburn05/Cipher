package src;
import java.nio.charset.CharsetEncoder;
import java.util.*;

public class MatrixManager {
    // DOES NOT HANDLE RANDOMIZATION
    // ONLY DOES LETTER TO CHARACTER CONVERSION
    // This class manages the transformation of letters to character pairs using the matrix from the user's secrets

    // The matrices are supplied when the program starts, see Secrets
    //  - One matrix holds the English letters
    //  - Another matrix holds corresponding encoded characters
    //  - The same index in both matrices refers to the same encoded pair

    // The matrix that holds the letters to be encoded
    private final char[][] matrixRef;

    // The labels that make up the character pairs for the letters in the `matrixRef`
    private final String columnLabels;
    private final String rowLabels;

    public MatrixManager(Secrets secrets) {
        matrixRef = secrets.matrix();
        columnLabels = secrets.columnLabels();
        rowLabels = secrets.rowLabels();
    }

    private void count() {
        HashMap<Character, Integer> countSet = new HashMap<>();

        for(char[] arr: matrixRef) {
            for(char letr: arr) {
                countSet.put(letr, countSet.getOrDefault(letr, 0) + 1);
            }
        }

        for(Map.Entry<Character, Integer> entry: countSet.entrySet()) {
            System.out.println("char " + entry.getKey() + " | val " + entry.getValue());
        }
    }

    //public static void main(String[] args) {
    //   count();
    //}

    private int[] getLocChar(char letter, int randNum) {
        int[] start = getStart(letter, randNum); // Get the starting point based on variation

        for(int col = start[0]; col < matrixRef.length; col++) {
            for (int row = start[1]; row < matrixRef[col].length; row++) {
                if (letter == matrixRef[row][col])
                    return new int[]{row, col}; // Return location if found
            }
        }
        System.out.println("Could not find char...");
        return new int[]{-1, -1}; // Return an invalid location if character not found
    }

    // Method to get the character pair (from the labels) for a given letter and its variation
    public String getCharPair(char letter, int randNum, Header header, MatrixShuffle shuffle) {
        int[] loc = getLocChar(letter, randNum);
        if (loc[0] == -1) throw new IllegalArgumentException("Unsupported character: " + letter);
        loc = header.apply(loc[0], loc[1]);
        loc = shuffle.apply(loc[0], loc[1]);
        // loc[row, col]
        return "" + columnLabels.charAt(loc[1]) + rowLabels.charAt(loc[0]); // Return the character pair
    }

    // Returns the number of ways a letter can be encoded, counted from the matrix itself
    // (0 if the letter is not in the matrix)
    public int getNumWays(char letter) {
        int ways = 0;
        for(char[] row: matrixRef) {
            for(char current: row) {
                if (current == letter) ways++;
            }
        }
        return ways;
    }

    // Method to get the starting location of the letter based on variation number
    // looks soooooo good :)
    private int[] getStart(char letter, int variation) {
        int numSeen = 0;
        for(int row = 0; row < matrixRef.length; row++) {
            for (int col = 0; col < matrixRef[row].length; col++) {
                //System.out.println(matrixRef[row][col] + " Looking for: " +  letter);
                if (letter == matrixRef[row][col]) {
                    numSeen++;
                    if (numSeen == variation) {
                        //System.out.println("return: " + row + " " + col);
                        return new int[]{col, row}; // Return when the correct variation is found
                    }
                }
            }
        }
        return new int[]{0, 0}; // Return default location if not found
    }

    // Method to get a letter from the encoded character pair
    public char getLetterFromPair(String pair, Header header, MatrixShuffle shuffle) {
        int col = columnLabels.indexOf(pair.charAt(0)); // The first part of the pair is the column
        int row = rowLabels.indexOf(pair.charAt(1)); // The second part is the row

        if (row == -1 || col == -1)
            throw new IllegalArgumentException("Invalid character pair: " + pair);
        int[] loc = shuffle.undo(row, col);
        loc = header.undo(loc[0], loc[1]);
        return matrixRef[loc[0]][loc[1]]; // Return the corresponding letter from matrixRef
    }
}