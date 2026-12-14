package src;

import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    private static final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        try {
            String choice = ask("(e)ncrypt or (d)ecrypt? ").trim().toLowerCase();
            if (choice.startsWith("e")) {
                encrypt();
            } else if (choice.startsWith("d")) {
                String encrypted = ask("Encrypted message (include the header): ").trim();
                String passphrase = ask("Passphrase (blank if none): ").trim();
                String decrypted = Decoder.decode(encrypted, passphrase);
                printHeader(encrypted);
                System.out.println("Decrypted: " + decrypted);
            } else {
                throw new IllegalArgumentException("please enter e or d");
            }
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        } catch (NoSuchElementException e) {
            System.err.println("\nError: no input given");
            System.exit(1);
        }
    }

    private static void encrypt() {
        System.out.println(Header.REQUIREMENTS);
        int rotation = askNumber("Rotation: ");
        while (!Header.isValidRotation(rotation)) {
            System.out.println("  Rotation must be 0, 90, 180 or 270.");
            rotation = askNumber("Rotation: ");
        }
        int shift = askNumber("Shift: ");
        while (!Header.isValidShift(shift)) {
            System.out.println("  Shift must be from 0 to 255.");
            shift = askNumber("Shift: ");
        }
        Header header = new Header(rotation, shift);
        String passphrase = ask("Passphrase to shuffle the matrix (blank for no shuffle): ").trim();

        while (true) {
            String message = ask("Message: ");
            String encrypted;
            try {
                encrypted = Encoder.encodeMsg(message, header, passphrase);
            } catch (IllegalArgumentException e) {
                System.out.println("  " + e.getMessage());
                continue;
            }
            // Never hand out a message that can't be read back
            if (!Decoder.decode(encrypted, passphrase).equals(message))
                throw new IllegalStateException("the encrypted message could not be decrypted");
            printHeader(encrypted);
            System.out.println("Encrypted: " + encrypted);
            return;
        }
    }

    private static void printHeader(String encrypted) {
        Header header = Header.parse(encrypted);
        System.out.println("Header:    " + encrypted.substring(0, Header.LENGTH)
                + " (rotation " + header.rotation() + ", shift " + header.shift() + ")");
    }

    private static String ask(String prompt) {
        System.out.print(prompt);
        return in.nextLine();
    }

    private static int askNumber(String prompt) {
        while (true) {
            String text = ask(prompt).trim();
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("  Please enter a whole number.");
            }
        }
    }
}
