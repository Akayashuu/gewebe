package io.github.akayashuu.marquetry.script;

import java.util.Locale;

final class JsonWriter {
    private static final double WHOLE = 1L << 53;
    private static final char FIRST_PLAIN = ' ';

    private final StringBuilder text = new StringBuilder();

    private JsonWriter() {}

    static String write(Json value) {
        JsonWriter writer = new JsonWriter();
        writer.value(value);
        return writer.text.toString();
    }

    private void value(Json value) {
        switch (value) {
            case Json.Text words -> words(words.value());
            case Json.Numeric numeric -> number(numeric.value());
            case Json.Literal literal -> text.append(word(literal));
            case Json.Many many -> {
                String between = "[";
                for (Json one : many.all()) {
                    text.append(between);
                    value(one);
                    between = ",";
                }
                text.append(many.all().isEmpty() ? "[]" : "]");
            }
            case Json.Fields fields -> {
                String between = "{";
                for (var one : fields.all().entrySet()) {
                    text.append(between);
                    words(one.getKey());
                    text.append(':');
                    value(one.getValue());
                    between = ",";
                }
                text.append(fields.all().isEmpty() ? "{}" : "}");
            }
        }
    }

    private static String word(Json.Literal literal) {
        return switch (literal) {
            case NOTHING -> "null";
            case TRUE -> "true";
            case FALSE -> "false";
        };
    }

    private void number(double number) {
        if (Double.isNaN(number) || Double.isInfinite(number)) {
            text.append("null");
        } else if (number == Math.rint(number) && Math.abs(number) < WHOLE) {
            text.append((long) number);
        } else {
            text.append(number);
        }
    }

    private void words(String words) {
        text.append('"');
        for (int at = 0; at < words.length(); at++) {
            letter(words.charAt(at));
        }
        text.append('"');
    }

    private void letter(char letter) {
        if (letter == '"' || letter == '\\') {
            text.append('\\').append(letter);
        } else if (letter < FIRST_PLAIN || Character.isSurrogate(letter)) {
            text.append(String.format(Locale.ROOT, "\\u%04x", (int) letter));
        } else {
            text.append(letter);
        }
    }
}
