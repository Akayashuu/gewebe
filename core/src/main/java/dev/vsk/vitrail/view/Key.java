package dev.vsk.vitrail.view;

/** A key that does something else than writing a character. */
public enum Key {
    /** Removes the character before. */
    BACKSPACE,
    /** Removes the character after. */
    DELETE,
    /** Goes one character back. */
    LEFT,
    /** Goes one character forward. */
    RIGHT,
    /** Goes to the start. */
    HOME,
    /** Goes to the end. */
    END,
    /** Confirms. */
    ENTER,
    /** Goes to the next element. */
    TAB
}
