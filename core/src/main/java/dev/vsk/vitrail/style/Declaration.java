package dev.vsk.vitrail.style;

sealed interface Declaration {
    record Variable(String name, String written) implements Declaration {}

    sealed interface Decision extends Declaration {
        Property property();
    }

    record Known(Property property, Value value) implements Decision {}

    record Relative(Property property, String written) implements Decision {}
}
