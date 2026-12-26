# Cipher

A command-line program, written in plain Java, that encrypts and decrypts text messages between
two people. Each character becomes a pair of characters looked up in a secret 16x16 matrix. The matrix
is reshuffled after every character, so the same letter keeps changing, and a tag at the end of each
message shows whether anyone has changed it.

> **I made this for fun.** It isn't a serious cryptography tool. I know there are well-tested methods, such as
> AES-GCM, that are proven to work, and you should use one of those to protect anything important.
> I just enjoyed the idea of designing my own cipher and wanted to build it.

## Setup

You need Java 16 or newer. Then either:

- download `cipher.jar` from the [latest release](https://github.com/Coburn05/Cipher/releases/latest), or
- clone this repo to run it from source, which needs a JDK.

The matrix and other secrets are not part of the code. You supply them in a secrets file, and the
program won't start without it. Create `secrets.txt` next to `cipher.jar`, or in the project folder:

```
[my-id]
user-a

[their-id]
user-b

[column-labels]
ABCDEFGHIJKLMNOP

[row-labels]
abcdefghijklmnop

[matrix]
(replace this line with 16 lines of 16 characters)
```

| Section | What to put in it |
|---|---|
| `[my-id]` | A name for you |
| `[their-id]` | A name for the person you exchange messages with |
| `[column-labels]` | 16 different characters, no spaces. Used for the first character of each pair |
| `[row-labels]` | 16 different characters, no spaces. Used for the second character of each pair |
| `[matrix]` | 16 lines of exactly 16 characters. Spaces count, including at the ends of lines |

- **You can only send characters that are in your matrix.** Put common letters in more than once,
  so there are more ways to write them.
- **The other person needs the same labels and matrix**, with the two IDs the opposite way round.
- **Keep the file private.** Files named `secrets*.txt` are ignored by git. Don't use the example labels above.

## Running it

```sh
java -jar cipher.jar secrets.txt   # The downloaded release
./run.sh secrets.txt               # From source
```

The program prompts for everything else. You and the other person need to agree on a passphrase. It is shown on screen as you type it.

Encrypting, as user-a:

```
(e)ncrypt or (d)ecrypt? e
Header requirements:
  Rotation: 0, 90, 180 or 270
  Shift:    a whole number from 0 to 255
  (16 random letters are added between them for you)
Rotation: 90
Shift: 37
Passphrase: blue tiger
Message: something else
Header:    090EFMTJIXBJMOSROPC037 (rotation 90, shift 37)
Encrypted: 090EFMTJIXBJMOSROPC037IcEeFnDoJgKjIfLnJcCfIjLbMcAhf9b8c1289cc47d81057d88fbaf326a86
```

Send the whole `Encrypted:` value.

Decrypting, as user-b:

```
(e)ncrypt or (d)ecrypt? d
Encrypted message (include the header): 090EFMTJIXBJMOSROPC037IcEeFnDoJgKjIfLnJcCfIjLbMcAhf9b8c1289cc47d81057d88fbaf326a86
Passphrase: blue tiger
Header:    090EFMTJIXBJMOSROPC037 (rotation 90, shift 37)
Decrypted: something else
```

You can only decrypt messages from the other person, not ones you sent yourself.

If you see `wrong passphrase or IDs, or the message was changed`, check the passphrase, that the whole
message was copied, and that the two secrets files match. If all of that is right, don't trust the message.

## How it works

An encrypted message has three parts:

| Part | Length | Example |
|---|---|---|
| Header | 22 characters | `090EFMTJIXBJMOSROPC037` |
| Encrypted text | 2 characters for each character of the message | `IcEeFnDo...` |
| Tag | 32 characters | `f9b8c1289cc47d81057d88fbaf326a86` |

### The header

The header is not encrypted. It holds:

| Part | Meaning |
|---|---|
| `090` | Rotation: `000`, `090`, `180` or `270` |
| `EFMTJIXBJMOSROPC` | 16 random letters, which make each message's keys different |
| `037` | Shift: `000` to `255` |

To change the number of random letters, edit `LETTER_COUNT` in `src/Header.java`. Both people need the
same value, and existing messages will stop working.

### The keys

The passphrase and the random letters are turned into a master key with PBKDF2 (HMAC-SHA256, 600,000
rounds). It is deliberately slow, to make guessing passphrases harder. Two separate keys are made from
the master key: one for shuffling the matrix and one for the tag.

### Encrypting a character

1. Find the character in the matrix. If it appears more than once, pick one of its places at random.
2. Rotate that position clockwise by the header's rotation.
3. Shift it forward by the header's shift, wrapping around at the end of the matrix.
4. Move it again using the current shuffle.
5. Write the column label, then the row label, of where it ended up.
6. Reshuffle the matrix before the next character.

Decrypting undoes these steps in reverse order.

### The tag

The tag is an HMAC-SHA256 of the sender's ID, the receiver's ID, the header and the encrypted text,
cut to 128 bits. The receiver's program calculates it again and compares the two before decrypting.
If they differ, it shows an error and no text.

The tag does not prove which person wrote a message, because both people have the same secrets.
It also doesn't show when an old message has been sent again.

## Project layout

| Path | Purpose |
|---|---|
| `run.sh` | Compiles and runs the program |
| `src/Main.java` | Prompts, input checks and output |
| `src/Secrets.java` | Reads and checks the secrets file |
| `src/Encoder.java`, `src/Decoder.java` | Encrypt and decrypt whole messages |
| `src/Header.java` | Reads and writes the header; does the rotation and shift |
| `src/MatrixManager.java` | Looks up characters and pairs in the matrix |
| `src/MessageKeys.java` | Makes the shuffle key and tag key from the passphrase |
| `src/MatrixShuffle.java` | Shuffles the matrix |
| `src/MessageTag.java` | Creates and checks the tag |
| `src/HashManager.java` | Hashing and random string helpers |
| `src/SignatureManager.java`, `src/RSAHandler.java` | Unfinished, not used yet |
| `test.sh`, `test/` | Runs the tests, and the tests themselves |
| `.github/workflows/` | Runs the tests and publishes releases on GitHub |

## Testing

The tests need JUnit, which is one file. Download it into `lib/` once:

```sh
curl -fL --create-dirs -o lib/junit-platform-console-standalone-1.11.4.jar https://repo1.maven.org/maven2/org/junit/platform/junit-platform-console-standalone/1.11.4/junit-platform-console-standalone-1.11.4.jar
```

Then run the tests:

```sh
./test.sh
```

They cover the cipher and reading the secrets file, but not the prompts. They use made-up secrets, not yours.

GitHub also runs them on every push and pull request. Each run's page in the
[Actions tab](https://github.com/Coburn05/Cipher/actions) lists any broken tests.

## Releases

Pushing a tag such as `v1.0` runs the tests, then publishes `cipher.jar` if they pass.

## Planned

- **Message numbers**, to detect old messages being sent again.
- **Signatures**, to prove who wrote a message. Ideas are in `src/SignatureManager.java`.
- **Contacts**, to exchange messages with more than one person.

## Contributing

1. Create an issue, or pick an existing one, and assign it to yourself.
2. Open a branch with your name.
3. Run `./test.sh` and check that everything passes.
4. When you finish, make the last commit message something like "finished, works as expected".
5. Open a pull request. The tests must pass before it can be merged.
