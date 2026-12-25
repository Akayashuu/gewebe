package io.github.akayashuu.gewebe.dom;

import java.util.List;
import java.util.Optional;

/** The value an element holds, whatever the way it is written. */
public record Control(Element element) {
    private static final String VALUE = "value";
    private static final String CHECKED = "checked";
    private static final String SELECTED = "selected";
    private static final String DISABLED = "disabled";
    private static final String NAME = "name";
    private static final String MASK = "\u2022";
    private static final double HUNDRED = 100;

    /** The value of the element. */
    public String value() {
        String written = element.attribute(VALUE).orElse("");
        return switch (element.role()) {
            case AREA -> element.attribute(VALUE).orElseGet(element::words);
            case OPTION -> element.attribute(VALUE).orElseGet(() -> element.words().strip());
            case SELECT -> chosen().map(option -> new Control(option).value()).orElse("");
            case CHECK, RADIO -> element.attribute(VALUE).orElse("on");
            case RANGE -> plain(number());
            case PLAIN, IMAGE, BREAK, ENTRY, SECRET, NUMBER, HIDDEN, BUTTON -> written;
            case DRAWING, SHAPE, CANVAS -> written;
            case LABEL, LINK, FORM, DETAILS, SUMMARY, PROGRESS -> written;
        };
    }

    /** Replaces the value; a choice takes the option that holds it. */
    public void write(String value) {
        if (element.role() == Role.SELECT) {
            options().stream()
                    .filter(option -> new Control(option).value().equals(value))
                    .findFirst()
                    .ifPresent(this::choose);
        } else {
            element.set(VALUE, value);
            element.select(element.selection().within(value.length()));
        }
    }

    /** The words the element shows for its value. */
    public String shown() {
        String value = value();
        return switch (element.role()) {
            case SECRET -> value.isEmpty() ? hint() : MASK.repeat(value.length());
            case ENTRY, NUMBER, AREA -> value.isEmpty() ? hint() : value;
            case SELECT -> chosen().map(option -> option.words().strip()).orElse("");
            case BUTTON -> element.tag().equals("input") ? value : "";
            case PLAIN, IMAGE, BREAK, CHECK, RADIO, RANGE, HIDDEN, OPTION -> "";
            case DRAWING, SHAPE, CANVAS -> "";
            case LABEL, LINK, FORM, DETAILS, SUMMARY, PROGRESS -> "";
        };
    }

    /** Whether the words shown only say what is expected. */
    public boolean hinting() {
        return element.role().typed() && value().isEmpty() && !hint().isEmpty();
    }

    /** Whether the element refuses to be used, itself or through what gathers it. */
    public boolean disabled() {
        return element.has(DISABLED)
                || element.ancestors().stream()
                        .anyMatch(above -> above.role() == Role.BUTTON && above.has(DISABLED));
    }

    /** Whether the keyboard can write in the element. */
    public boolean editable() {
        return element.role().typed() && !disabled() && !element.has("readonly");
    }

    /** Whether the keyboard can go to the element. */
    public boolean focusable() {
        return (element.role().interactive() || element.has("tabindex")) && !disabled();
    }

    /** Whether the element is ticked. */
    public boolean checked() {
        return element.has(CHECKED);
    }

    /** Ticks or clears the element, clearing the rest of its group. */
    public void check(Tick tick) {
        if (tick == Tick.OFF) {
            element.unset(CHECKED);
            return;
        }
        if (element.role() == Role.RADIO) {
            group().forEach(other -> other.unset(CHECKED));
        }
        element.set(CHECKED, "");
    }

    /** Whether something is ticked. */
    public enum Tick {
        /** It is. */
        ON,
        /** It is not. */
        OFF
    }

    /** The options of a choice, in order. */
    public List<Element> options() {
        return element.descendants().stream().filter(one -> one.role() == Role.OPTION).toList();
    }

    /** The option a choice holds. */
    public Optional<Element> chosen() {
        List<Element> options = options();
        return options.stream()
                .filter(option -> option.has(SELECTED))
                .reduce((first, last) -> last)
                .or(() -> options.stream().findFirst());
    }

    /** Makes a choice hold this option. */
    public void choose(Element option) {
        options().forEach(other -> other.unset(SELECTED));
        option.set(SELECTED, "");
    }

    /** The smallest number the element holds. */
    public double least() {
        return number("min", 0);
    }

    /** The largest number the element holds. */
    public double most() {
        return number("max", element.role() == Role.PROGRESS ? 1 : HUNDRED);
    }

    /** The number the element holds, between its bounds. */
    public double number() {
        double middle = element.role() == Role.PROGRESS ? 0 : (least() + most()) / 2;
        return Math.clamp(number(VALUE, middle), least(), Math.max(least(), most()));
    }

    /** Where the number stands between its bounds, from 0 to 1. */
    public double share() {
        double room = most() - least();
        return room <= 0 ? 0 : (number() - least()) / room;
    }

    /** Moves the number to a share of its bounds, on the closest step. */
    public void slide(double share) {
        double step = Math.max(Math.ulp(1), number("step", 1));
        double wanted = Math.clamp(share, 0, 1) * (most() - least());
        double stepped = least() + Math.round(wanted / step) * step;
        element.set(VALUE, plain(Math.clamp(stepped, least(), Math.max(least(), most()))));
    }

    /** Moves the number by some steps. */
    public void step(int steps) {
        double step = number("step", 1);
        double wanted = number(VALUE, 0) + steps * step;
        double least = number("min", Double.NEGATIVE_INFINITY);
        double most = number("max", Double.POSITIVE_INFINITY);
        element.set(VALUE, plain(Math.clamp(wanted, least, Math.max(least, most))));
    }

    /** How many characters the value can hold. */
    public int longest() {
        return (int) number("maxlength", Integer.MAX_VALUE);
    }

    private String hint() {
        return element.attribute("placeholder").orElse("");
    }

    private List<Element> group() {
        Optional<String> name = element.attribute(NAME);
        Element top = element.ancestors().isEmpty() ? element : element.ancestors().getLast();
        return top.descendants().stream()
                .filter(one -> one.role() == Role.RADIO && name.isPresent())
                .filter(one -> one.attribute(NAME).equals(name))
                .toList();
    }

    private double number(String attribute, double otherwise) {
        try {
            return element.attribute(attribute).map(Double::parseDouble).orElse(otherwise);
        } catch (NumberFormatException notNumber) {
            return otherwise;
        }
    }

    private static String plain(double number) {
        double tidy = Math.rint(number * Integer.MAX_VALUE) / Integer.MAX_VALUE;
        double rounded = Math.rint(tidy);
        boolean whole = Math.abs(tidy - rounded) < 1.0 / Integer.MAX_VALUE;
        return whole ? Long.toString((long) rounded) : Double.toString((float) tidy);
    }
}
