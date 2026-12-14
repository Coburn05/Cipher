package src;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Shuffles the matrix positions using a passphrase.
// The same passphrase and header letters always give the same shuffle, so it can be undone.
public class MatrixShuffle {
    private static final int SIZE = 16;
    private static final int CELLS = SIZE * SIZE;
    private static final int ITERATIONS = 600_000; // Deliberately slow, to make guessing passphrases harder

    private final int[] shuffled = new int[CELLS]; // position -> shuffled position
    private final int[] original = new int[CELLS]; // shuffled position -> position

    // An empty passphrase leaves the matrix in its normal order
    public MatrixShuffle(String passphrase, Header header) {
        for (int i = 0; i < CELLS; i++) shuffled[i] = i;
        if (!passphrase.isEmpty()) shuffle(passphrase, header.letters());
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

    private void shuffle(String passphrase, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(),
                    salt.getBytes(StandardCharsets.UTF_8), ITERATIONS, 256);
            byte[] key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();

            // Fisher-Yates shuffle, with each swap chosen by SHA-256(key + i)
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            for (int i = CELLS - 1; i > 0; i--) {
                sha.update(key);
                byte[] hash = sha.digest(ByteBuffer.allocate(4).putInt(i).array());
                int j = (int) Long.remainderUnsigned(ByteBuffer.wrap(hash).getLong(), i + 1);
                int temp = shuffled[i];
                shuffled[i] = shuffled[j];
                shuffled[j] = temp;
            }
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("could not shuffle the matrix", e);
        }
    }
}
