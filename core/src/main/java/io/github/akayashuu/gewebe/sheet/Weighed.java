package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.dom.Element;
import java.util.function.Predicate;

record Weighed(Predicate<Element> test, Predicate<Sign> sieve, int weight) {
    static final int TAG = 1;
    static final int CLASS = 100;
    static final int ID = 10_000;

    Weighed(Predicate<Element> test, int weight) {
        this(test, sign -> true, weight);
    }

    Weighed and(Weighed other) {
        return new Weighed(test.and(other.test), sieve.and(other.sieve), weight + other.weight);
    }
}
