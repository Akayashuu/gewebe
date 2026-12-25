package dev.vsk.vitrail.view;

import dev.vsk.vitrail.dom.Element;

record Field(Element element) {
    private static final String VALUE = "value";

    static boolean editable(Element element) {
        return element.tag().equals("input")
                && element.attribute("type").orElse("text").equals("text")
                && !element.has("disabled");
    }

    boolean write(String typed) {
        String value = value();
        int most = element.attribute("maxlength").map(Integer::parseInt).orElse(Integer.MAX_VALUE);
        if (typed.isEmpty() || value.length() + typed.length() > most) {
            return false;
        }
        int caret = element.caret();
        replace(value.substring(0, caret) + typed + value.substring(caret));
        element.placeCaret(caret + typed.length());
        return true;
    }

    boolean press(Key key) {
        int caret = element.caret();
        int length = value().length();
        switch (key) {
            case BACKSPACE -> {
                element.placeCaret(caret - 1);
                return remove(caret - 1);
            }
            case DELETE -> {
                return remove(caret);
            }
            case LEFT -> element.placeCaret(caret - 1);
            case RIGHT -> element.placeCaret(Math.min(length, caret + 1));
            case HOME -> element.placeCaret(0);
            case END -> element.placeCaret(length);
            case ENTER, TAB -> {}
        }
        return false;
    }

    private boolean remove(int at) {
        String value = value();
        if (at < 0 || at >= value.length()) {
            return false;
        }
        replace(value.substring(0, at) + value.substring(at + 1));
        return true;
    }

    private String value() {
        return element.attribute(VALUE).orElse("");
    }

    private void replace(String value) {
        element.set(VALUE, value);
    }
}
