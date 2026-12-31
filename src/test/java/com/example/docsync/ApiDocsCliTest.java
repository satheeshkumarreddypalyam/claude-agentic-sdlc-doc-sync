package com.example.docsync;

import static com.example.docsync.HttpMethod.GET;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employee.EmployeeApi;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ApiDocsCliTest {

    private static final String FIX_COMMAND = "mvn -q compile exec:java@generate";

    /** A valid definition that makes a document generated without it stale. */
    private interface AddedApi {
        @ApiEndpoint(method = GET, path = "/health", description = "Health", status = 200)
        void health();
    }

    private record Result(int code, String out, String err) {
    }

    @TempDir
    Path directory;

    @Test
    void checkPassesForMatchingLfAndCrlfFiles() throws IOException {
        Path document = directory.resolve("missing").resolve("docs").resolve("api.md");

        Result generated = run(document, "generate");
        assertEquals(0, generated.code(), generated.err());
        String content = Files.readString(document, UTF_8);
        assertFalse(content.contains("\r"));

        Result lf = run(document, "check");
        assertEquals(0, lf.code(), lf.err());

        byte[] crlf = content.replace("\n", "\r\n").getBytes(UTF_8);
        Files.write(document, crlf);
        Result matched = run(document, "check");
        assertEquals(0, matched.code(), matched.err());
        assertArrayEquals(crlf, Files.readAllBytes(document));
    }

    @Test
    void checkReportsDriftWithoutChangingTheFile() throws IOException {
        Path document = directory.resolve("api.md");
        assertEquals(0, run(document, "generate").code());
        String current = Files.readString(document, UTF_8);

        assertDrift(document, current.replace("List employees", "List staff").getBytes(UTF_8),
                "First difference at line 7:\n  expected: List employees\n  actual:   List staff",
                FIX_COMMAND);
        assertDrift(document,
                current.substring(0, current.indexOf("## `DELETE")).getBytes(UTF_8),
                "  expected: ## `DELETE /employees/{id}`\n  actual:   <end of file>",
                FIX_COMMAND);
        assertDrift(document, ("\uFEFF" + current).getBytes(UTF_8),
                "line 1: the file starts with a byte-order mark", FIX_COMMAND);
        assertDrift(document, current.stripTrailing().getBytes(UTF_8),
                "the final newline is missing", FIX_COMMAND);
        assertDrift(document, new byte[] {(byte) 0xC3, (byte) 0x28},
                "Cannot read ", "api.md: MalformedInputException");

        // A changed definition, with the document left as generated.
        Files.writeString(document, current, UTF_8);
        Result changed = run(List.of(EmployeeApi.class, AddedApi.class), document, "check");
        assertEquals(1, changed.code());
        assertContains(changed.err(), "api.md is out of date.", FIX_COMMAND);
        assertArrayEquals(current.getBytes(UTF_8), Files.readAllBytes(document));
    }

    @Test
    void checkWithMissingFileFailsAndCreatesNothing() {
        Path document = directory.resolve("docs").resolve("api.md");

        Result result = run(document, "check");

        assertEquals(1, result.code());
        assertContains(result.err(), "api.md does not exist.", FIX_COMMAND);
        assertFalse(Files.exists(document.getParent()));
    }

    @Test
    void invalidGenerateLeavesTheFileUnchanged() throws IOException {
        Path document = directory.resolve("api.md");
        Files.writeString(document, "existing content\n", UTF_8);

        Result result = run(List.of(InvalidFixtures.NoStatus.class), document, "generate");

        assertEquals(1, result.code());
        assertContains(result.err(), "Invalid API definitions:", "[FR-5d] no status code");
        assertEquals("existing content\n", Files.readString(document, UTF_8));

        // check validates too: it reports the violation, not drift.
        Result checked = run(List.of(InvalidFixtures.NoStatus.class), document, "check");

        assertEquals(1, checked.code());
        assertContains(checked.err(), "Invalid API definitions:", "[FR-5d] no status code");
        assertFalse(checked.err().contains("is out of date"), checked.err());
        assertEquals("existing content\n", Files.readString(document, UTF_8));
    }

    @Test
    void missingOrUnknownModeIsAUsageError() {
        Path document = directory.resolve("api.md");

        for (String[] args : new String[][] {{}, {"delete"}, {"generate", "check"}}) {
            Result result = run(document, args);
            assertEquals(2, result.code(), String.join(" ", args));
            assertContains(result.err(), "Usage: ApiDocsCli generate|check");
        }
        assertFalse(Files.exists(document));
    }

    @Test
    void committedDocumentIsCurrent() {
        // Read-only: uses the real registry and path, relative to the project directory.
        Result result = run(ApiDocsCli.API_CLASSES, ApiDocsCli.DOCUMENT, "check");

        assertEquals(0, result.code(), result.err());
    }

    private void assertDrift(Path document, byte[] content, String... messages)
            throws IOException {
        Files.write(document, content);

        Result result = run(document, "check");

        assertEquals(1, result.code());
        assertContains(result.err(), messages);
        assertArrayEquals(content, Files.readAllBytes(document));
    }

    private static Result run(Path document, String... args) {
        return run(List.of(EmployeeApi.class), document, args);
    }

    private static Result run(List<Class<?>> apiClasses, Path document, String... args) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int code = ApiDocsCli.run(args, apiClasses, document,
                new PrintStream(out, true, UTF_8), new PrintStream(err, true, UTF_8));
        return new Result(code, out.toString(UTF_8), err.toString(UTF_8).replace("\r\n", "\n"));
    }

    private static void assertContains(String actual, String... expected) {
        for (String part : expected) {
            assertTrue(actual.contains(part), () -> "missing: " + part + "\nin:\n" + actual);
        }
    }
}
