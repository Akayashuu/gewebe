package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.dom.Element;
import java.util.function.Predicate;

record Weighed(Predicate<Element> test, int weight) {
    static final int TAG = 1;
    static final int CLASS = 100;
    static final int ID = 10_000;

    Weighed and(Weighed other) {
        return new Weighed(test.and(other.test), weight + other.weight);
    }
}
