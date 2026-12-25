package io.github.akayashuu.gewebe.dom;

import io.github.akayashuu.gewebe.geometry.Point;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.jspecify.annotations.Nullable;

/** A tag with its attributes and what it contains; changing it refreshes the interface. */
public final class Element implements Node {
    private static final String CLASSES = "class";
    private static final String TYPE = "type";
    private static final Pattern BLANKS = Pattern.compile("\\s+");

    private final String tag;
    private final Map<String, String> attributes = new LinkedHashMap<>();
    private final List<Node> children = new ArrayList<>();
    private final Set<State> states = EnumSet.noneOf(State.class);
    private @Nullable Map<Part, Element> parts;
    private @Nullable Element parent;
    private @Nullable Part part;
    private @Nullable List<Element> elements;
    private int rank = -1;
    private List<String> classes = List.of();
    private Role role;
    private long revision;
    private Point scroll = Point.ZERO;
    private Selection selection = Selection.START;

    private Element(String tag) {
        this.tag = tag;
        this.role = Role.of(tag, "");
    }

    /** An element with no attribute and no content. */
    public static Element of(String tag) {
        return new Element(tag);
    }

    /** The name of the tag. */
    public String tag() {
        return tag;
    }

    /** What the element does besides holding its content. */
    public Role role() {
        return role;
    }

    @Override
    public Optional<Element> parent() {
        return Optional.ofNullable(parent);
    }

    /** The elements around this one, the closest first. */
    public List<Element> ancestors() {
        List<Element> ancestors = new ArrayList<>();
        for (Element above = parent; above != null; above = above.parent) {
            ancestors.add(above);
        }
        return ancestors;
    }

    /** What the element contains, in order. */
    public List<Node> children() {
        return Collections.unmodifiableList(children);
    }

    /** The elements directly inside this one, in order. */
    public List<Element> elements() {
        List<Element> known = elements;
        if (known == null) {
            known = counted();
            elements = known;
        }
        return known;
    }

    /** The rank of the element among those directly inside its parent, counted from 0. */
    public int rank() {
        if (parent == null) {
            return 0;
        }
        return parent.elements().isEmpty() ? -1 : rank;
    }

    /** Every element inside this one, in reading order. */
    public List<Element> descendants() {
        List<Element> all = new ArrayList<>();
        gather(all);
        return all;
    }

    @Override
    public String words() {
        StringBuilder words = new StringBuilder();
        children.forEach(child -> words.append(child.words()));
        return words.toString();
    }

    /** The value of an attribute. */
    public Optional<String> attribute(String name) {
        return Optional.ofNullable(attributes.get(name));
    }

    /** Every attribute, in the order they were written. */
    public Map<String, String> attributes() {
        return Collections.unmodifiableMap(attributes);
    }

    /** Whether the attribute is present, whatever its value. */
    public boolean has(String name) {
        return attributes.containsKey(name);
    }

    /** Writes an attribute. */
    public Element set(String name, String value) {
        if (!value.equals(attributes.put(name, value))) {
            refresh(name, value);
        }
        return this;
    }

    /** Removes an attribute. */
    public Element unset(String name) {
        if (attributes.remove(name) != null) {
            refresh(name, "");
        }
        return this;
    }

    /** The classes the element carries. */
    public List<String> classes() {
        return classes;
    }

    /** Adds a class. */
    public Element mark(String name) {
        return classes.contains(name)
                ? this
                : set(CLASSES, (attributes.getOrDefault(CLASSES, "") + " " + name).strip());
    }

    /** Removes a class. */
    public Element unmark(String name) {
        if (!classes.contains(name)) {
            return this;
        }
        List<String> kept = classes.stream().filter(one -> !one.equals(name)).toList();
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
        node.detach();
        return insert(children.size(), node);
    }

