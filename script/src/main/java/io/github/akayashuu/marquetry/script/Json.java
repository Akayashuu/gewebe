package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A value a script and the program can hand to each other. */
public sealed interface Json {
    /** Words. */
    record Text(String value) implements Json {
        @Override
        public String text() {
            return value;
        }
    }

    /** A number. */
    record Numeric(double value) implements Json {
        @Override
        public double number() {
            return value;
        }

        @Override
        public String text() {
            return JsonWriter.write(this);
        }
    }

    /** Nothing, true or false. */
    enum Literal implements Json {
        /** No value. */
        NOTHING,
        /** Yes. */
        TRUE,
        /** No. */
        FALSE
    }

    /** Values one after the other. */
    record Many(List<Json> all) implements Json {
        /** Copies the values. */
        public Many {
            all = List.copyOf(all);
        }

        @Override
        public List<Json> list() {
            return all;
        }
    }

    /** Values with a name. */
    record Fields(Map<String, Json> all) implements Json {
        /** Copies the values. */
        public Fields {
            all = Map.copyOf(all);
        }

        @Override
        public Optional<Json> field(String name) {
            return Optional.ofNullable(all.get(name));
        }
    }

    /** Words as a value. */
    static Json of(String words) {
        return new Text(words);
    }

    /** A number as a value. */
    static Json of(double number) {
        return new Numeric(number);
    }

    /** Yes or no as a value. */
    static Json of(boolean yes) {
        return yes ? Literal.TRUE : Literal.FALSE;
    }

    /** Several values as one. */
    static Json of(List<? extends Json> values) {
        return new Many(List.copyOf(values));
    }

    /** Named values as one. */
    static Json of(Map<String, Json> values) {
        return new Fields(values);
    }

    /** Reads a value written in JSON. */
    static Json parse(String text) throws SyntaxException {
        return new JsonReader(text).whole();
    }

    /** The value written in JSON. */
    default String written() {
        return JsonWriter.write(this);
    }

    /** The words, or none when it holds something else. */
    default String text() {
        return "";
    }

    /** The number, or 0 when it holds something else. */
    default double number() {
        return 0;
    }

    /** Whether it is true. */
    default boolean yes() {
        return this == Literal.TRUE;
    }

    /** The values one after the other, or none when it holds something else. */
    default List<Json> list() {
        return List.of();
    }

    /** The value with this name. */
    default Optional<Json> field(String name) {
        return Optional.empty();
    }
}
