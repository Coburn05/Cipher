package src;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The secret values the user supplies when the program starts. None of them have defaults.
//
// The file has these 4 sections, in any order, each with its values on the lines right after its name:
//   [sender-id]      1 line:   who is sending, for the signing feature
//   [column-labels]  1 line:   16 different characters, the first character of each pair
//   [row-labels]     1 line:   16 different characters, the second character of each pair
//   [matrix]         16 lines: 16 characters each, spaces count
// Between sections, blank lines and lines starting with # are ignored.
public record Secrets(String senderId, char[][] matrix, String columnLabels, String rowLabels) {
    private static final int SIZE = 16;
    private static final Map<String, Integer> SECTION_LINES = Map.of(
            "[sender-id]", 1, "[column-labels]", 1, "[row-labels]", 1, "[matrix]", SIZE);

    public static Secrets load(Path file) {
        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (IOException e) {
            throw new IllegalArgumentException("could not read the secrets file: " + file);
        }

        // Error messages give line numbers, never the values themselves
        Map<String, List<String>> sections = new HashMap<>();
        int i = 0;
        while (i < lines.size()) {
            String name = lines.get(i).trim();
            i++;
            if (name.isEmpty() || name.startsWith("#")) continue;
            Integer count = SECTION_LINES.get(name);
            if (count == null)
                throw new IllegalArgumentException("secrets file line " + i + " is not a section name");
            if (i + count > lines.size())
                throw new IllegalArgumentException("secrets file is missing lines in " + name);
            if (sections.put(name, lines.subList(i, i + count)) != null)
                throw new IllegalArgumentException("secrets file has " + name + " more than once");
            if (!name.equals("[sender-id]")) {
                for (int line = i; line < i + count; line++) {
                    if (lines.get(line).length() != SIZE)
                        throw new IllegalArgumentException("secrets file line " + (line + 1)
                                + " must be exactly " + SIZE + " characters, spaces included");
                }
            }
            i += count;
        }
        for (String name : SECTION_LINES.keySet()) {
            if (!sections.containsKey(name))
                throw new IllegalArgumentException("secrets file is missing " + name);
        }

        String senderId = sections.get("[sender-id]").get(0).trim();
        if (senderId.isEmpty() || SECTION_LINES.containsKey(senderId))
            throw new IllegalArgumentException("secrets file has no value for [sender-id]");
        char[][] matrix = sections.get("[matrix]").stream().map(String::toCharArray).toArray(char[][]::new);
        return new Secrets(senderId, matrix,
                labels(sections, "[column-labels]"), labels(sections, "[row-labels]"));
    }

    private static String labels(Map<String, List<String>> sections, String name) {
        String labels = sections.get(name).get(0);
        if (labels.chars().distinct().count() != SIZE || labels.chars().anyMatch(Character::isWhitespace))
            throw new IllegalArgumentException(name + " in the secrets file must be "
                    + SIZE + " different characters, with no spaces");
        return labels;
    }

    // Records print all their values by default, which would leak them
    @Override
    public String toString() {
        return "Secrets[hidden]";
    }
}
