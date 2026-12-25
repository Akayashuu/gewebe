package dev.vsk.vitrail.dom;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/** A tag with its attributes and what it contains; changing it refreshes the interface. */
public final class Element implements Node {
    private static final String CLASSES = "class";

    private final String tag;
    private final Map<String, String> attributes = new HashMap<>();
    private final List<Node> children = new ArrayList<>();
    private final Set<State> states = EnumSet.noneOf(State.class);
    private @Nullable Element parent;
    private long revision;
    private double scroll;
    private int caret;

    private Element(String tag) {
        this.tag = tag;
    }

    /** An element with no attribute and no content. */
    public static Element of(String tag) {
        return new Element(tag);
    }

    /** The name of the tag. */
    public String tag() {
        return tag;
    }

    /** The element that contains this one. */
    public Optional<Element> parent() {
        return Optional.ofNullable(parent);
    }

    /** What the element contains, in order. */
    public List<Node> children() {
        return Collections.unmodifiableList(children);
    }

    /** The elements directly inside this one, in order. */
    public List<Element> elements() {
        List<Element> elements = new ArrayList<>();
        for (Node child : children) {
            if (child instanceof Element element) {
                elements.add(element);
            }
        }
        return elements;
    }

    /** The value of an attribute. */
    public Optional<String> attribute(String name) {
        return Optional.ofNullable(attributes.get(name));
    }

    /** Whether the attribute is present, whatever its value. */
    public boolean has(String name) {
        return attributes.containsKey(name);
    }

    /** Writes an attribute. */
    public Element set(String name, String value) {
        if (!value.equals(attributes.put(name, value))) {
            touch();
        }
        return this;
    }

    /** Removes an attribute. */
    public Element unset(String name) {
        if (attributes.remove(name) != null) {
            touch();
        }
        return this;
    }

    /** The classes the element carries. */
    public List<String> classes() {
        String written = attributes.getOrDefault(CLASSES, "").strip();
        return written.isEmpty() ? List.of() : List.of(written.split("\\s+"));
    }

    /** Adds a class. */
    public Element mark(String name) {
        if (!classes().contains(name)) {
            set(CLASSES, (attributes.getOrDefault(CLASSES, "") + " " + name).strip());
        }
        return this;
    }

    /** Removes a class. */
    public Element unmark(String name) {
        List<String> kept = classes().stream().filter(one -> !one.equals(name)).toList();
        return set(CLASSES, String.join(" ", kept));
    }

    /** Whether the element is in this state. */
    public boolean is(State state) {
        return states.contains(state);
    }

    /** Puts the element in a state. */
    public void enter(State state) {
        if (states.add(state)) {
            touch();
        }
    }

    /** Takes the element out of a state. */
    public void leave(State state) {
        if (states.remove(state)) {
            touch();
        }
    }

    /** Adds a node at the end, taking it from its former parent. */
    public Element append(Node node) {
        if (node instanceof Element element) {
            element.detach();
            element.parent = this;
        }
        children.add(node);
        touch();
        return this;
    }

    /** Takes the element out of its parent. */
    public void detach() {
        Element former = parent;
        if (former != null) {
            former.children.removeIf(child -> child == this);
            parent = null;
            former.touch();
        }
    }

    /** Removes everything the element contains. */
    public Element clear() {
        for (Element element : elements()) {
            element.parent = null;
        }
        children.clear();
        touch();
        return this;
    }

    /** Replaces everything the element contains with these words, taken as they are. */
    public Element write(String words) {
        if (!children.equals(List.of(new Text(words)))) {
            clear().append(new Text(words));
        }
        return this;
    }

    /** How far the content is scrolled down. */
    public double scroll() {
        return scroll;
    }

    /** Scrolls the content down to this distance. */
    public void scrollTo(double distance) {
        scroll = distance;
    }

    /** Where the next typed character goes in the value of a field. */
    public int caret() {
        return Math.min(caret, attributes.getOrDefault("value", "").length());
    }

    /** Moves the place of the next typed character. */
    public void placeCaret(int position) {
        caret = Math.max(0, position);
    }

    /** A number that grows each time this element or anything inside it changes. */
    public long revision() {
        return revision;
    }

    private void touch() {
        for (Element element = this; element != null; element = element.parent) {
            element.revision++;
        }
    }
}
