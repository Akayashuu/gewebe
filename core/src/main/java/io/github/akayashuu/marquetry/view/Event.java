package io.github.akayashuu.marquetry.view;

import io.github.akayashuu.marquetry.dom.Element;
import io.github.akayashuu.marquetry.geometry.Point;

/** Something that happened to an element, and what caused it. */
public final class Event {
    private final Signal signal;
    private final Element element;
    private final Cause cause;
    private boolean refused;

    /** Where the pointer is, where that is in the element from 0 to 1, and what was used. */
    public record Cause(Point at, Point share, Tool tool) {}

    /** The button, the key and the distance of the wheel, whichever matters. */
    public record Tool(Button button, Press press, Point turned) {
        /** Nothing but the main button. */
        public static final Tool NONE = new Tool(Button.MAIN, Press.NONE, Point.ZERO);
    }

    Event(Signal signal, Element element, Cause cause) {
        this.signal = signal;
        this.element = element;
        this.cause = cause;
    }

    /** What happened. */
    public Signal signal() {
        return signal;
    }

    /** The deepest element it happened to. */
    public Element element() {
        return element;
    }

    /** What caused it. */
    public Cause cause() {
        return cause;
    }

    /** Stops what usually follows, such as writing the character or ticking the box. */
    public void refuse() {
        refused = true;
    }

    /** Whether what usually follows was stopped. */
    public boolean refused() {
        return refused;
    }
}
