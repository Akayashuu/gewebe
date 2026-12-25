package io.github.akayashuu.marquetry.view;

import java.util.HashSet;
import java.util.Set;

/** A key pressed or released, with the ones held at the same time. */
public record Press(Key key, String word, Set<Modifier> held) {
    /** No key at all. */
    public static final Press NONE = new Press(Key.OTHER, "", Set.of());

    /** Copies the held keys. */
    public Press {
        held = Set.copyOf(held);
    }

    /** A key alone. */
    public static Press of(Key key) {
        return new Press(key, key.word(), Set.of());
    }

    /** The key that writes a character. */
    public static Press of(String character) {
        return new Press(Key.OTHER, character, Set.of());
    }

    /** The same key while holding another one. */
    public Press with(Modifier modifier) {
        Set<Modifier> all = new HashSet<>(held);
        all.add(modifier);
        return new Press(key, word, all);
    }

    /** Whether this key was held. */
    public boolean holds(Modifier modifier) {
        return held.contains(modifier);
    }
}
