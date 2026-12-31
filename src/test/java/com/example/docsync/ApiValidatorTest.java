package com.example.docsync;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employee.EmployeeApi;
import java.util.List;
import org.junit.jupiter.api.Test;

class ApiValidatorTest {

    @Test
    void blankOrOmittedDescriptionFailsAndSampleApiPasses() {
        List<ApiReader.Endpoint> sample = ApiReader.read(List.of(EmployeeApi.class));
        assertEquals(List.of(
                "GET /employees",
                "POST /employees",
                "GET /employees/{id}",
                "PUT /employees/{id}",
                "DELETE /employees/{id}"),
                sample.stream().map(e -> e.method() + " " + e.path()).toList());
        assertEquals(List.of(), ApiValidator.validate(sample));

        assertEquals(List.of(
                "GET /blank (BlankDescription.blank): [FR-5a] description is missing or blank",
                "GET /omitted (BlankDescription.omitted): [FR-5a] description is missing or blank"),
                violations(InvalidFixtures.BlankDescription.class));
    }

    @Test
    void duplicateMethodAndPathFails() {
        assertEquals(List.of(
                "GET /things (Duplicate.first, Duplicate.second): [FR-5b] duplicate method and path"),
                violations(InvalidFixtures.Duplicate.class));
    }

    @Test
    void placeholderAndPathParameterMismatchesFail() {
        assertEquals(List.of(
                "GET /a/{id} (Placeholders.noParam): [FR-5c] placeholder 'id' has no path parameter",
                "GET /b (Placeholders.noPlaceholder): [FR-5c] path parameter 'id' has no placeholder",
                "GET /c/{id}/{id} (Placeholders.repeatedPlaceholder): "
                        + "[FR-5c] placeholder 'id' is repeated",
                "GET /d/{id} (Placeholders.repeatedParam): [FR-5c] path parameter 'id' is repeated",
                "GET /e/{id (Placeholders.unclosedBrace): [FR-5c] unbalanced braces in path",
                "GET /f/{} (Placeholders.emptyBraces): [FR-5c] empty braces in path",
                "GET /g/id} (Placeholders.unopenedBrace): [FR-5c] unbalanced braces in path"),
                violations(InvalidFixtures.Placeholders.class));
    }

    /** Every supported scalar type, primitive and wrapper. */
    private record AllScalars(String text,
            byte b, short s, int i, long l, float f, double d, boolean flag,
            Byte boxedByte, Short boxedShort, Integer boxedInt, Long boxedLong,
            Float boxedFloat, Double boxedDouble, Boolean boxedFlag) {
    }

    private interface AllScalarsApi {
        @ApiEndpoint(method = HttpMethod.GET, path = "/scalars", description = "d", status = 200,
            request = AllScalars.class, response = AllScalars.class)
        void scalars();
    }

    @Test
    void missingStatusAndUnsupportedDtoTypesFail() {
        assertEquals(List.of(), violations(AllScalarsApi.class));
        assertEquals(List.of("GET /none (NoStatus.none): [FR-5d] no status code"),
                violations(InvalidFixtures.NoStatus.class));

        List<String> expected = List.of(
                "GET /nested (UnsupportedTypes.nested): [FR-5e] response NestedList: "
                        + "field 'items.flats' has unsupported type ",
                "GET /nonrecord (UnsupportedTypes.nonRecord): [FR-5e] request String: "
                        + "java.lang.String is not a record",
                "GET /raw (UnsupportedTypes.raw): [FR-5e] response RawList: "
                        + "field 'items' has unsupported type ",
                "GET /record (UnsupportedTypes.record): [FR-5e] response NestedRecord: "
                        + "field 'flat' has unsupported type ",
                "GET /recursive (UnsupportedTypes.recursive): [FR-5e] response Recursive: "
                        + "field 'children.children' has unsupported type ",
                "GET /strings (UnsupportedTypes.strings): [FR-5e] response StringList: "
                        + "field 'tags' has unsupported type java.util.List<java.lang.String>");
        List<String> actual = violations(InvalidFixtures.UnsupportedTypes.class);
        assertEquals(expected.size(), actual.size(), actual.toString());
        for (int i = 0; i < expected.size(); i++) {
            assertTrue(actual.get(i).startsWith(expected.get(i)), actual.get(i));
        }
    }

    private static List<String> violations(Class<?> apiClass) {
        return ApiValidator.validate(ApiReader.read(List.of(apiClass)));
    }
}
