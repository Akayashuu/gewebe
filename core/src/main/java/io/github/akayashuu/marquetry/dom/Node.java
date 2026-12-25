package io.github.akayashuu.marquetry.dom;

import java.util.Optional;

/** Anything an element can contain. */
public sealed interface Node permits Element, Text {
    /** The element that contains this node. */
    Optional<Element> parent();

    /** Takes the node out of its parent. */
    void detach();

    /** The same node with everything inside it, without a parent. */
    Node copy();

    /** The words written inside, one after the other. */
    String words();
}
