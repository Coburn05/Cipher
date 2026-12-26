# Cipher

A command-line program, written in plain Java, that encrypts and decrypts text messages.
Each character becomes a pair of characters looked up in a 16x16 matrix. The matrix is rotated,
shifted, and then reshuffled after every character, so the same letter keeps changing.

> This is a learning project with a home-made cipher. Don't use it to protect real secrets;
> use a reviewed cipher such as AES-GCM for that.

## Running it

You need a JDK, version 16 or newer. There are no other dependencies.

```sh
./run.sh
```

This compiles `src/` into `build/` and starts the program, which prompts for everything it needs.

Encrypting:

```
(e)ncrypt or (d)ecrypt? e
Header requirements:
  Rotation: 0, 90, 180 or 270
  Shift:    a whole number from 0 to 255
  (5 random letters are added between them for you)
Rotation: 90
Shift: 37
Passphrase (optional, blank for none): blue tiger
Message: something else
Header:    090ZPFUG037 (rotation 90, shift 37)
Encrypted: 090ZPFUG037{]127B1(\5gN@2#>1>{(@GgN\>RB
```

Decrypting:

```
(e)ncrypt or (d)ecrypt? d
Encrypted message (include the header): 090ZPFUG037{]127B1(\5gN@2#>1>{(@GgN\>RB
Passphrase (blank if none): blue tiger
Header:    090ZPFUG037 (rotation 90, shift 37)
Decrypted: something else
```

Send the whole `Encrypted:` value, including the header. The receiver also needs the passphrase,
which is not part of the message.

### Supported characters

Letters, digits, spaces, and all English keyboard symbols except `"`, `` ` `` and `~`.
New lines and non-English characters are not supported.

## How it works

### The header

Every encrypted message starts with an 11-character, unencrypted header, such as `090QXJTK037`:

| Part | Meaning |
|---|---|
| `090` | Rotation: `000`, `090`, `180` or `270` |
| `QXJTK` | 5 random letters A-Z, added automatically |
| `037` | Shift: `000` to `255` |

### Encrypting a character

1. Find the character in the matrix. If it appears more than once, pick one of its places at random.
2. Rotate that position clockwise by the header's rotation.
3. Shift it forward by the header's shift, wrapping around at the end of the matrix.
4. Move it again using the current shuffle.
5. Write the column label, then the row label, of where it ended up.
6. Reshuffle the matrix before the next character.

Decrypting undoes these steps in reverse order. An encrypted message is always
`11 + 2 × message length` characters long.

### The shuffle

The passphrase and the header's 5 letters are turned into a key with PBKDF2 (HMAC-SHA256,
600,000 iterations). The key drives a repeatable series of shuffles, so both sides stay in step.

## Limitations

- **Without a passphrase there is no secrecy.** Anyone with this code can read the message.
- **A wrong passphrase gives scrambled text, not an error.** Most tampering isn't detected either.
- **A lost pair scrambles everything after it**, because the shuffles fall out of step.
- **The passphrase is shown on screen** as you type it.
- **There are no automated tests.**

## Project layout

| Path | Purpose |
|---|---|
| `run.sh` | Compiles and runs the program |
| `src/Main.java` | Prompts, input checks and output |
| `src/Encoder.java`, `src/Decoder.java` | Convert whole messages to and from pairs |
| `src/Header.java` | Reads and writes the header; does the rotation and shift |
| `src/MatrixManager.java` | Holds the matrix and its labels; looks up characters and pairs |
| `src/MatrixShuffle.java` | Derives the key and shuffles the matrix |
| `src/HashManager.java` | SHA-256 and random string helpers, not used by the program yet |
| `src/SignatureManager.java`, `src/RSAHandler.java` | Unfinished stubs for message signing |
| `src/Text Files/` | Original design notes, partly out of date |

## Planned: signatures

Signatures would let the receiver check who sent a message and that it wasn't changed.
The original idea is a rolling code based on the message number and sender ID:

```
SenderID                       = Hash(Sender_Private_Key)
RollingCode(MSG_NUM, SenderID) = Hash(MSG_NUM % SenderID)
Signature                      = Hash(MSG + RollingCode(MSG_NUM, SenderID))
```

None of this is implemented. The notes in `src/SignatureManager.java` discuss alternatives, and
the full original design is in `src/Text Files/README.txt`.

## Contributing

1. Create an issue, or pick an existing one, and assign it to yourself.
2. Open a branch with your name.
3. When you finish, make the last commit message something like "finished, works as expected".
