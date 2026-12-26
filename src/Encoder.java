package src;

public class Encoder {
    // This class handles the encoding process, converting a plain text message into an encoded one

    //private String plainText;
    //private final String level1Encryption;

    // public Encoder(String plainText) {
    //   level1Encryption = matrixEncode(plainText);
    //}

    private static String getPairFromMatrix(char letter, MatrixManager matrix, Header header, MatrixShuffle shuffle) {
        // This method finds a randomized "instance" of the letter using the matrix
        // It tells the MatrixManager to provide the number of ways the letter can be represented,
        // and then selects one of the available options at random
        int n = matrix.getNumWays(letter); // Get number of ways to write the letter
        int randNum = (int)(Math.random() * n) + 1; // Pick a random instance from available options

        return matrix.getCharPair(letter, randNum, header, shuffle); // Return the encoded pair for the selected instance
    }

    public static String encodeMsg(String msgPlainText, Header header, String passphrase, Secrets secrets) {
        MatrixManager matrix = new MatrixManager(secrets);
        MessageKeys keys = new MessageKeys(passphrase, header);
        MatrixShuffle shuffle = new MatrixShuffle(keys.shuffleKey());
        // Encodes the entire plain text message by converting each character into an encoded pair
        StringBuilder encodedLvl1 = new StringBuilder();

        for(char letter: msgPlainText.toCharArray()) {
            encodedLvl1.append(getPairFromMatrix(letter, matrix, header, shuffle)); // Convert each letter and append to the result
            shuffle.next(); // Change the matrix before the next letter
        }

        return header.format() + encodedLvl1; // Return the fully encoded message
    }

}
