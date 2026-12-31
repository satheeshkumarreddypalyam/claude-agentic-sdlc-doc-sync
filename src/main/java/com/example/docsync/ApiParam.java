package com.example.docsync;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target({})
public @interface ApiParam {
    String name();

    ParamIn in();

    ParamType type();

    boolean required();
}
