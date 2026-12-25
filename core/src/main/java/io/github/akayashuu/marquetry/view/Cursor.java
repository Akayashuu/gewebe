package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.style.Keyword;

/** The look of the pointer. */
public enum Cursor {
    /** The usual arrow. */
    ARROW,
    /** A hand, over what can be clicked. */
    HAND,
    /** A bar, over what can be written. */
    BAR,
    /** A refusal. */
    REFUSAL;

    static Cursor of(Keyword wanted) {
        if (wanted == Keyword.POINTER || wanted == Keyword.GRAB) {
            return HAND;
        }
        if (wanted == Keyword.TEXT) {
            return BAR;
        }
        return wanted == Keyword.NOT_ALLOWED ? REFUSAL : ARROW;
    }
}
