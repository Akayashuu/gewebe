package io.github.akayashuu.gewebe.dom;

import java.util.Map;
import java.util.Set;

/** What an element does besides holding its content. */
public enum Role {
    /** Nothing more. */
    PLAIN,
    /** Shows an image. */
    IMAGE,
    /** Holds a drawing. */
    DRAWING,
    /** Is a part of a drawing. */
    SHAPE,
    /** Is drawn on by scripts. */
    CANVAS,
    /** Ends a line. */
    BREAK,
    /** Holds a line of typed words. */
    ENTRY,
    /** Holds a line of typed words nobody can read. */
    SECRET,
    /** Holds a number. */
    NUMBER,
    /** Holds several lines of typed words. */
    AREA,
    /** Is ticked or not. */
    CHECK,
    /** Is the one picked in its group. */
    RADIO,
    /** Holds a number set by sliding. */
    RANGE,
    /** Holds a value nobody sees. */
    HIDDEN,
    /** Can be pressed. */
    BUTTON,
    /** Holds one choice among several. */
    SELECT,
    /** One of these choices. */
    OPTION,
    /** Names a field. */
    LABEL,
    /** Leads somewhere. */
    LINK,
    /** Gathers fields. */
    FORM,
    /** Hides its content behind a summary. */
    DETAILS,
    /** Opens and closes the hidden content. */
    SUMMARY,
    /** Shows how far something went. */
    PROGRESS;

    private static final Map<String, Role> TAGS =
            Map.ofEntries(
                    Map.entry("img", IMAGE),
                    Map.entry("svg", DRAWING),
                    Map.entry("canvas", CANVAS),
                    Map.entry("br", BREAK),
                    Map.entry("textarea", AREA),
                    Map.entry("button", BUTTON),
                    Map.entry("select", SELECT),
                    Map.entry("option", OPTION),
                    Map.entry("label", LABEL),
                    Map.entry("a", LINK),
                    Map.entry("form", FORM),
                    Map.entry("details", DETAILS),
                    Map.entry("summary", SUMMARY),
                    Map.entry("progress", PROGRESS),
                    Map.entry("meter", PROGRESS));

    private static final Set<String> SHAPES =
            Set.of(
                    "g",
                    "path",
                    "rect",
                    "circle",
                    "ellipse",
                    "line",
                    "polyline",
                    "polygon",
                    "text",
                    "tspan",
                    "use",
                    "symbol",
                    "defs",
                    "lineargradient",
                    "radialgradient",
                    "stop",
                    "clippath");

    private static final Map<String, Role> INPUTS =
            Map.of(
                    "checkbox", CHECK,
                    "radio", RADIO,
                    "range", RANGE,
                    "hidden", HIDDEN,
                    "password", SECRET,
                    "number", NUMBER,
                    "button", BUTTON,
                    "submit", BUTTON,
                    "reset", BUTTON);

    static Role of(String tag, String type) {
        return tag.equals("input")
                ? INPUTS.getOrDefault(type, ENTRY)
                : TAGS.getOrDefault(tag, SHAPES.contains(tag) ? SHAPE : PLAIN);
    }

    /** Whether the element shows something drawn elsewhere rather than its content. */
    public boolean replaced() {
        return this == IMAGE || this == DRAWING || this == CANVAS;
    }

    /** Whether typed words go there. */
    public boolean typed() {
        return this == ENTRY || this == SECRET || this == NUMBER || this == AREA;
    }

    /** Whether the element holds a value rather than content. */
    public boolean valued() {
        return typed() || this == RANGE || this == PROGRESS || this == SELECT || ticked();
    }

    /** Whether the element is on or off. */
    public boolean ticked() {
        return this == CHECK || this == RADIO;
    }

    /** Whether the keyboard can go there without being asked to. */
    public boolean interactive() {
        return typed()
                || ticked()
                || this == RANGE
                || this == BUTTON
                || this == SELECT
                || this == LINK
                || this == SUMMARY;
    }
}
