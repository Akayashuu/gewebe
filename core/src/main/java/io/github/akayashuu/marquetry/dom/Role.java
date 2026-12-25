package io.github.akayashuu.marquetry.dom;

import java.util.Map;

/** What an element does besides holding its content. */
public enum Role {
    /** Nothing more. */
    PLAIN,
    /** Shows an image. */
    IMAGE,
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
                : TAGS.getOrDefault(tag, PLAIN);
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
