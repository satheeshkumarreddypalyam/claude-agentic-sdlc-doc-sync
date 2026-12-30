package com.example.docsync;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Classifies DTO field types. A DTO is a record of scalars and one-level lists of flat records. */
final class DtoTypes {

    private static final Set<Type> SCALARS = Set.of(
            String.class,
            byte.class, short.class, int.class, long.class, float.class, double.class, boolean.class,
            Byte.class, Short.class, Integer.class, Long.class, Float.class, Double.class,
            Boolean.class);

    private DtoTypes() {
    }

    static boolean isScalar(Type type) {
        return SCALARS.contains(type);
    }

    /** Returns R if the component type is exactly {@code List<R>} and R is a record. */
    static Optional<Class<?>> listElement(RecordComponent component) {
        if (component.getGenericType() instanceof ParameterizedType type
                && type.getRawType() == List.class
                && type.getActualTypeArguments()[0] instanceof Class<?> element
                && element.isRecord()) {
            return Optional.of(element);
        }
        return Optional.empty();
    }

    /** Returns why the DTO is unsupported; an empty list means it is supported. */
    static List<String> problems(Class<?> dto) {
        if (!dto.isRecord()) {
            return List.of(dto.getTypeName() + " is not a record");
        }
        List<String> problems = new ArrayList<>();
        for (RecordComponent component : dto.getRecordComponents()) {
            if (isScalar(component.getGenericType())) {
                continue;
            }
            Optional<Class<?>> element = listElement(component);
            if (element.isEmpty()) {
                problems.add(unsupported(component.getName(), component));
                continue;
            }
            // Only scalars are allowed here, so there is no recursion beyond one level.
            for (RecordComponent inner : element.get().getRecordComponents()) {
                if (!isScalar(inner.getGenericType())) {
                    problems.add(unsupported(component.getName() + "." + inner.getName(), inner));
                }
            }
        }
        return problems;
    }

    private static String unsupported(String field, RecordComponent component) {
        return "field '" + field + "' has unsupported type "
                + component.getGenericType().getTypeName();
    }
}
