package src;
import java.util.ArrayList;
import java.util.List;

public class Decoder {
    // This class is responsible for decoding an encoded message
    // The decoding involves converting character pairs back into letters

    public static String decode(String encoded, String passphrase, Secrets secrets) {
        // Takes the encoded string and decodes it to the original message
        Header header = Header.parse(encoded); // Validates the header before it is cut off
        if ((encoded.length() - Header.LENGTH) % 2 != 0)
            throw new IllegalArgumentException("encrypted message is incomplete");
        MessageKeys keys = new MessageKeys(passphrase, header);
        List<String> pairList = getPair(encoded.substring(Header.LENGTH), new MatrixManager(secrets), header, new MatrixShuffle(keys.shuffleKey())); // Extract character pairs from encoded message
        return decodeMsg(pairList).toString(); // Return the decoded message
    }

    private static List<String> getPair(String encoded, MatrixManager matrix, Header header, MatrixShuffle shuffle) {
        // This method splits the encoded string into character pairs and decodes each pair using the MatrixManager

        ArrayList<String> pairList = new ArrayList<>();
        for(int first = 0; first < encoded.length() - 1; first += 2) {
            int second = first + 1;

            // Decoding each pair and adding the result to pairList
            pairList.add(
                    String.valueOf(
                            matrix.getLetterFromPair(
                                    encoded.substring(first, second + 1), header, shuffle // Extract 2-character substring
                            )
                    )
            );
            shuffle.next(); // Change the matrix the same way the encoder did
        }
        return pairList; // Returns list of decoded letters
    }

    private static String decodeMsg(List<String> list) {
        // This method combines the list of decoded letters back into a full message
        //ArrayList<Integer[]> locationList = new ArrayList<>();
        String msg = "";
        for(String str: list) {
            msg += str; // Concatenates each decoded letter to form the final message
        }

        return msg; // Returns the decoded message
    }
}
