package src;

import java.util.List;

// Turns a plain text message into an encrypted one: header + one pair per character + tag
public class Encoder {

    public static String encodeMsg(String message, Header header, String passphrase, Secrets secrets,
                                   String senderId, String receiverId) {
        MatrixManager matrix = new MatrixManager(secrets);
        MessageKeys keys = new MessageKeys(passphrase, header);
        MatrixShuffle shuffle = new MatrixShuffle(keys.shuffleKey());

        StringBuilder encoded = new StringBuilder(header.format());
        for (char letter : message.toCharArray()) {
            int position = randomPosition(matrix, letter);
            position = header.apply(position);
            position = shuffle.apply(position);
            encoded.append(matrix.pairAt(position));
            shuffle.next(); // The decoder does the same after each pair, so they stay in step
        }

        String untagged = encoded.toString();
        return untagged + MessageTag.create(keys.tagKey(), senderId, receiverId, untagged);
    }

    // Most letters are in the matrix more than once, so pick one of their places
    private static int randomPosition(MatrixManager matrix, char letter) {
        List<Integer> positions = matrix.positionsOf(letter);
        if (positions.isEmpty())
            throw new IllegalArgumentException("Unsupported character: " + letter);
        return positions.get((int) (Math.random() * positions.size()));
    }
}
