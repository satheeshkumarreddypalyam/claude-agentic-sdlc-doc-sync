Status: APPROVED (2026-12-29)

Amended 2026-12-30 for design review findings DR-1, DR-2, DR-3 and DR-5 (see `design-review.md`).

# Architecture: Automated Documentation Sync (ADS-002)

Based on the approved `requirements.md`.

## Overview

A single Maven module on Java 17 with no runtime dependencies and two packages:

- `com.example.docsync`: the documentation tool.
- `com.example.employee`: the sample Employee Management API.

## Component diagram and data flow

```
EmployeeApi + DTO records  (annotations)
              |
              v
          ApiReader  --->  ApiValidator --(violations)--> stderr, exit 1
                                |
                                v
                         MarkdownRenderer  (String in memory)
                                |
        ApiDocsCli: generate ---+--- check
                      |                |
                writes docs/api.md   DriftChecker reads docs/api.md
                      |                |
                    exit 0        exit 0 or 1
```

1. `ApiDocsCli` passes its registered API classes to `ApiReader`.
2. `ApiReader` returns the endpoints in a fixed order.
3. `ApiValidator` checks them. Any violation ends the run before the documentation file is touched.
4. `MarkdownRenderer` builds the whole document in memory.
5. `generate` writes it to `docs/api.md`. `check` compares it with that file and writes nothing.

## Components

| Component | Responsibility | Requirements |
|---|---|---|
| `ApiEndpoint`, `ApiParam`, `HttpMethod`, `ParamIn`, `ParamType` | Define API metadata | FR-1, FR-3 |
| `ApiReader` | Reflects over the registered API classes and returns sorted endpoint records | FR-1, NFR-1 |
| `DtoTypes` | Classifies record field types for the validator and renderer | FR-3, FR-5e |
| `ApiValidator` | Applies FR-5a to FR-5e and reports all violations, each naming the endpoint and rule | FR-5, NFR-2 |
| `MarkdownRenderer` | Turns endpoints into one Markdown string, with no file access | FR-3, NFR-1 |
| `DriftChecker` | Normalizes CRLF to LF, compares and finds the first differing line | FR-4, NFR-2, NFR-3 |
| `ApiDocsCli` | Holds the API class registry and handles the mode, file reads and writes, messages and exit code | FR-2, FR-4, FR-6, NFR-4 |

## Project structure

```
pom.xml
.gitignore                      (ignores target/)
.gitattributes                  (keeps docs/api.md as LF)
CHANGELOG.md
docs/api.md                     (generated, committed)
.github/workflows/ci.yml
src/main/java/com/example/docsync/
    ApiEndpoint.java  ApiParam.java  HttpMethod.java  ParamIn.java  ParamType.java
    ApiReader.java  DtoTypes.java  ApiValidator.java
    MarkdownRenderer.java  DriftChecker.java  ApiDocsCli.java
src/main/java/com/example/employee/
    EmployeeApi.java
    EmployeeResponse.java  CreateEmployeeRequest.java  UpdateEmployeeRequest.java  Skill.java
src/test/java/                  (tests and invalid fixtures)
```

The endpoint record returned by `ApiReader` may be nested in it or placed in its own file.

## API definitions

### Annotations

```java
@ApiEndpoint(method = GET, path = "/employees/{id}", description = "Get one employee",
    params = @ApiParam(name = "id", in = PATH, type = LONG, required = true),
    response = EmployeeResponse.class, status = {200, 404})
EmployeeResponse getById(long id);
```

- The other attributes are `request` (default `void.class`) and `responseList` (default `false`).
- `description` and `status` have empty defaults, so validation can catch omissions (FR-5a, FR-5d).
- Parameter names come from the annotation, so no `-parameters` compiler flag is needed.
- `ParamType` offers only `STRING`, `BYTE`, `SHORT`, `INT`, `LONG`, `FLOAT`, `DOUBLE` and `BOOLEAN`. An unsupported parameter type cannot compile.

### API class registry and discovery

`ApiDocsCli` holds an explicit list of API definition classes, initially `EmployeeApi`. `ApiReader` reads `getDeclaredMethods()` on each listed class and takes the methods annotated with `@ApiEndpoint`. There is no classpath scanning.

**A new API class must be added to this list manually. Until it is, its endpoints are not discovered, documented, validated or checked for drift.**

### DTOs

The initial implementation supports record-based DTOs only. Request and response DTOs, and list element DTOs, must be records. A non-record DTO is rejected as an unsupported type (FR-5e). This keeps reflection simple and field ordering deterministic.

Field types are limited to those in "Supported DTO field types" in `requirements.md`. A field is valid only if it is:

- a supported scalar (`String`, a numeric primitive or wrapper, `boolean` or `Boolean`), or
- exactly `List<R>`, where `R` is a concrete record with only scalar fields.

Everything else is an FR-5e violation, including raw `List`, `List<?>`, wildcard bounds, `List<String>` and an element record that itself contains a list.

### Path placeholders and parameters

Placeholders and path parameters must match one to one (FR-5c). A repeated placeholder, a repeated path parameter name, and unbalanced or empty braces are violations.

### Sample Employee Management API

`EmployeeApi` is an interface with no implementation.

| Endpoint | Parameters | Request | Response | Status |
|---|---|---|---|---|
| `GET /employees` | query `department`, `active` (optional) | none | list of `EmployeeResponse` | 200 |
| `GET /employees/{id}` | path `id` | none | `EmployeeResponse` | 200, 404 |
| `POST /employees` | none | `CreateEmployeeRequest` | `EmployeeResponse` | 201, 400 |
| `PUT /employees/{id}` | path `id` | `UpdateEmployeeRequest` | `EmployeeResponse` | 200, 400, 404 |
| `DELETE /employees/{id}` | path `id` | none | none | 204, 404 |

