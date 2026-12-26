package src;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

// Turns the passphrase and the header's random letters into the keys for one message.
// Each key has only one job, so nothing learned from one helps with the other.
public class MessageKeys {
    private static final int ITERATIONS = 600_000; // Deliberately slow, to make guessing passphrases harder

    private final byte[] shuffleKey; // For MatrixShuffle
    private final byte[] tagKey; // For the tag that detects changed messages

    public MessageKeys(String passphrase, Header header) {
        if (passphrase.isBlank()) throw new IllegalArgumentException("a passphrase is required");
        try {
            PBEKeySpec spec = new PBEKeySpec(passphrase.toCharArray(),
                    header.letters().getBytes(StandardCharsets.UTF_8), ITERATIONS, 256);
            byte[] masterKey = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            shuffleKey = derive(masterKey, "shuffle");
            tagKey = derive(masterKey, "tag");
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("could not create the message keys", e);
        }
    }

    // Different purposes give unrelated keys from the same master key
    private static byte[] derive(byte[] masterKey, String purpose) throws GeneralSecurityException {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(masterKey, "HmacSHA256"));
        return mac.doFinal(purpose.getBytes(StandardCharsets.UTF_8));
    }

    public byte[] shuffleKey() {
        return shuffleKey.clone();
    }

    public byte[] tagKey() {
        return tagKey.clone();
    }
}
