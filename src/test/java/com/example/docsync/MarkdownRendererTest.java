package com.example.docsync;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.example.employee.EmployeeApi;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class MarkdownRendererTest {

    private static final String EMPLOYEE_RESPONSE = """
            ### Response: `EmployeeResponse`

            | Field | Type |
            |---|---|
            | `id` | `long` |
            | `firstName` | `String` |
            | `lastName` | `String` |
            | `email` | `String` |
            | `department` | `String` |
            | `active` | `boolean` |
            | `skills` | `List<Skill>` |

            #### `Skill`

            | Field | Type |
            |---|---|
            | `name` | `String` |
            | `yearsOfExperience` | `int` |
            """;

    private static final String ID_PARAMETER = """
            ### Parameters

            | Name | In | Type | Required |
            |---|---|---|---|
            | `id` | path | `long` | yes |
            """;

    @Test
    void documentsEverySampleEndpointDeterministically() {
        String document = renderSample();

        // AC-2: two separate reads and renders give the same bytes, with LF endings only.
        assertArrayEquals(document.getBytes(StandardCharsets.UTF_8),
                renderSample().getBytes(StandardCharsets.UTF_8));
        assertFalse(document.contains("\r"));
        assertTrue(document.endsWith("\n") && !document.endsWith("\n\n"));

        // AC-1: five sections in order, each with every FR-3 item.
        List<String> parts = Arrays.stream(document.split("(?m)^(?=## )"))
                .map(String::strip)
                .toList();
        assertEquals(6, parts.size(), document);
        assertEquals("# API Documentation\n\n"
                + "Generated from the API annotations. Do not edit by hand.", parts.get(0));

        assertEquals("""
                ## `GET /employees`

                List employees

                ### Parameters

                | Name | In | Type | Required |
                |---|---|---|---|
                | `department` | query | `String` | no |
                | `active` | query | `boolean` | no |

                ### Request: none

                """
                + EMPLOYEE_RESPONSE.replace("Response: ", "Response: list of ")
                + "\n### Status codes\n\n- 200", parts.get(1));

        assertEquals("""
                ## `POST /employees`

                Create an employee

                ### Parameters

                None

                ### Request: `CreateEmployeeRequest`

                | Field | Type |
                |---|---|
                | `firstName` | `String` |
                | `lastName` | `String` |
                | `email` | `String` |
                | `department` | `String` |

                """
                + EMPLOYEE_RESPONSE
                + "\n### Status codes\n\n- 201\n- 400", parts.get(2));

        assertContains(parts.get(3),
                "## `GET /employees/{id}`\n\nGet one employee\n",
                ID_PARAMETER,
                "### Request: none\n",
                EMPLOYEE_RESPONSE,
                "### Status codes\n\n- 200\n- 404");
        assertContains(parts.get(4),
                "## `PUT /employees/{id}`\n\nUpdate an employee\n",
                ID_PARAMETER,
                """
                ### Request: `UpdateEmployeeRequest`

                | Field | Type |
                |---|---|
                | `firstName` | `String` |
                | `lastName` | `String` |
                | `email` | `String` |
                | `department` | `String` |
                | `active` | `boolean` |
                """,
                EMPLOYEE_RESPONSE,
                "### Status codes\n\n- 200\n- 400\n- 404");
        assertContains(parts.get(5),
                "## `DELETE /employees/{id}`\n\nDelete an employee\n",
                ID_PARAMETER,
                "### Request: none\n",
                "### Response: none\n",
                "### Status codes\n\n- 204\n- 404");

        // Descriptions are escaped and kept on one line; a list with no response type is "none".
        String escaped = MarkdownRenderer.render(List.of(new ApiReader.Endpoint(
                HttpMethod.GET, "/x", "a | b\r\n<c> & d", List.of(),
                void.class, void.class, true, List.of(200), "X.x")));
        assertContains(escaped,
                "\na \\| b &lt;c&gt; &amp; d\n",
                "### Response: none\n");
        assertFalse(escaped.contains("\r"));

        // Status codes declared out of order are listed in ascending order.
        assertContains(
                MarkdownRenderer.render(ApiReader.read(List.of(UnorderedStatusApi.class))),
                "### Status codes\n\n- 200\n- 201\n- 404\n");
    }

    private interface UnorderedStatusApi {
        @ApiEndpoint(method = HttpMethod.GET, path = "/x", description = "d",
            status = {404, 200, 201})
        void unordered();
    }

    private static String renderSample() {
        return MarkdownRenderer.render(ApiReader.read(List.of(EmployeeApi.class)));
    }

    private static void assertContains(String actual, String... expected) {
        for (String part : expected) {
            assertTrue(actual.contains(part), () -> "missing:\n" + part + "\nin:\n" + actual);
        }
    }
}
