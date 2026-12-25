package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;

final class SheetReader {
    private static final Pattern COMMENT = Pattern.compile("/\\*.*?\\*/", Pattern.DOTALL);
    private static final Pattern LETTER = Pattern.compile("[^\n]");
    private static final double PERCENT = 0.01;

    private final Cursor cursor;
    private final List<Stylesheet.Rule> rules = new ArrayList<>();
    private final Map<String, List<Stylesheet.Frame>> frames = new HashMap<>();
    private final List<Problem> problems = new ArrayList<>();

    SheetReader(String text) {
        this.cursor =
                Cursor.over(
                        COMMENT.matcher(text)
                                .replaceAll(comment ->
                                        LETTER.matcher(comment.group()).replaceAll(" ")));
    }

    Stylesheet read() throws SyntaxException {
        rules(size -> true);
        if (!cursor.done()) {
            throw cursor.fault("this \"}\" closes nothing");
        }
        return new Stylesheet(rules, frames, problems);
    }

    private void rules(Predicate<Size> media) throws SyntaxException {
        cursor.skipBlanks();
        while (!cursor.done() && !cursor.sees("}")) {
            if (cursor.take("@")) {
                special(media);
            } else {
                rule(media);
            }
            cursor.skipBlanks();
        }
    }

    private void special(Predicate<Size> media) throws SyntaxException {
        SyntaxException here = cursor.fault("");
        String name = cursor.name();
        String written = cursor.takeOutside("{;").strip();
        if (cursor.take(";")) {
            leave(here.because("\"@" + name + "\" is not known"));
            return;
        }
        cursor.expect("{");
        switch (name) {
            case "media" -> rules(media.and(condition(here, written)));
            case "supports", "layer" -> rules(media);
            case "keyframes", "-webkit-keyframes" -> keyframes(Fills.bare(written));
            default -> {
                leave(here.because("\"@" + name + "\" is not known"));
                skip();
            }
        }
        cursor.expect("}");
    }

    private Predicate<Size> condition(SyntaxException here, String written) {
        try {
            return Media.parse(written);
        } catch (SyntaxException wrong) {
            leave(here.because(wrong.problem()));
            return size -> false;
        }
    }

    private void skip() throws SyntaxException {
        cursor.takeOutside("{}");
        while (cursor.take("{")) {
            skip();
            cursor.expect("}");
            cursor.takeOutside("{}");
        }
    }

    private void keyframes(String name) throws SyntaxException {
        List<Stylesheet.Frame> all = new ArrayList<>();
        cursor.skipBlanks();
        while (!cursor.done() && !cursor.sees("}")) {
            String[] places = cursor.takeUntil("{").split(",", -1);
            Declaration.Block block = block();
            for (String place : places) {
                all.add(new Stylesheet.Frame(place(place.strip()), block.usual()));
            }
            cursor.expect("}");
            cursor.skipBlanks();
        }
        all.sort(Comparator.comparingDouble(Stylesheet.Frame::at));
        frames.put(name, List.copyOf(all));
    }

    private double place(String written) throws SyntaxException {
        return switch (written) {
            case "from" -> 0;
            case "to" -> 1;
            default -> {
                try {
                    yield Lengths.number(Cursor.over(written)) * PERCENT;
                } catch (SyntaxException inside) {
                    throw cursor.fault(inside);
                }
            }
        };
    }

    private void rule(Predicate<Size> media) throws SyntaxException {
        SyntaxException here = cursor.fault("");
        String written = cursor.takeUntil("{").strip();
        Declaration.Block block = block();
        cursor.expect("}");
        try {
            for (Chain chain : Selector.parse(written).chains()) {
                rules.add(new Stylesheet.Rule(chain, media, block));
            }
        } catch (SyntaxException wrong) {
            leave(here.because(wrong.problem()));
        }
    }

    private Declaration.Block block() {
        return new Declarations(cursor, this::leave).read();
    }

    private void leave(SyntaxException wrong) {
        problems.add(new Problem(wrong.line(), wrong.problem()));
    }
}
