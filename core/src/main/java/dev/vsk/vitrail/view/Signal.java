package dev.vsk.vitrail.view;

/** What can happen to an element. */
public enum Signal {
    /** Pressed and released with the main button, or activated from the keyboard. */
    CLICK,
    /** Pressed with the second button. */
    CONTEXT,
    /** Pressed, then followed while the pointer moves. */
    DRAG,
    /** The pointer came over it. */
    ENTER,
    /** The pointer left it. */
    LEAVE,
    /** The keyboard now writes to it. */
    FOCUS,
    /** The keyboard no longer writes to it. */
    BLUR,
    /** Its value changed while typing. */
    INPUT,
    /** Its value was confirmed. */
    CHANGE
}
