for contributing please open a branch with your name.
create and/or assign the issue you want to work on to yourself
when you finish with your work have the last commit be something like
"finished, works as expected"

More info found in /src/Text Files

Message is encrypted using a 11x11 matrix
    - matrix can be rotated and shifted
    - transformations to the matrix are defined in the header
    - header is encrypted using a rule hidden in the signature
each letter or number has 3 ways to write it (including spaces)
using the matrix letters from the plain-text (original message)
are converted into character pairs.
    a -> ~!
    b -> @d
    c -> hC
    ... -> ...
character pairs can then be encrypted again with a different cypher

Verification is to be set using a rolling code.
The code is defined as a function that takes in communication number,
and the sender ID
    SenderID = [Hash](Sender_Private_Key)
    RollingCode(MSG_NUM, SenderID) = [Hash](MSG_NUM % SenderID)
    Signature = [Hash](MSG + RollingCode(MSG_NUM, SenderID))

Signature rules
    - at the beginning of the signature add the degree rotation of the matrix
    - after the degree rotation add a group of 5 random letters
    - after 5 random letters add 3 number representation of matrix shift
        - pad with 0's at the front if needed
    - matrix translations can be converted to hexadecimal
        - pad in a way to make the numbers fit in size, but not change the value

=========== RULES ARE VOID
    - first 9 bits are used to hide info on rotation
        - 00 = 0
        - 01 = 90
        - 10 = 180
        - 11 = 270
        - last 7 bits of first 9 bits include shift information
    - This tag is ADDED and does NOT REPLACE any of the signature
        - this allows for sender verification while including information
          on the encryption rules
=========== VOID ENDS

=========== HEADER REQUIREMENTS
Run ./run.sh to encrypt or decrypt a message
Every encrypted message starts with an 11 character header
    090QXJTK037
    - 090   = rotation, must be 000, 090, 180 or 270
    - QXJTK = 5 random letters A-Z, added automatically
    - 037   = shift, must be 000 to 255, padded with 0's
The matrix is rotated first, then shifted, then shuffled
    - it is shuffled again after every character, so the same letter keeps changing
    - the passphrase (optional) and the 5 random letters decide the shuffles
    - the passphrase is NOT in the header, the receiver needs to know it
    - a wrong passphrase gives scrambled text, not an error
Keep the header on the message, it is needed to decrypt it
The header is NOT encrypted yet, so without a passphrase anyone with this code can read the message
Not supported in messages: " ` ~ new lines, and non-English characters