`EmployeeResponse` includes a `List<Skill>` field to demonstrate the one-level list. `Skill` is a flat record.

## Documentation generation

Each endpoint gets a heading, description, parameter table, request and response field tables, and status codes. List element DTOs get their own table.

Type names are written in code spans (for example `` `List<Skill>` ``), so GitHub does not read them as HTML. A list response (`responseList = true`) is labelled as a list, for example "Response: list of `EmployeeResponse`".

Output is UTF-8 with explicit `\n` line endings and no timestamps. `|` and line breaks in descriptions are escaped or collapsed.

### Deterministic ordering (NFR-1)

| Item | Source of order |
|---|---|
| Endpoints | `getDeclaredMethods()` guarantees no order, so sort by path, then `HttpMethod` |
| Parameters | Annotation array order, as declared |
| Status codes | Sorted ascending |
| DTO fields | `getRecordComponents()`, which follows the record header |

## Drift check and error handling

- Both modes validate and render in memory before touching the file, so invalid definitions never change it.
- `check` is read-only. A missing file or any difference other than CRLF/LF is a failure.
- A drift failure prints the file, the first differing line (expected and actual) and the fix command.
- Exit codes: 0 success; 1 drift, invalid definitions or file error; 2 usage error.
- The documentation path is fixed at `docs/api.md` and takes no user input.
- `ApiDocsCli.run` takes the mode arguments, API class list, document path and output and error streams, and returns the exit code. `main` supplies the registry, `docs/api.md`, `System.out` and `System.err`. Tests supply fixture classes, a temporary path and captured streams.
- `main` calls `System.exit` only on failure, so a successful run does not cut Maven short.

## Maven commands

Run from the repository root. The same text is intended to work in PowerShell and bash.

```
mvn -q compile exec:java@generate
mvn -q compile exec:java@check
mvn verify
```

- `generate` and `check` are named executions of `exec-maven-plugin` (MojoHaus). It is a build-only plugin with a pinned version, accepted under NFR-5. Named executions avoid `-Dexec.args=...`, which PowerShell can split unless it is quoted.
- The fix command named in a drift failure is the `generate` command above.

**Not yet verified:** these commands have not been run. Implementation must verify them in both PowerShell and bash, including the exit codes.

## Testing strategy

JUnit 5 is the only third-party library (test scope). Invalid fixtures live in the test sources, and file tests use `@TempDir` (NFR-7). Eleven focused tests are planned.

| # | Test | Covers |
|---|---|---|
| 1 | Sample document is complete, with types in code spans and list responses labelled, and two renders are byte-identical | AC-1, AC-2 |
| 2 | `check` passes for matching LF and CRLF files | AC-3 |
| 3 | `check` reports an edited document and a changed definition, file unchanged | AC-4 |
| 4 | `check` with a missing file fails and creates nothing | AC-5 |
| 5 | Blank description | AC-6 |
| 6 | Duplicate method and path | AC-7 |
| 7 | Placeholder mismatch in both directions, repeated names, and unbalanced or empty braces | AC-8 |
| 8 | No status code, and unsupported DTO types, including a nested list and `List<String>` | AC-9 |
| 9 | Invalid `generate` leaves the file unchanged | AC-10 |
| 10 | Missing or unknown mode | AC-11 |
| 11 | Committed `docs/api.md` is current | AC-12 |

## GitHub Actions workflow

One workflow, `.github/workflows/ci.yml`:

- Triggers on `push` and `pull_request`.
- Has `contents: read` permission and runs on `ubuntu-latest`.
- Checks out, sets up Temurin 17 with the Maven cache and runs `mvn -B verify`.
- Never commits or deploys.

The committed-document test enforces drift, so no separate check step is needed (AC-13).

The final Pull Request includes a `CHANGELOG.md` entry (AC-14).

## Design decisions

| Decision | Reason |
|---|---|
| Single Maven module | Smallest structure that meets the requirements |
| Custom annotations read by reflection | No framework or server needed (FR-1) |
| Record-based DTOs only | Simple reflection and deterministic field order |
| Explicit API class registry | No scanning code for one sample class |
| `ParamType` enum | Restricts parameter types without a further validation rule |
| `exec-maven-plugin` | Runs the main class through Maven (FR-6) |
| Drift enforced by a test | `mvn verify` catches it locally and in CI (AC-12) |

### Rejected alternatives

- Spring or JAX-RS annotations, and source parsing: excluded by the requirements.
- Classpath scanning or an annotation processor: more code than one API class justifies.
- Template or Markdown library: a `StringBuilder` is enough, and NFR-5 excludes the dependency.
- `java -cp target/classes ...` with no plugin: does not meet "run through Maven" (FR-6).
- `maven-antrun-plugin`: an Apache plugin, but the configuration is more awkward.

## Risks

| Risk | Handling |
|---|---|
| Annotations can diverge from real method signatures or HTTP behavior | Accepted; the annotations are the source of truth |
| A new API class is not registered and is silently undocumented | Accepted; register it manually |
| `/employees/{id}` and `/employees/{employeeId}` are not treated as duplicates | Accepted; FR-5b is applied as literal text |
| An optional path parameter is not rejected | Accepted; no requirement covers it, and it is documented as declared |
| A renderer change alters the output | The committed-document test fails; regenerate |

## Limitations

- API classes are registered manually.
- DTOs must be records, with no nested DTOs, maps or arbitrary generics.
- There is no advanced schema handling.
- Documentation reflects the annotations and DTOs, not a running server.
- The output is a single Markdown file at a fixed path, and commands run from the repository root.
