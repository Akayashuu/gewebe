package io.github.akayashuu.marquetry.view;

/** What can happen to an element. */
public enum Signal {
    /** Pressed and released with the main button, or activated from the keyboard. */
    CLICK(Reach.CLIMBS),
    /** Clicked twice in a row. */
    DOUBLE_CLICK(Reach.CLIMBS),
    /** Pressed with the second button. */
    CONTEXT(Reach.CLIMBS),
    /** A button of the pointer goes down. */
    PRESS(Reach.CLIMBS),
    /** A button of the pointer goes up. */
    RELEASE(Reach.CLIMBS),
    /** The pointer moves over it. */
    MOVE(Reach.CLIMBS),
    /** Pressed, then followed while the pointer moves. */
    DRAG(Reach.CLIMBS),
    /** The pointer came over it. */
    ENTER(Reach.STAYS),
    /** The pointer left it. */
    LEAVE(Reach.STAYS),
    /** The wheel turns over it. */
    WHEEL(Reach.CLIMBS),
    /** Its content was scrolled. */
    SCROLL(Reach.STAYS),
    /** A key goes down. */
    KEY_DOWN(Reach.CLIMBS),
    /** A key goes up. */
    KEY_UP(Reach.CLIMBS),
    /** The keyboard now writes to it. */
    FOCUS(Reach.STAYS),
    /** The keyboard no longer writes to it. */
    BLUR(Reach.STAYS),
    /** Its value is changing. */
    INPUT(Reach.CLIMBS),
    /** Its value was confirmed. */
    CHANGE(Reach.CLIMBS),
    /** A form was sent. */
    SUBMIT(Reach.CLIMBS),
    /** Its hidden content was opened or closed. */
    TOGGLE(Reach.STAYS),
    /** One of its transitions ended. */
    TRANSITION_END(Reach.CLIMBS),
    /** One of its animations ended. */
    ANIMATION_END(Reach.CLIMBS),
    /** The size of the interface changed. */
    RESIZE(Reach.STAYS);

    private enum Reach {
        CLIMBS,
        STAYS
    }

    private final Reach reach;

    Signal(Reach reach) {
        this.reach = reach;
    }

    /** Whether the elements around hear it too. */
    public boolean climbs() {
        return reach == Reach.CLIMBS;
    }
}
