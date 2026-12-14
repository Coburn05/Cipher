package src;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Shuffles the matrix positions, and reshuffles them after every character of a message.
// The same passphrase and header letters always give the same series of shuffles,
// so the decoder can follow along with the encoder.
public class MatrixShuffle {
    private static final int SIZE = 16;
    private static final int CELLS = SIZE * SIZE;
    private static final int ITERATIONS = 600_000; // Deliberately slow, to make guessing passphrases harder

    private final int[] shuffled = new int[CELLS]; // position -> shuffled position
    private final int[] original = new int[CELLS]; // shuffled position -> position

    private final byte[] key;
    private final MessageDigest sha;
    private long counter = 0; // Never reset, so every shuffle in a message is different

    // With an empty passphrase the matrix still changes, but anyone with the header can follow it
    public MatrixShuffle(String passphrase, Header header) {
        try {
            PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(),
                    header.letters().getBytes(StandardCharsets.UTF_8), ITERATIONS, 256);
            key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            sha = MessageDigest.getInstance("SHA-256");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("could not set up the matrix shuffle", e);
        }
        for (int i = 0; i < CELLS; i++) shuffled[i] = i;
        next();
    }

    // Reshuffles the whole matrix. Call once after each character
    public void next() {
        // Fisher-Yates shuffle
        for (int i = CELLS - 1; i > 0; i--) {
            int j = randomIndex(i + 1);
            int temp = shuffled[i];
            shuffled[i] = shuffled[j];
            shuffled[j] = temp;
        }
        for (int i = 0; i < CELLS; i++) original[shuffled[i]] = i;
    }

    public int[] apply(int row, int col) {
        int index = shuffled[row * SIZE + col];
        return new int[]{index / SIZE, index % SIZE};
    }

    public int[] undo(int row, int col) {
        int index = original[row * SIZE + col];
        return new int[]{index / SIZE, index % SIZE};
    }

    // Repeatable "random" number from 0 to bound - 1, taken from SHA-256(key + counter)
    private int randomIndex(int bound) {
        sha.update(key);
        byte[] hash = sha.digest(ByteBuffer.allocate(Long.BYTES).putLong(counter++).array());
        return (int) Long.remainderUnsigned(ByteBuffer.wrap(hash).getLong(), bound);
    }
}
