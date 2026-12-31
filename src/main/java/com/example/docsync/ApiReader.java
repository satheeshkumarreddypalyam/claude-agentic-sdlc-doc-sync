package com.example.docsync;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** Reads the annotated endpoints of the supplied API classes. There is no classpath scanning. */
final class ApiReader {

    record Endpoint(HttpMethod method, String path, String description, List<ApiParam> params,
            Class<?> request, Class<?> response, boolean responseList,
            List<Integer> status, String source) {
    }

    // getDeclaredMethods() has no guaranteed order; the signature breaks ties between duplicates.
    private static final Comparator<Method> ORDER = Comparator
            .comparing((Method m) -> m.getAnnotation(ApiEndpoint.class).path())
            .thenComparing(m -> m.getAnnotation(ApiEndpoint.class).method())
            .thenComparing(Method::toString);

    private ApiReader() {
    }

    static List<Endpoint> read(List<Class<?>> apiClasses) {
        return apiClasses.stream()
                .flatMap(type -> Arrays.stream(type.getDeclaredMethods()))
                .filter(m -> !m.isBridge() && m.isAnnotationPresent(ApiEndpoint.class))
                .sorted(ORDER)
                .map(ApiReader::toEndpoint)
                .toList();
    }

    private static Endpoint toEndpoint(Method method) {
        ApiEndpoint api = method.getAnnotation(ApiEndpoint.class);
        return new Endpoint(api.method(), api.path(), api.description(), List.of(api.params()),
                api.request(), api.response(), api.responseList(),
                Arrays.stream(api.status()).sorted().boxed().toList(),
                method.getDeclaringClass().getSimpleName() + "." + method.getName());
    }
}
