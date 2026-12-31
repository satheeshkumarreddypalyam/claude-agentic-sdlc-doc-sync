# ADS-002 Code Review (SDLC Step 6)

Branch: `feature/ads-002-documentation-sync`

## Summary

An independent code review was followed by test-only fixes and an independent re-review by the `qa-release-reviewer` agent.

- The original review was read-only (nothing was built or run). It found no production code defects and three Low-severity test coverage gaps: CR-1, CR-2 and CR-3.
- The human approved all three findings and test-only fixes for them.
- The re-review found all three resolved and raised one new Low-severity observation.
- The human approved the re-review, closed CR-1 to CR-3 and accepted the observation for Step 7.

**No High or Medium findings remain.**

| ID | Severity | Topic | Status |
|----|----------|-------|--------|
| CR-1 | Low | Supported scalar types not fully tested | Closed |
| CR-2 | Low | Status code sorting not tested | Closed |
| CR-3 | Low | Invalid definitions not tested in `check` mode | Closed |
| Observation | Low | Unsupported single-value DTO types not tested | Accepted for Step 7 |

The test changes are in the working tree and were uncommitted when this document was written. No production code was changed for these findings.

## Findings

Test paths are under `src/test/java/com/example/docsync/`.

### CR-1: Supported scalar types not fully tested

- **Original severity:** Low
- **Description:** Most supported types were never tested. Removing `float` or `short` support would have left all 11 tests passing. Related requirements: FR-3, FR-5e.
- **Affected files:** `ApiValidatorTest.java`; code under test: `DtoTypes.SCALARS`, `MarkdownRenderer.typeName`.
- **Test-only resolution:** Added the `AllScalars` record, with all 15 supported types (`String`, seven primitives and seven wrappers), used as both request and response DTO. `missingStatusAndUnsupportedDtoTypesFail` now asserts that it produces no violations (`ApiValidatorTest.java:51-66`). The supported type rules are unchanged. The original recommendation to optionally render every parameter type was not part of the approved scope and was not done.
- **Re-review result:** Resolved. By code reading, removing any of the 15 types from the supported set would make the assertion fail. Limit: scalar types are not separately tested inside a `List<R>` element, which uses the same `isScalar` check.
- **Final status:** Closed

### CR-2: Status code sorting not tested

- **Original severity:** Low
- **Description:** Every example already declared its status codes in order, so sorting was untested. Related requirement: NFR-1.
- **Affected files:** `MarkdownRendererTest.java`; code under test: `ApiReader.toEndpoint`.
- **Test-only resolution:** `documentsEverySampleEndpointDeterministically` now renders an endpoint declaring `{404, 200, 201}` and asserts the output lists 200, 201, 404 (`MarkdownRendererTest.java:141-151`).
- **Re-review result:** Resolved. By code reading, the assertion would fail if status codes were not sorted.
- **Final status:** Closed

### CR-3: Invalid definitions not tested in `check` mode

- **Original severity:** Low
- **Description:** Invalid definitions were tested with `generate` only, so `check` could have lost validation unnoticed. Related requirements: FR-5, NFR-2.
- **Affected files:** `ApiDocsCliTest.java`; code under test: `ApiDocsCli.run`.
- **Test-only resolution:** `invalidGenerateLeavesTheFileUnchanged` now also runs `check` and asserts exit code 1, the validation message with rule `[FR-5d]`, no "is out of date" drift message and unchanged document content (`ApiDocsCliTest.java:105-111`).
- **Re-review result:** Resolved. By code reading, the assertions would fail if `check` skipped validation.
- **Final status:** Closed

## Accepted observation (carried to Step 7)

- **Severity:** Low
- **Description:** No test rejects an unsupported single-value DTO field type such as `char`, `BigDecimal` or an enum (`ApiValidatorTest.java:70-87` covers other unsupported cases). Wrongly adding one of these to the supported set in `DtoTypes` would not be caught by the tests reviewed, although FR-5e makes other types unsupported.
- **Decision:** Accepted by the human. Add it to the Step 7 verification gap list. No tests are added and the implementation scope is not expanded at this stage.

## Verification evidence

### Maven result

The `java-developer` agent ran `mvn -B verify`: BUILD SUCCESS, **11 tests passed, zero failures**, zero errors, zero skipped. It found the test additions already present in the working tree and verified them without editing.

| Test class | Tests | Failures | Errors | Skipped |
|------------|-------|----------|--------|---------|
| `ApiDocsCliTest` | 6 | 0 | 0 | 0 |
| `ApiValidatorTest` | 4 | 0 | 0 | 0 |
| `MarkdownRendererTest` | 1 | 0 | 0 | 0 |

### Reviewed by the reviewer

- Source code, test changes and their diff, by reading.
- Existing reports in `target/surefire-reports`, which are newer than the three modified test files and show the counts above.

### Not run or checked by the reviewer

- Maven was not rerun; the test result above comes from the developer's run and its reports.
- No production code was mutated, so the statements that assertions would catch regressions are based on code reading only.
- `generate` and `check` were not run from the command line.
- GitHub Actions CI results were not checked.
