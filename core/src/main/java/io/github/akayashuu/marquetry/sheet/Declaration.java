package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Value;
import java.util.List;

sealed interface Declaration {
    record Variable(String name, String written) implements Declaration {}

    sealed interface Setting extends Declaration {
        Property property();
    }

    record Known(Property property, Value value) implements Setting {}

    record Relative(Property property, String written) implements Setting {}

    record Adjustment(Longhand longhand, String written) implements Setting {
        @Override
        public Property property() {
            return longhand.property();
        }
    }

    record Block(List<Declaration> usual, List<Declaration> important) {
        public Block {
            usual = List.copyOf(usual);
            important = List.copyOf(important);
        }
    }
}
