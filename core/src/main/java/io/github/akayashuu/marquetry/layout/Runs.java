package io.github.akayashuu.marquetry.layout;

import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Style;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

final class Runs {
    enum Kind {
        WORD,
        BLANK,
        END
    }

    record Run(Kind kind, String text, int start) {}

    private Runs() {}

    static boolean keepsBlanks(Style style) {
        Keyword space = style.keyword(Property.WHITE_SPACE);
        return space == Keyword.PRE || space == Keyword.PRE_WRAP;
    }

    static boolean keepsEnds(Style style) {
        return keepsBlanks(style) || style.keyword(Property.WHITE_SPACE) == Keyword.PRE_LINE;
    }

    static boolean wraps(Style style) {
        Keyword space = style.keyword(Property.WHITE_SPACE);
        return space != Keyword.NOWRAP && space != Keyword.PRE;
    }

    static List<Run> split(String words, Style style) {
        String text = transformed(words, style.keyword(Property.TEXT_TRANSFORM));
        boolean ends = keepsEnds(style);
        List<Run> runs = new ArrayList<>();
        int start = 0;
        while (start < text.length()) {
            Kind kind = kind(text.charAt(start), ends);
            int end = start + 1;
            while (kind != Kind.END
                    && end < text.length()
                    && kind(text.charAt(end), ends) == kind) {
                end++;
            }
            runs.add(new Run(kind, text.substring(start, end), start));
            start = end;
        }
        return runs;
    }

    private static Kind kind(char letter, boolean ends) {
        return switch (letter) {
            case '\n' -> ends ? Kind.END : Kind.BLANK;
            case ' ', '\t', '\r' -> Kind.BLANK;
            default -> Kind.WORD;
        };
    }

    private static String transformed(String words, Keyword change) {
        if (change == Keyword.UPPERCASE) {
            return words.toUpperCase(Locale.ROOT);
        }
        if (change == Keyword.LOWERCASE) {
            return words.toLowerCase(Locale.ROOT);
        }
        return change == Keyword.CAPITALIZE ? capitalized(words) : words;
    }

    private static String capitalized(String words) {
        StringBuilder capitalized = new StringBuilder(words);
        for (int at = 0; at < words.length(); at++) {
            if (at == 0 || Character.isWhitespace(words.charAt(at - 1))) {
                capitalized.setCharAt(at, Character.toUpperCase(words.charAt(at)));
            }
        }
        return capitalized.toString();
    }
}
