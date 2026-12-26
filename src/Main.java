package src;

import java.nio.file.Path;
import java.util.NoSuchElementException;
import java.util.Scanner;

public class Main {
    private static final String SETUP_HELP = "https://github.com/Coburn05/Cipher#setup";
    private static final Scanner in = new Scanner(System.in);

    public static void main(String[] args) {
        try {
            Secrets secrets = loadSecrets(args);
            String choice = ask("(e)ncrypt or (d)ecrypt? ").trim().toLowerCase();
            if (choice.startsWith("e")) {
                encrypt(secrets);
            } else if (choice.startsWith("d")) {
                decrypt(secrets);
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

    private static Secrets loadSecrets(String[] args) {
        try {
            if (args.length != 1)
                throw new IllegalArgumentException("""
                        a secrets file is required. Start the program with one of:
                          ./run.sh secrets.txt
                          java -jar cipher.jar secrets.txt""");
            return Secrets.load(Path.of(args[0]));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(e.getMessage() + "\nHow to write a secrets file: " + SETUP_HELP);
        }
    }

    private static void encrypt(Secrets secrets) {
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
        String passphrase = askPassphrase();

        while (true) {
            String message = ask("Message: ");
            String encrypted;
            try {
                encrypted = Encoder.encodeMsg(message, header, passphrase, secrets, secrets.myId(), secrets.theirId());
            } catch (IllegalArgumentException e) {
                System.out.println("  " + e.getMessage());
                continue;
            }
            // Never hand out a message that can't be read back
            if (!Decoder.decode(encrypted, passphrase, secrets, secrets.myId(), secrets.theirId()).equals(message))
                throw new IllegalStateException("the encrypted message could not be decrypted");
            printHeader(encrypted);
            System.out.println("Encrypted: " + encrypted);
            return;
        }
    }

    private static void decrypt(Secrets secrets) {
        String encrypted = ask("Encrypted message (include the header): ").trim();
        String passphrase = askPassphrase();
        // The other person sent it, so the IDs are the opposite way round to encrypting
        String decrypted = Decoder.decode(encrypted, passphrase, secrets, secrets.theirId(), secrets.myId());
        printHeader(encrypted);
        System.out.println("Decrypted: " + decrypted);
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

    private static String askPassphrase() {
        String passphrase = ask("Passphrase: ").trim();
        while (passphrase.isEmpty()) {
            System.out.println("  A passphrase is required.");
            passphrase = ask("Passphrase: ").trim();
        }
        return passphrase;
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
