package io.github.akayashuu.marquetry.script;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

final class JsonReader {
    private static final int HEXADECIMAL = 16;
    private static final int CODE = 4;
    private static final String NUMERIC = "+-.eE";
    private static final Pattern NUMBER = Pattern.compile("-?\\d+(\\.\\d+)?([eE][+-]?\\d+)?");

    private final Cursor cursor;

    JsonReader(String text) {
        this.cursor = Cursor.over(text);
    }

    Json whole() throws SyntaxException {
        Json value = value();
        if (!cursor.done()) {
            throw cursor.fault("nothing more was expected");
        }
        return value;
    }

    private Json value() throws SyntaxException {
        cursor.skipBlanks();
        Json value = one();
        cursor.skipBlanks();
        return value;
    }

    private Json one() throws SyntaxException {
        if (cursor.take("\"")) {
            return new Json.Text(words());
        }
        if (cursor.take("[")) {
            return many();
        }
        if (cursor.take("{")) {
            return fields();
        }
        if (cursor.take("null")) {
            return Json.Literal.NOTHING;
        }
        if (cursor.take("true")) {
            return Json.Literal.TRUE;
        }
        return cursor.take("false") ? Json.Literal.FALSE : number();
    }

    private Json number() throws SyntaxException {
        String written =
                cursor.takeWhile(
                        letter -> Character.isDigit(letter) || NUMERIC.indexOf(letter) >= 0);
        if (!NUMBER.matcher(written).matches()) {
            throw cursor.fault("expected a value");
        }
        return new Json.Numeric(Double.parseDouble(written));
    }

    private Json many() throws SyntaxException {
        List<Json> all = new ArrayList<>();
        cursor.skipBlanks();
        if (cursor.take("]")) {
            return new Json.Many(all);
        }
        do {
            all.add(value());
        } while (cursor.take(","));
        cursor.expect("]");
        return new Json.Many(all);
    }

    private Json fields() throws SyntaxException {
        Map<String, Json> all = new LinkedHashMap<>();
        cursor.skipBlanks();
        if (cursor.take("}")) {
            return new Json.Fields(all);
        }
        do {
            cursor.skipBlanks();
            cursor.expect("\"");
            String name = words();
            cursor.skipBlanks();
            cursor.expect(":");
            all.put(name, value());
        } while (cursor.take(","));
        cursor.expect("}");
        return new Json.Fields(all);
    }

    private String words() throws SyntaxException {
        String plain = cursor.takeWhile(letter -> letter != '"' && letter != '\\');
        if (cursor.take("\"")) {
            return plain;
        }
        StringBuilder words = new StringBuilder(plain);
        while (!cursor.take("\"")) {
            if (cursor.take("\\")) {
                words.append(escaped());
            } else {
                String more = cursor.takeWhile(letter -> letter != '"' && letter != '\\');
                if (more.isEmpty()) {
                    throw cursor.fault("expected the end of the words");
                }
                words.append(more);
            }
        }
        return words.toString();
    }

    private char escaped() throws SyntaxException {
        String letter = cursor.peek(0);
        cursor.take(letter);
        return switch (letter) {
            case "n" -> '\n';
            case "t" -> '\t';
            case "r" -> '\r';
            case "b" -> '\b';
            case "f" -> '\f';
            case "u" -> code();
            case "\"", "\\", "/" -> letter.charAt(0);
            default -> throw cursor.fault("unknown escape \"" + letter + "\"");
        };
    }

    private char code() throws SyntaxException {
        StringBuilder digits = new StringBuilder();
        while (digits.length() < CODE) {
            String digit = cursor.peek(0);
            if (digit.isEmpty() || Character.digit(digit.charAt(0), HEXADECIMAL) < 0) {
                throw cursor.fault("expected 4 hexadecimal digits");
            }
            digits.append(digit);
            cursor.take(digit);
        }
        return (char) Integer.parseInt(digits.toString(), HEXADECIMAL);
    }
}
