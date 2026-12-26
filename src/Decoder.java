package src;

// Turns an encrypted message back into plain text, by undoing the steps in Encoder in reverse
public class Decoder {

    public static String decode(String encoded, String passphrase, Secrets secrets,
                                String senderId, String receiverId) {
        Header header = Header.parse(encoded);
        int tagStart = encoded.length() - MessageTag.LENGTH;
        if (tagStart < Header.LENGTH || (tagStart - Header.LENGTH) % 2 != 0)
            throw new IllegalArgumentException("encrypted message is incomplete");
        String untagged = encoded.substring(0, tagStart);
        String tag = encoded.substring(tagStart);

        // Check the tag before decrypting anything, so a changed message is never shown
        MessageKeys keys = new MessageKeys(passphrase, header);
        if (!MessageTag.matches(tag, keys.tagKey(), senderId, receiverId, untagged))
            throw new IllegalArgumentException("wrong passphrase or IDs, or the message was changed");

        MatrixManager matrix = new MatrixManager(secrets);
        MatrixShuffle shuffle = new MatrixShuffle(keys.shuffleKey());
        StringBuilder message = new StringBuilder();
        for (int i = Header.LENGTH; i < tagStart; i += 2) {
            int position = matrix.positionOfPair(untagged.substring(i, i + 2));
            position = shuffle.undo(position);
            position = header.undo(position);
            message.append(matrix.letterAt(position));
            shuffle.next();
        }
        return message.toString();
    }
}