    /** Adds a node before the one at this rank, taking it from its former parent. */
    public Element insert(int rank, Node node) {
        if (node == this || (node instanceof Element inside && isInside(inside))) {
            throw new IllegalArgumentException("an element cannot contain itself");
        }
        int before = node.parent().orElse(null) == this ? children.indexOf(node) : -1;
        node.detach();
        children.add(before >= 0 && before < rank ? rank - 1 : rank, node);
        belong(node, this);
        elements = null;
        touch();
        return this;
    }

    @Override
    public void detach() {
        if (parent != null && part == null) {
            parent.drop(this);
        }
    }

    /** Removes everything the element contains. */
    public Element clear() {
        if (!children.isEmpty()) {
            children.forEach(child -> belong(child, null));
            children.clear();
            elements = null;
            touch();
        }
        return this;
    }

    /** Replaces everything the element contains with these words, taken as they are. */
    public Element write(String words) {
        if (children.size() == 1 && children.getFirst() instanceof Text text) {
            text.write(words);
            return this;
        }
        return clear().append(Text.of(words));
    }

    @Override
    public Element copy() {
        Element copy = new Element(tag);
        attributes.forEach(copy::set);
        children.forEach(child -> copy.append(child.copy()));
        return copy;
    }

    /** How far the content is scrolled. */
    public Point scroll() {
        return scroll;
    }

    /** Scrolls the content. */
    public void scrollTo(Point distance) {
        scroll = distance;
    }

    /** The characters held in the value of a field. */
    public Selection selection() {
        return selection;
    }

    /** Holds other characters of the value of a field. */
    public void select(Selection wanted) {
        selection = wanted;
    }

    /** Something shown with this element that its markup does not hold. */
    public Element part(Part wanted) {
        Map<Part, Element> known = parts;
        if (known == null) {
            known = new EnumMap<>(Part.class);
            parts = known;
        }
        return known.computeIfAbsent(
                wanted,
                one -> {
                    Element made = new Element("::" + one.name().toLowerCase(Locale.ROOT));
                    made.parent = this;
                    made.part = one;
                    return made;
                });
    }

    /** A part of this element that was already shown. */
    public Optional<Element> shown(Part wanted) {
        return parts == null ? Optional.empty() : Optional.ofNullable(parts.get(wanted));
    }

    /** An element of its own around some words of this one, which keeps them. */
    public Element around(Text words) {
        Element made = new Element("::words");
        made.children.add(words.copy());
        made.parent = this;
        made.part = Part.WORDS;
        return made;
    }

    /** The closest element the markup holds: this one, or the one it is a part of. */
    public Element real() {
        Element real = this;
        while (real.part != null && real.parent != null) {
            real = real.parent;
        }
        return real;
    }

    /** Which part of its parent this is, when the markup does not hold it. */
    public Optional<Part> generated() {
        return Optional.ofNullable(part);
    }

    /** A number that grows each time this element or anything inside it changes. */
    public long revision() {
        return revision;
    }

    void touch() {
        for (Element element = this; element != null; element = element.parent) {
            element.revision++;
        }
    }

    void drop(Node node) {
        children.removeIf(child -> child == node);
        belong(node, null);
        elements = null;
        touch();
    }

    private boolean isInside(Element other) {
        Element above = parent;
        while (above != null && above != other) {
            above = above.parent;
        }
        return above != null;
    }

    private List<Element> counted() {
        List<Element> all = new ArrayList<>();
        for (Node child : children) {
            if (child instanceof Element element) {
                element.rank = all.size();
                all.add(element);
            }
        }
        return Collections.unmodifiableList(all);
    }

    private void refresh(String name, String value) {
        if (name.equals(CLASSES)) {
            String written = value.strip();
            classes = written.isEmpty() ? List.of() : List.of(BLANKS.split(written));
        } else if (name.equals(TYPE)) {
            role = Role.of(tag, value);
        }
        touch();
    }

    private void gather(List<Element> all) {
        for (Element element : elements()) {
            all.add(element);
            element.gather(all);
        }
    }

    private static void belong(Node node, @Nullable Element above) {
        switch (node) {
            case Element element -> element.parent = above;
            case Text text -> text.belong(above);
        }
    }
}
