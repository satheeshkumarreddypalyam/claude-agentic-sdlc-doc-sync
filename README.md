# Documentation Sync

Keeps the Markdown REST API documentation in `docs/api.md` in sync with annotated Java API
definitions. It documents the definitions, not the behavior of a running server.

## Prerequisites

- Java 17.
- Maven 3.9.0 or later, as required by the Surefire and exec plugins.
- Network access for the first build, to download dependencies and plugins.

## Project structure

| Path | Content |
|---|---|
| `src/main/java/com/example/docsync` | The documentation tool |
| `src/main/java/com/example/employee` | The sample Employee Management API |
| `src/test/java` | JUnit 5 tests |
| `docs/api.md` | Generated documentation; do not edit by hand |
| `.github/workflows/ci.yml` | GitHub Actions workflow |

## Commands

Run these from the repository root.

```
mvn -q compile exec:java@generate
mvn -q compile exec:java@check
mvn -B verify
```

- `generate` writes `docs/api.md`.
- `check` compares the definitions with `docs/api.md` and changes nothing. CRLF and LF line
  endings are treated as equal.
- `verify` runs the tests, including the drift check. CI runs the same command.

## Exit codes

| Code | Meaning |
|---|---|
| 0 | Success |
| 1 | Drift, a missing document, invalid definitions or a file error |
| 2 | Usage error: missing or unknown mode |

**Windows limitation:** Maven's Windows launcher, `mvn.cmd` (used from PowerShell and `cmd`),
turns any non-zero exit code into 1. A missing mode, for example `mvn -q compile exec:java`,
therefore returns 1 instead of 2. The printed message still shows that it is a usage error.

## Registering a new API class

1. Annotate its methods with `@ApiEndpoint`.
2. Add the class to `ApiDocsCli.API_CLASSES`.
3. Run `generate`, then `verify`, and commit `docs/api.md`.

## Supported DTO types

Request and response DTOs must be records. A field may be:

- `String`;
- `byte`, `short`, `int`, `long`, `float`, `double` or `boolean`, or their wrappers;
- `List<R>`, where `R` is a record with only the scalar types above.

## Known limitations

- A class that is not registered is neither documented nor checked.
- Annotated methods inherited from a parent interface are ignored unless that interface is
  registered.
- Annotations are not compared with method signatures.
- A request body cannot be declared as a list.
- Nested DTOs, maps and other generic types are not supported.
- `/x/{id}` and `/x/{key}` are not treated as duplicates.
- Validation does not reject optional path parameters, blank or repeated query parameter names,
  paths that are blank or lack a leading `/`, repeated or out-of-range status codes, or
  `responseList` without a `response`.
- Records with the same simple name look alike in the document.
- In descriptions, only `|`, `<`, `>`, `&` and line breaks are escaped or collapsed. Other
  Markdown is kept as written.
- `generate` does not write the file atomically. If a write fails, run it again.
- Skipping the tests also skips the drift check.
