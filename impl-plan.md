Status: APPROVED (2026-12-30)

# Implementation Plan: Automated Documentation Sync (ADS-002)

Based on the approved `requirements.md`, `architecture.md` and `design-review.md`.

Seven tasks and 11 tests, in one Maven module on Java 17 with JUnit 5. P1 is core function; P2 is delivery and documentation. "Test n" refers to the testing table in `architecture.md`.

## Before T-1

- Create a feature branch, so that a final Pull Request can be opened.
- JDK 17.0.12 and Maven 3.10.3 are confirmed installed. The default encoding is Cp1252, so the explicit UTF-8 setting (DR-4) is required.
- Dependency download has not been checked yet.

## Tasks

### T-1: Maven skeleton

- **Description:** set up the build.
- **Priority:** P1
- **Dependencies:** none
- **Deliverables:** `pom.xml`, `.gitignore`, `.gitattributes`.
- **Acceptance criteria:** Java release 17 and UTF-8 source encoding are set (DR-4). Surefire is pinned to 3.x (DR-8). JUnit 5 is the only third-party library, in test scope (NFR-5).
- **Verification:** `mvn verify` succeeds; review the POM.

### T-2: Annotations and sample API

- **Description:** define the API metadata and the Employee Management definitions.
- **Priority:** P1
- **Dependencies:** T-1
- **Deliverables:** `ApiEndpoint`, `ApiParam`, `HttpMethod`, `ParamIn`, `ParamType`, `EmployeeApi`, `EmployeeResponse`, `CreateEmployeeRequest`, `UpdateEmployeeRequest`, `Skill`.
- **Acceptance criteria:** five endpoints match the architecture table, including `List<Skill>` (FR-1).
- **Verification:** `mvn compile`; review against the table. Behavior is tested in T-3 and T-4.

### T-3: Discovery and validation

- **Description:** read endpoints by reflection, sort them and validate them.
- **Priority:** P1
- **Dependencies:** T-2
- **Deliverables:** `ApiReader`, `DtoTypes`, `ApiValidator`, invalid fixtures, tests 5-8.
- **Acceptance criteria:**
  - FR-5a to FR-5e are enforced, and all violations name the endpoint and rule (AC-6 to AC-9).
  - The exact `List<R>` rule (DR-3) and the one-to-one placeholder and brace rules (DR-5) apply.
  - The sample API has no violations.
- **Verification:** tests 5-8 pass.

### T-4: Markdown renderer

- **Description:** render the whole document in memory.
- **Priority:** P1
- **Dependencies:** T-3
- **Deliverables:** `MarkdownRenderer`, test 1.
- **Acceptance criteria:** every FR-3 item appears for all five endpoints. Types are in code spans and list responses are labelled (DR-2). Output is byte-identical across renders, with LF endings (AC-1, AC-2).
- **Verification:** test 1 passes.

### T-5: Generate and check modes

- **Description:** add the command line entry point, drift check and Maven executions, then generate the document.
- **Priority:** P1
- **Dependencies:** T-3, T-4
- **Deliverables:** `DriftChecker`, `ApiDocsCli`, pinned `exec-maven-plugin` executions, `docs/api.md`, tests 2-4 and 9-11.
- **Acceptance criteria:**
  - AC-3 to AC-5 and AC-10 to AC-12 pass, and `check` never writes.
  - `run` accepts the mode arguments, API classes, document path and output and error streams (DR-1).
  - `generate` creates a missing parent directory, and file errors name the file and exit 1 (DR-6).
  - Diagnostics cover end of file, final newline and byte-order mark, and a missing file gives the fix command (DR-7).
- **Verification:**
  - The extra DR-6 and DR-7 assertions go inside tests 2-4, so the count stays at 11.
  - Run `generate` and `check` in PowerShell and bash, including exit codes.
  - Edit `docs/api.md` temporarily, confirm `mvn verify` fails, then restore it.

### T-6: CI workflow

- **Description:** add the one GitHub Actions workflow.
- **Priority:** P2
- **Dependencies:** T-5
- **Deliverables:** `.github/workflows/ci.yml`.
- **Acceptance criteria:** it runs `mvn -B verify` on push and Pull Request with Ubuntu, Temurin 17 and `contents: read`. It never commits or deploys (AC-13).
- **Verification:** after an approved push, the run is green and shows a non-zero test count (DR-4, DR-8).

### T-7: README, CHANGELOG and final check

- **Description:** document usage and prepare the Pull Request.
- **Priority:** P2
- **Dependencies:** T-5, T-6
- **Deliverables:** `README.md`, `CHANGELOG.md`.
- **Acceptance criteria:** the README covers the three commands, exit codes, how to register a new API class and the main limitations. The CHANGELOG has the ADS-002 entry (AC-14).
- **Verification:** follow the README commands; run `mvn verify` on Windows and confirm it shows 11 tests (DR-4, DR-8); review AC-1 to AC-14.

## Design review coverage

| Finding | Tasks |
|---|---|
| DR-1 | T-5 |
| DR-2 | T-4 |
| DR-3 | T-3 |
| DR-4 | T-1, T-6, T-7 |
| DR-5 | T-3 |
| DR-6 | T-5 |
| DR-7 | T-5 |
| DR-8 | T-1, T-6, T-7 |

## Execution sequence

`T-1 -> T-2 -> T-3 -> T-4 -> T-5 -> T-6 -> T-7`

The chain is essentially linear.

## Blocked tasks

| Task | Blocked by |
|---|---|
| T-1 | Feature branch; first dependency download (unchecked) |
| T-2 | T-1 |
| T-3 | T-2 |
| T-4 | T-3 |
| T-5 | T-3, T-4 |
| T-6 | T-5; its verification also needs human approval to push |
| T-7 | T-5, T-6; the Pull Request also needs human approval to push |

## Milestones

| Milestone | Tasks | Reached when |
|---|---|---|
| M1: Project builds | T-1, T-2 | Sample definitions compile |
| M2: Definitions validated | T-3 | Tests 5-8 pass |
| M3: Works locally | T-4, T-5 | 11 tests pass and both commands work |
| M4: Ready for review | T-6, T-7 | CI is green and the Pull Request is ready |

## Key risks

| Risk | Mitigation |
|---|---|
| Maven commands or exit codes behave differently between shells (not yet run) | Verify both shells in T-5 |
| Output differs between Windows and Linux | UTF-8, LF and `.gitattributes`; check both in T-6 and T-7 |
| `docs/api.md` goes stale after a renderer change | Regenerate with `generate`; test 11 catches it |
| A new API class is not registered | Accepted limitation; state it in the README |

## Notes

- `README.md` is included at the human's request. It is not listed in `requirements.md` or in the architecture's project structure.
- `.claude/` was untracked when planning started, so stage files by name unless it is meant to be committed.
