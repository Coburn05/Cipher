package src;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Arrays;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

// The tag at the end of every encrypted message. It only matches if the key, the sender, the receiver
// and every character before the tag are the same as when the message was encrypted.
public class MessageTag {
    private static final int BYTES = 16;
    public static final int LENGTH = BYTES * 2; // Each byte is written as 2 characters

    // untagged is the header followed by the encrypted pairs
    public static String create(byte[] tagKey, String senderId, String receiverId, String untagged) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(tagKey, "HmacSHA256"));
            addId(mac, senderId);
            addId(mac, receiverId);
            mac.update(untagged.getBytes(StandardCharsets.UTF_8));
            return HashManager.bytesToHex(Arrays.copyOf(mac.doFinal(), BYTES));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("could not create the message tag", e);
        }
    }

    public static boolean matches(String tag, byte[] tagKey, String senderId, String receiverId, String untagged) {
        String expected = create(tagKey, senderId, receiverId, untagged);
        // isEqual doesn't reveal through its timing how much of a wrong tag was right
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), tag.getBytes(StandardCharsets.UTF_8));
    }

    // The length goes first, so the IDs "ab" and "c" can't be confused with "a" and "bc"
    private static void addId(Mac mac, String id) {
        byte[] bytes = id.getBytes(StandardCharsets.UTF_8);
        mac.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        mac.update(bytes);
    }
}
