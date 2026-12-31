package com.example.docsync;

import com.example.employee.EmployeeApi;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Command line entry point: {@code generate} writes the document, {@code check} only reads it. */
public final class ApiDocsCli {

    /** Register every API class here; unlisted classes are neither documented nor checked. */
    static final List<Class<?>> API_CLASSES = List.of(EmployeeApi.class);

    /** Relative, so the commands run from the repository root. */
    static final Path DOCUMENT = Path.of("docs", "api.md");

    private static final String FIX_COMMAND = "mvn -q compile exec:java@generate";
    private static final String USAGE = "Usage: ApiDocsCli generate|check";
    private static final int SUCCESS = 0;
    private static final int FAILURE = 1;
    private static final int USAGE_ERROR = 2;

    private ApiDocsCli() {
    }

    public static void main(String[] args) {
        int code = run(args, API_CLASSES, DOCUMENT, System.out, System.err);
        // Exiting on success would end the Maven JVM early under exec:java.
        if (code != SUCCESS) {
            System.exit(code);
        }
    }

    static int run(String[] args, List<Class<?>> apiClasses, Path document,
            PrintStream out, PrintStream err) {
        if (args.length != 1 || !(args[0].equals("generate") || args[0].equals("check"))) {
            err.println(USAGE);
            return USAGE_ERROR;
        }

        // Validate and render before touching the file.
        List<ApiReader.Endpoint> endpoints = ApiReader.read(apiClasses);
        List<String> violations = ApiValidator.validate(endpoints);
        if (!violations.isEmpty()) {
            err.println("Invalid API definitions:");
            violations.forEach(violation -> err.println("  " + violation));
            return FAILURE;
        }
        String expected = MarkdownRenderer.render(endpoints);

        return args[0].equals("generate")
                ? generate(expected, document, out, err)
                : check(expected, document, out, err);
    }

    private static int generate(String expected, Path document, PrintStream out, PrintStream err) {
        try {
            Path parent = document.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            Files.writeString(document, expected, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return fileError("write", document, e, err);
        }
        out.println("Generated " + display(document));
        return SUCCESS;
    }

    private static int check(String expected, Path document, PrintStream out, PrintStream err) {
        if (Files.notExists(document)) {
            err.println(display(document) + " does not exist.");
            err.println("To create it, run: " + FIX_COMMAND);
            return FAILURE;
        }
        String actual;
        try {
            actual = Files.readString(document, StandardCharsets.UTF_8);
        } catch (IOException e) {
            return fileError("read", document, e, err);
        }
        Optional<String> difference = DriftChecker.difference(expected, actual);
        if (difference.isPresent()) {
            err.println(display(document) + " is out of date.");
            err.println(difference.get());
            err.println("To fix it, run: " + FIX_COMMAND);
            return FAILURE;
        }
        out.println(display(document) + " is up to date");
        return SUCCESS;
    }

    private static int fileError(String action, Path document, IOException e, PrintStream err) {
        err.println("Cannot " + action + " " + display(document) + ": "
                + e.getClass().getSimpleName() + ": " + e.getMessage());
        return FAILURE;
    }

    private static String display(Path path) {
        return path.toString().replace('\\', '/');
    }
}
