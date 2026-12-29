Status: APPROVED (2026-12-29)

# Requirements: Automated Documentation Sync (ADS-002)

## User story

As a Java developer, I want Markdown REST API documentation to stay synchronized with changes to Java REST API definitions, so that developers and testers have accurate and up-to-date documentation.

## Constraints

- Java 17, Maven and JUnit 5.
- GitHub repository with a GitHub Actions CI pipeline.
- The implementation is kept minimal and suits an SDET-focused capstone.

## Scope

- A sample Employee Management API with five endpoints (list, get by ID, create, update, delete), defined by custom Java annotations and DTOs.
- Markdown generation to `docs/api.md`, plus a read-only drift check.
- Validation of the API definitions.
- JUnit 5 tests and one GitHub Actions workflow.
- A `CHANGELOG.md` entry in the final Pull Request.

## Out of scope

- Spring Boot, JAX-RS or a running server.
- Business logic, persistence or a database.
- Parsing Java source files.
- OpenAPI or HTML output.
- Authentication, deployment, a custom Maven plugin or CI auto-commits.
- Nested DTOs, maps, arbitrary generics and complex reflection behavior.
- API versioning and detailed API change history.

## Supported DTO field types

A DTO field may only be one of the following:

- `String`
- A primitive numeric type (`byte`, `short`, `int`, `long`, `float`, `double`) or its wrapper (`Byte`, `Short`, `Integer`, `Long`, `Float`, `Double`)
- `boolean` or `Boolean`
- A one-level `List` of a supported flat DTO

Every other DTO field type is unsupported.

## Functional requirements

- **FR-1:** API definitions are declared with custom annotations and read by reflection.
- **FR-2:** `generate` mode writes `docs/api.md` from the definitions.
- **FR-3:** For each endpoint, the document shows the HTTP method, path, description, path and query parameters (name, type, required), request and response DTO fields (name, type), and status codes.
- **FR-4:** `check` mode compares freshly generated content with `docs/api.md`, ignoring CRLF/LF differences, and changes no files. A missing file or any other difference, including a manual edit, is a failure.
- **FR-5:** Both modes validate the definitions first and reject:
  - (a) a missing or blank endpoint description;
  - (b) a duplicate method and path combination;
  - (c) a path placeholder without a matching path parameter, or the reverse;
  - (d) an endpoint with no status code;
  - (e) an unsupported DTO type, meaning a DTO field that is not one of the supported DTO field types.
- **FR-6:** A plain Java main class, run through Maven, provides both modes. It exits 0 on success and non-zero on drift, invalid definitions, file errors or an unknown mode.

## Non-functional requirements

- **NFR-1 Determinism:** Unchanged definitions give identical output, with stable ordering, no timestamps, UTF-8 and LF line endings.
- **NFR-2 Error messages:** A drift failure names the file, the first differing line and the command that fixes it. A validation failure names the endpoint and the rule broken.
- **NFR-3 Portability:** It runs on Java 17 on both Windows and Linux.
- **NFR-4 File safety:** Only `generate` writes, and only to the documentation path. If validation fails, the existing file is left unchanged.
- **NFR-5 Dependencies:** JUnit 5 (test scope) is the only third-party library. Standard Maven build plugins are allowed, and no runtime network access is needed.
- **NFR-6 Performance:** A run takes a few seconds at most, excluding Maven startup and downloads. This is not an automated test.
- **NFR-7 Testability:** Generation, validation and comparison can be tested without touching the committed `docs/api.md`, using in-memory definitions or temporary directories.

## Acceptance criteria

| ID | Criterion | Traces to |
|----|-----------|-----------|
| AC-1 | `generate` on the sample API produces a document containing all five endpoints with every item in FR-3. | FR-1, FR-2, FR-3 |
| AC-2 | Two generations from unchanged definitions are byte-identical. | NFR-1 |
| AC-3 | `check` exits 0 when the file matches, including a copy with CRLF line endings. | FR-4, FR-6, NFR-3 |
| AC-4 | After a definition or the document changes, `check` exits non-zero, reports what NFR-2 requires and leaves the file unchanged. | FR-4, FR-6, NFR-2, NFR-4 |
| AC-5 | `check` with no documentation file exits non-zero and does not create it. | FR-4, NFR-4 |
| AC-6 | A blank description fails, naming the endpoint. | FR-5a, NFR-2 |
| AC-7 | A duplicate method and path fails, naming both the method and path. | FR-5b, NFR-2 |
| AC-8 | A mismatch between placeholders and path parameters fails in either direction. | FR-5c, NFR-2 |
| AC-9 | An endpoint with no status code, or with an unsupported DTO type, fails. | FR-5d, FR-5e |
| AC-10 | `generate` with an invalid definition exits non-zero and leaves the existing file unchanged. | FR-5, FR-6, NFR-4 |
| AC-11 | An unknown or missing mode exits non-zero with a usage message. | FR-6 |
| AC-12 | `mvn verify` fails when the committed `docs/api.md` is out of date and passes when it is current. | FR-4 |
| AC-13 | The GitHub Actions workflow runs `mvn verify` on push and Pull Request, and a failure fails the run. | CI expectations |
| AC-14 | The final Pull Request includes a `CHANGELOG.md` entry for this work. | Step 8 |

## Testing expectations

- Focused JUnit 5 tests cover AC-1 to AC-12 without unnecessary duplication; related criteria may share a test.
- About 8-10 tests is a guideline, not a strict maximum.
- AC-12 is enforced by one test that checks the committed document.
- AC-13 and AC-14 are verified by review and the workflow run, not by JUnit.

## CI expectations

- One GitHub Actions workflow on Ubuntu with Java 17 runs `mvn verify` on push and Pull Request.
- A verification failure fails the run.
- The workflow never commits or deploys.

## Assumptions and settled behavior

- The annotations and DTOs are the source of truth. With no running server, "in sync" means the document matches these definitions, not observed HTTP behavior.
- `docs/api.md` is committed and fully generated.
- Descriptions are mandatory for endpoints only, not for parameters or DTO fields.
- A missing documentation file makes `check` fail.
- An endpoint with no status code and an unsupported DTO type are validation failures (FR-5d, FR-5e).
- `CHANGELOG.md` needs only an entry for this delivery, with no per-endpoint API history.
