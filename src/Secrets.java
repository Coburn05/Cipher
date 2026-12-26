package src;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// The secret values the user supplies when the program starts. None of them have defaults.
//
// The file has these 5 sections, in any order, each with its values on the lines right after its name:
//   [my-id]          1 line:   the name of the person using this file
//   [their-id]       1 line:   the name of the person they exchange messages with
//   [column-labels]  1 line:   16 different characters, the first character of each pair
//   [row-labels]     1 line:   16 different characters, the second character of each pair
//   [matrix]         16 lines: 16 characters each, spaces count
// Between sections, blank lines and lines starting with # are ignored.
public record Secrets(String myId, String theirId, char[][] matrix, String columnLabels, String rowLabels) {
    private static final int SIZE = MatrixManager.SIZE;
    private static final Map<String, Integer> SECTION_LINES = Map.of(
            "[my-id]", 1, "[their-id]", 1, "[column-labels]", 1, "[row-labels]", 1, "[matrix]", SIZE);

    public static Secrets load(Path file) {
        Map<String, List<String>> sections = readSections(file);
        String myId = id(sections, "[my-id]");
        String theirId = id(sections, "[their-id]");
        if (myId.equals(theirId))
            throw new IllegalArgumentException("[my-id] and [their-id] in the secrets file must be different");
        char[][] matrix = sections.get("[matrix]").stream().map(String::toCharArray).toArray(char[][]::new);
        return new Secrets(myId, theirId, matrix,
                labels(sections, "[column-labels]"), labels(sections, "[row-labels]"));
    }

    // Section name -> its lines. Error messages give line numbers, never the values themselves
    private static Map<String, List<String>> readSections(Path file) {
        List<String> lines;
        try {
            lines = Files.readAllLines(file);
        } catch (IOException e) {
            throw new IllegalArgumentException("could not read the secrets file: " + file);
        }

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
            for (int end = i + count; i < end; i++) {
                if (!name.endsWith("-id]") && lines.get(i).length() != SIZE)
                    throw new IllegalArgumentException("secrets file line " + (i + 1)
                            + " must be exactly " + SIZE + " characters, spaces included");
            }
        }
        for (String name : SECTION_LINES.keySet()) {
            if (!sections.containsKey(name))
                throw new IllegalArgumentException("secrets file is missing " + name);
        }
        return sections;
    }

    private static String id(Map<String, List<String>> sections, String name) {
        String id = sections.get(name).get(0).trim();
        if (id.isEmpty() || SECTION_LINES.containsKey(id))
            throw new IllegalArgumentException("secrets file has no value for " + name);
        return id;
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
