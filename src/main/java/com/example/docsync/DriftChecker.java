package com.example.docsync;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Compares the generated document with the file content, ignoring CRLF/LF differences. */
final class DriftChecker {

    private static final String END_OF_FILE = "<end of file>";

    private DriftChecker() {
    }

    /**
     * Describes the first difference, or returns empty if the two match. The expected text is the
     * rendered document, which uses LF and ends with a newline.
     */
    static Optional<String> difference(String expected, String actual) {
        String normalized = actual.replace("\r\n", "\n");
        if (expected.equals(normalized)) {
            return Optional.empty();
        }
        if (normalized.startsWith("\uFEFF")) {
            return Optional.of("First difference at line 1: the file starts with a byte-order mark");
        }
        List<String> wanted = lines(expected);
        List<String> found = lines(normalized);
        int i = 0;
        while (i < wanted.size() && i < found.size() && wanted.get(i).equals(found.get(i))) {
            i++;
        }
        if (i == wanted.size() && i == found.size()) {
            return Optional.of("First difference at line " + i + ": the final newline is missing");
        }
        return Optional.of("First difference at line " + (i + 1) + ":\n"
                + "  expected: " + (i < wanted.size() ? wanted.get(i) : END_OF_FILE) + "\n"
                + "  actual:   " + (i < found.size() ? found.get(i) : END_OF_FILE));
    }

    /** Splits on LF; a final newline ends the last line rather than starting another. */
    private static List<String> lines(String text) {
        List<String> lines = new ArrayList<>(Arrays.asList(text.split("\n", -1)));
        if (lines.get(lines.size() - 1).isEmpty()) {
            lines.remove(lines.size() - 1);
        }
        return lines;
    }
}
