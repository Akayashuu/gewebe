package io.github.akayashuu.marquetry.view;

import java.util.Arrays;
import java.util.Optional;

/** A key that does something else than writing a character, and its usual name in scripts. */
public enum Key {
    /** Removes the character before. */
    BACKSPACE("Backspace"),
    /** Removes the character after. */
    DELETE("Delete"),
    /** Goes one character back. */
    LEFT("ArrowLeft"),
    /** Goes one character forward. */
    RIGHT("ArrowRight"),
    /** Goes one line back. */
    UP("ArrowUp"),
    /** Goes one line forward. */
    DOWN("ArrowDown"),
    /** Goes to the start. */
    HOME("Home"),
    /** Goes to the end. */
    END("End"),
    /** Goes one screen back. */
    PAGE_UP("PageUp"),
    /** Goes one screen forward. */
    PAGE_DOWN("PageDown"),
    /** Confirms. */
    ENTER("Enter"),
    /** Goes to the next element. */
    TAB("Tab"),
    /** Gives up. */
    ESCAPE("Escape"),
    /** Any other key. */
    OTHER("");

    private final String word;

    Key(String word) {
        this.word = word;
    }

    /** The name of the key in scripts. */
    public String word() {
        return word;
    }

    /** The key with this name in scripts. */
    public static Optional<Key> named(String word) {
        return Arrays.stream(values()).filter(key -> key.word.equals(word)).findFirst();
    }
}
