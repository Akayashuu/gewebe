package io.github.akayashuu.marquetry.dom;

/** The characters held in a field, the caret being where typed ones go. */
public record Selection(int anchor, int caret) {
    /** The very start, with nothing held. */
    public static final Selection START = new Selection(0, 0);

    /** Nothing held, the caret being there. */
    public static Selection at(int caret) {
        return new Selection(caret, caret);
    }

    /** The first place held. */
    public int first() {
        return Math.min(anchor, caret);
    }

    /** The place after the last character held. */
    public int last() {
        return Math.max(anchor, caret);
    }

    /** Whether no character is held. */
    public boolean empty() {
        return anchor == caret;
    }

    /** What happens to the characters held when the caret moves. */
    public enum Hold {
        /** They are held up to the new place. */
        KEEP,
        /** Nothing is held any more. */
        DROP
    }

    /** The caret at another place. */
    public Selection moved(int place, Hold hold) {
        return hold == Hold.KEEP ? new Selection(anchor, place) : at(place);
    }

    /** The same selection inside a text of this length. */
    public Selection within(int length) {
        return new Selection(Math.clamp(anchor, 0, length), Math.clamp(caret, 0, length));
    }
}
