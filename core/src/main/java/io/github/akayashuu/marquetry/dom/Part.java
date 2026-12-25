package io.github.akayashuu.marquetry.dom;

/** Something shown with an element that its markup does not hold. */
public enum Part {
    /** Generated before the content. */
    BEFORE,
    /** Generated after the content. */
    AFTER,
    /** The open list of a choice. */
    PICKER,
    /** Words placed alone among boxes. */
    WORDS
}
