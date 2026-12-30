package com.example.docsync;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface ApiEndpoint {
    HttpMethod method();

    String path();

    String description() default "";

    ApiParam[] params() default {};

    Class<?> request() default void.class;

    Class<?> response() default void.class;

    boolean responseList() default false;

    int[] status() default {};
}
