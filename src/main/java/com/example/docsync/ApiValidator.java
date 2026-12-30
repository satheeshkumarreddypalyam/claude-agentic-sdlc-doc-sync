package com.example.docsync;

import com.example.docsync.ApiReader.Endpoint;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Applies FR-5a to FR-5e and returns every violation, each naming the endpoint and rule. */
final class ApiValidator {

    private ApiValidator() {
    }

    static List<String> validate(List<Endpoint> endpoints) {
        List<String> violations = new ArrayList<>();
        Map<String, List<Endpoint>> byRoute = endpoints.stream()
                .collect(Collectors.groupingBy(ApiValidator::route));
        for (Endpoint endpoint : endpoints) {
            String name = route(endpoint) + " (" + endpoint.source() + "): ";
            if (endpoint.description().isBlank()) {
                violations.add(name + "[FR-5a] description is missing or blank");
            }
            List<Endpoint> sameRoute = byRoute.get(route(endpoint));
            if (sameRoute.size() > 1 && sameRoute.get(0) == endpoint) {
                String sources = sameRoute.stream().map(Endpoint::source)
                        .collect(Collectors.joining(", "));
                violations.add(route(endpoint) + " (" + sources
                        + "): [FR-5b] duplicate method and path");
            }
            checkPathParams(endpoint).forEach(p -> violations.add(name + "[FR-5c] " + p));
            if (endpoint.status().isEmpty()) {
                violations.add(name + "[FR-5d] no status code");
            }
            checkDto("request", endpoint.request()).forEach(p -> violations.add(name + p));
            checkDto("response", endpoint.response()).forEach(p -> violations.add(name + p));
        }
        return violations;
    }

    private static String route(Endpoint endpoint) {
        return endpoint.method() + " " + endpoint.path();
    }

    private static List<String> checkDto(String role, Class<?> dto) {
        if (dto == void.class) {
            return List.of();
        }
        return DtoTypes.problems(dto).stream()
                .map(p -> "[FR-5e] " + role + " " + dto.getSimpleName() + ": " + p)
                .toList();
    }

    private static List<String> checkPathParams(Endpoint endpoint) {
        List<String> problems = new ArrayList<>();
        List<String> placeholders = new ArrayList<>();
        String path = endpoint.path();
        boolean unbalanced = false;
        boolean empty = false;
        int open = -1;
        for (int i = 0; i < path.length(); i++) {
            char c = path.charAt(i);
            if (c == '{') {
                unbalanced |= open >= 0;
                open = i;
            } else if (c == '}') {
                if (open < 0) {
                    unbalanced = true;
                } else {
                    String placeholder = path.substring(open + 1, i);
                    if (placeholder.isBlank()) {
                        empty = true;
                    } else {
                        placeholders.add(placeholder);
                    }
                    open = -1;
                }
            }
        }
        if (unbalanced || open >= 0) {
            problems.add("unbalanced braces in path");
        }
        if (empty) {
            problems.add("empty braces in path");
        }

        List<String> params = endpoint.params().stream()
                .filter(p -> p.in() == ParamIn.PATH)
                .map(ApiParam::name)
                .toList();
        repeated(placeholders).forEach(
                n -> problems.add("placeholder '" + n + "' is repeated"));
        repeated(params).forEach(
                n -> problems.add("path parameter '" + n + "' is repeated"));
        new LinkedHashSet<>(placeholders).stream().filter(n -> !params.contains(n)).forEach(
                n -> problems.add("placeholder '" + n + "' has no path parameter"));
        new LinkedHashSet<>(params).stream().filter(n -> !placeholders.contains(n)).forEach(
                n -> problems.add("path parameter '" + n + "' has no placeholder"));
        return problems;
    }

    private static Set<String> repeated(List<String> names) {
        Set<String> seen = new LinkedHashSet<>();
        return names.stream()
                .filter(n -> !seen.add(n))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}
