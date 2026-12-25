package io.github.akayashuu.marquetry.dom;

/** What the pointer or the keyboard is doing with an element. */
public enum State {
    /** The pointer is over it. */
    HOVER,
    /** The pointer is held down on it. */
    ACTIVE,
    /** The keyboard writes to it. */
    FOCUS,
    /** The keyboard brought the focus there. */
    FOCUS_VISIBLE,
    /** Its list of choices is open. */
    OPEN
}
