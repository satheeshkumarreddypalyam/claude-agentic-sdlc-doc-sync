Status: APPROVED (2026-12-30)

# Design Review: Automated Documentation Sync (ADS-002)

Review of `architecture.md` against `requirements.md`, both approved on 2026-12-29. The findings come from reading the two documents; nothing was built or run.

## Outcome

There are no High findings. There are 4 Medium and 4 Low findings, and all eight were accepted on 2026-12-30. Every AC-1 to AC-14 has a planned test or review step. The approved single-module design is unchanged, with no new module, framework or dependency. `requirements.md` is unchanged.

| ID | Severity | Finding | Related | Decision | Handled in |
|---|---|---|---|---|---|
| DR-1 | Medium | CLI cannot be given test definitions | NFR-7, AC-4, AC-10, AC-11 | Accepted | `architecture.md` |
| DR-2 | Medium | Type and list response rendering unspecified | FR-3, AC-1 | Accepted | `architecture.md` |
| DR-3 | Medium | One-level list rule imprecise | FR-5e, AC-9 | Accepted | `architecture.md` |
| DR-4 | Medium | Source encoding not fixed | NFR-1, NFR-3 | Accepted | Implementation |
| DR-5 | Low | Placeholder edge cases can pass validation | FR-5c, AC-8 | Accepted | `architecture.md` |
| DR-6 | Low | File error handling incomplete | FR-2, FR-6 | Accepted | Implementation |
| DR-7 | Low | First differing line undefined in some cases | FR-4, NFR-2, AC-4 | Accepted | Implementation |
| DR-8 | Low | Test plugin version not pinned | FR-4, AC-12, AC-13 | Accepted | Implementation |

## Design findings

### DR-1 (Medium): CLI cannot be given test definitions

- **Impact:** `ApiDocsCli` holds the class registry, and only the document path could be replaced in tests. Invalid `generate` (AC-10) and a changed definition (AC-4) could not be tested through the CLI.
- **Agreed resolution:** `ApiDocsCli.run` accepts the mode arguments, API class list, document path and output and error streams, and returns the exit code. `main` supplies the real values.
- **Related requirements:** NFR-7, AC-4, AC-10, AC-11.

### DR-2 (Medium): type and list response rendering unspecified

- **Impact:** a bare `List<Skill>` in a table cell is treated as an HTML tag on GitHub and displays as `List`. List and single responses could also look identical.
- **Agreed resolution:** type names are written in code spans, and list responses are labelled as lists. Test 1 asserts both.
- **Related requirements:** FR-3, AC-1.

### DR-3 (Medium): one-level list rule imprecise

- **Impact:** an element record containing another list could be accepted, or a self-referencing record could recurse without end. Raw, wildcard and scalar lists had no stated handling.
- **Agreed resolution:** a field is valid only if it is a supported scalar, or exactly `List<R>` where `R` is a concrete record with only scalar fields. Everything else is an FR-5e violation. Test 8 covers a nested list and `List<String>`.
- **Related requirements:** FR-5e, "Supported DTO field types", AC-9.

### DR-5 (Low): placeholder edge cases can pass validation

- **Impact:** matching sets of names would accept a repeated placeholder or path parameter. A malformed path such as `/employees/{id` with no parameter could also pass.
- **Agreed resolution:** require a one-to-one match between placeholders and path parameters, and reject unbalanced or empty braces. Test 7 covers these cases.
- **Related requirements:** FR-5c, AC-8.

## Implementation and verification requirements

These four findings do not change the architecture. The implementation plan and implementation must meet them.

### DR-4 (Medium): source encoding not fixed

- **Impact:** descriptions live in Java source. Java 17 on Windows usually defaults to a non-UTF-8 charset, so non-ASCII text could compile differently from Linux and cause drift in CI.
- **Agreed resolution:** set the source encoding and Java release explicitly.
- **Implementation:** the POM sets `project.build.sourceEncoding` to `UTF-8` and `maven.compiler.release` to `17`.
- **Verification:** `mvn verify` passes on Windows (run manually) and on Ubuntu (CI).
- **Related requirements:** NFR-1, NFR-3.

### DR-6 (Low): file error handling incomplete

- **Impact:** `generate` fails if `docs/` does not exist. An unreadable or non-UTF-8 document could end in a stack trace.
- **Agreed resolution:** create the directory when needed and report file errors clearly.
- **Implementation:** `generate` creates the parent directory. `ApiDocsCli` catches `IOException`, names the file and exits 1.
- **Verification:** `generate` succeeds into a temporary path whose parent directory does not exist. A non-UTF-8 document makes `check` exit 1 with a message naming the file.
- **Related requirements:** FR-2, FR-6.

### DR-7 (Low): first differing line undefined in some cases

- **Impact:** when one text is longer, or only the final newline differs, a line comparison could report nothing or fail. A byte-order mark makes two lines look identical.
- **Agreed resolution:** define the diagnostics for these cases.
- **Implementation:** `DriftChecker` decides equality on the whole normalized strings, then locates the line. It reports "end of file" where one side has no line and names a byte-order mark if present. The missing-file message gives the `generate` command.
- **Verification:** test 3 includes a truncated-file assertion, and test 4 asserts that the message gives the `generate` command.
- **Related requirements:** FR-4, NFR-2, AC-4.

### DR-8 (Low): test plugin version not pinned

- **Impact:** an older local Maven can default to a Surefire version that runs no JUnit 5 tests and still succeeds, silently skipping the AC-12 drift check.
- **Agreed resolution:** pin the test plugin.
- **Implementation:** the POM pins `maven-surefire-plugin` to a current 3.x version.
- **Verification:** the `mvn verify` output shows a non-zero number of tests run, locally and in CI.
- **Related requirements:** FR-4, AC-12, AC-13.
