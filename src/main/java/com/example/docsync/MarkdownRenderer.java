package com.example.docsync;

import com.example.docsync.ApiReader.Endpoint;
import java.lang.reflect.RecordComponent;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Renders validated endpoints as one Markdown document in memory, keeping their order.
 * Lines end with an explicit LF, so the output is the same on every platform.
 */
final class MarkdownRenderer {

    private MarkdownRenderer() {
    }

    static String render(List<Endpoint> endpoints) {
        StringBuilder out = new StringBuilder("# API Documentation\n\n"
                + "Generated from the API annotations. Do not edit by hand.\n");
        for (Endpoint endpoint : endpoints) {
            out.append("\n## `").append(endpoint.method()).append(' ')
                    .append(singleLine(endpoint.path())).append("`\n\n")
                    .append(text(endpoint.description())).append('\n');
            parameters(out, endpoint.params());
            body(out, "Request", endpoint.request(), false);
            body(out, "Response", endpoint.response(), endpoint.responseList());
            out.append("\n### Status codes\n\n");
            endpoint.status().forEach(code -> out.append("- ").append(code).append('\n'));
        }
        return out.toString();
    }

    private static void parameters(StringBuilder out, List<ApiParam> params) {
        out.append("\n### Parameters\n\n");
        if (params.isEmpty()) {
            out.append("None\n");
            return;
        }
        out.append("| Name | In | Type | Required |\n|---|---|---|---|\n");
        for (ApiParam param : params) {
            out.append("| `").append(cell(param.name()))
                    .append("` | ").append(param.in() == ParamIn.PATH ? "path" : "query")
                    .append(" | `").append(typeName(param.type()))
                    .append("` | ").append(param.required() ? "yes" : "no")
                    .append(" |\n");
        }
    }

    private static void body(StringBuilder out, String role, Class<?> dto, boolean list) {
        out.append("\n### ").append(role).append(": ");
        if (dto == void.class) {
            out.append("none\n");
            return;
        }
        out.append(list ? "list of `" : "`").append(dto.getSimpleName()).append("`\n\n");
        fieldTable(out, dto);

        Set<Class<?>> elements = new LinkedHashSet<>();
        for (RecordComponent component : dto.getRecordComponents()) {
            DtoTypes.listElement(component).ifPresent(elements::add);
        }
        for (Class<?> element : elements) {
            out.append("\n#### `").append(element.getSimpleName()).append("`\n\n");
            fieldTable(out, element);
        }
    }

    private static void fieldTable(StringBuilder out, Class<?> record) {
        RecordComponent[] components = record.getRecordComponents();
        if (components.length == 0) {
            out.append("No fields.\n");
            return;
        }
        out.append("| Field | Type |\n|---|---|\n");
        for (RecordComponent component : components) {
            String type = DtoTypes.listElement(component)
                    .map(element -> "List<" + element.getSimpleName() + ">")
                    .orElseGet(() -> component.getType().getSimpleName());
            out.append("| `").append(component.getName()).append("` | `")
                    .append(type).append("` |\n");
        }
    }

    private static String typeName(ParamType type) {
        return switch (type) {
            case STRING -> "String";
            case BYTE -> "byte";
            case SHORT -> "short";
            case INT -> "int";
            case LONG -> "long";
            case FLOAT -> "float";
            case DOUBLE -> "double";
            case BOOLEAN -> "boolean";
        };
    }

    private static String singleLine(String value) {
        return value.replaceAll("\\R+", " ");
    }

    private static String cell(String value) {
        return singleLine(value).replace("|", "\\|");
    }

    /** Escapes prose so it cannot be read as HTML or a table. The ampersand must go first. */
    private static String text(String value) {
        return cell(value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"));
    }
}
