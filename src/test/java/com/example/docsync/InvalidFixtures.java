package com.example.docsync;

import static com.example.docsync.HttpMethod.GET;
import static com.example.docsync.HttpMethod.POST;
import static com.example.docsync.ParamIn.PATH;
import static com.example.docsync.ParamType.LONG;

import java.util.List;

/** API definitions that each break one validation rule. */
final class InvalidFixtures {

    private InvalidFixtures() {
    }

    interface BlankDescription {
        @ApiEndpoint(method = GET, path = "/blank", description = "  ", status = 200)
        void blank();

        @ApiEndpoint(method = GET, path = "/omitted", status = 200)
        void omitted();
    }

    interface Duplicate {
        @ApiEndpoint(method = GET, path = "/things", description = "d", status = 200)
        void first();

        @ApiEndpoint(method = GET, path = "/things", description = "d", status = 200)
        void second();

        @ApiEndpoint(method = POST, path = "/things", description = "d", status = 201)
        void otherMethod();
    }

    interface Placeholders {
        @ApiEndpoint(method = GET, path = "/a/{id}", description = "d", status = 200)
        void noParam();

        @ApiEndpoint(method = GET, path = "/b", description = "d", status = 200,
            params = @ApiParam(name = "id", in = PATH, type = LONG, required = true))
        void noPlaceholder();

        @ApiEndpoint(method = GET, path = "/c/{id}/{id}", description = "d", status = 200,
            params = @ApiParam(name = "id", in = PATH, type = LONG, required = true))
        void repeatedPlaceholder();

        @ApiEndpoint(method = GET, path = "/d/{id}", description = "d", status = 200,
            params = {
                @ApiParam(name = "id", in = PATH, type = LONG, required = true),
                @ApiParam(name = "id", in = PATH, type = LONG, required = true)})
        void repeatedParam();

        @ApiEndpoint(method = GET, path = "/e/{id", description = "d", status = 200)
        void unclosedBrace();

        @ApiEndpoint(method = GET, path = "/f/{}", description = "d", status = 200)
        void emptyBraces();

        @ApiEndpoint(method = GET, path = "/g/id}", description = "d", status = 200)
        void unopenedBrace();
    }

    interface NoStatus {
        @ApiEndpoint(method = GET, path = "/none", description = "d")
        void none();
    }

    record Flat(String name) {
    }

    record Inner(List<Flat> flats) {
    }

    record NestedList(List<Inner> items) {
    }

    record StringList(List<String> tags) {
    }

    @SuppressWarnings("rawtypes")
    record RawList(List items) {
    }

    record Recursive(List<Recursive> children) {
    }

    record NestedRecord(Flat flat) {
    }

    interface UnsupportedTypes {
        @ApiEndpoint(method = GET, path = "/nested", description = "d", status = 200,
            response = NestedList.class)
        void nested();

        @ApiEndpoint(method = GET, path = "/nonrecord", description = "d", status = 200,
            request = String.class)
        void nonRecord();

        @ApiEndpoint(method = GET, path = "/raw", description = "d", status = 200,
            response = RawList.class)
        void raw();

        @ApiEndpoint(method = GET, path = "/record", description = "d", status = 200,
            response = NestedRecord.class)
        void record();

        @ApiEndpoint(method = GET, path = "/recursive", description = "d", status = 200,
            response = Recursive.class)
        void recursive();

        @ApiEndpoint(method = GET, path = "/strings", description = "d", status = 200,
            response = StringList.class)
        void strings();
    }
}
