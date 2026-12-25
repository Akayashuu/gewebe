package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Animations;
import io.github.akayashuu.marquetry.style.Easing;
import io.github.akayashuu.marquetry.style.Keyword;
import io.github.akayashuu.marquetry.style.Property;
import io.github.akayashuu.marquetry.style.Transitions;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

final class Movements {
    private static final double SECOND = 1000;
    private static final int HANDLES = 4;
    private static final Map<String, Easing> EASINGS =
            Map.of(
                    "ease", Easing.Curve.EASE,
                    "linear", Easing.Curve.LINEAR,
                    "ease-in", new Easing.Curve(0.42, 0, 1, 1),
                    "ease-out", new Easing.Curve(0, 0, 0.58, 1),
                    "ease-in-out", new Easing.Curve(0.42, 0, 0.58, 1),
                    "step-start", new Easing.Steps(1, Easing.Jump.START),
                    "step-end", new Easing.Steps(1, Easing.Jump.END));

    private Movements() {}

    static Transitions transitions(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Transitions.NONE;
        }
        List<Transitions.Transition> all = new ArrayList<>();
        for (List<String> words : lists(cursor)) {
            Pacing pacing = new Pacing();
            Set<Property> properties = EnumSet.allOf(Property.class);
            for (String word : words) {
                if (!pacing.takes(word)) {
                    properties = properties(cursor, word);
                }
            }
            all.add(new Transitions.Transition(properties, pacing.pace()));
        }
        return new Transitions(all);
    }

    static Animations animations(Cursor cursor) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Animations.NONE;
        }
        List<Animations.Animation> all = new ArrayList<>();
        for (List<String> words : lists(cursor)) {
            Pacing pacing = new Pacing();
            Rounding rounding = new Rounding();
            String name = "";
            for (String word : words) {
                if (!pacing.takes(word) && !rounding.takes(word)) {
                    name = word;
                }
            }
            if (name.isEmpty()) {
                throw cursor.fault("expected the name of some key frames");
            }
            all.add(new Animations.Animation(name, pacing.pace(), rounding.rounds()));
        }
        return new Animations(all);
    }

    static Set<Property> properties(Cursor cursor, String name) throws SyntaxException {
        if (name.equals("all")) {
            return EnumSet.allOf(Property.class);
        }
        Optional<Property> known = Property.named(name);
        Set<Property> properties = EnumSet.noneOf(Property.class);
        known.ifPresent(properties::add);
        if (known.isEmpty()) {
            for (Property property : Property.values()) {
                if (property.word().startsWith(name + "-") || Shorthand.radius(name, property)) {
                    properties.add(property);
                }
            }
        }
        if (properties.isEmpty()) {
            throw cursor.fault("unknown property \"" + name + "\"");
        }
        return properties;
    }

    static double milliseconds(String word) throws SyntaxException {
        Cursor cursor = Cursor.over(word);
        double number = Lengths.number(cursor);
        if (cursor.take("ms")) {
            return number;
        }
        cursor.expect("s");
        return number * SECOND;
    }

    static boolean timed(String word) {
        return !word.isEmpty()
                && word.endsWith("s")
                && "0123456789.-+".indexOf(word.charAt(0)) >= 0;
    }

    static Optional<Easing> easing(String word) throws SyntaxException {
        Easing named = EASINGS.get(word);
        if (named != null) {
            return Optional.of(named);
        }
        Cursor cursor = Cursor.over(word);
        if (cursor.take("cubic-bezier(")) {
            List<Double> handles = new ArrayList<>();
            do {
                cursor.skipBlanks();
                handles.add(Lengths.number(cursor));
                cursor.skipBlanks();
            } while (cursor.take(","));
            cursor.expect(")");
            if (handles.size() != HANDLES) {
                throw cursor.fault("a curve has 4 numbers");
            }
            var each = handles.iterator();
            return Optional.of(
                    new Easing.Curve(each.next(), each.next(), each.next(), each.next()));
        }
        if (cursor.take("steps(")) {
            int count = (int) Math.max(1, Lengths.number(cursor));
            boolean start = cursor.takeUntil(")").contains("start");
            return Optional.of(
                    new Easing.Steps(count, start ? Easing.Jump.START : Easing.Jump.END));
        }
        return Optional.empty();
    }

    private static List<List<String>> lists(Cursor cursor) {
        List<List<String>> lists = new ArrayList<>();
        do {
            lists.add(Shorthand.parts(cursor.takeOutside(",")));
        } while (cursor.take(","));
        return lists;
    }

    private static final class Pacing {
        private final List<Double> times = new ArrayList<>();
        private Easing easing = Easing.Curve.EASE;

        boolean takes(String word) throws SyntaxException {
            if (timed(word)) {
                times.add(milliseconds(word));
                return true;
            }
            Optional<Easing> named = easing(word);
            easing = named.orElse(easing);
            return named.isPresent();
        }

        Transitions.Pace pace() {
            double duration = times.isEmpty() ? 0 : times.getFirst();
            return new Transitions.Pace(duration, times.size() > 1 ? times.get(1) : 0, easing);
        }
    }

    private static final class Rounding {
        private static final Set<Keyword> DIRECTIONS =
                Set.of(
                        Keyword.NORMAL,
                        Keyword.REVERSE,
                        Keyword.ALTERNATE,
                        Keyword.ALTERNATE_REVERSE);
        private static final Set<Keyword> FILLS =
                Set.of(Keyword.NONE, Keyword.FORWARDS, Keyword.BACKWARDS, Keyword.BOTH);
        private static final Set<Keyword> PLAYS = Set.of(Keyword.RUNNING, Keyword.PAUSED);

        private double count = 1;
        private Keyword direction = Keyword.NORMAL;
        private Keyword fill = Keyword.NONE;
        private Keyword play = Keyword.RUNNING;

        boolean takes(String word) throws SyntaxException {
            if (word.equals("infinite")) {
                count = Double.POSITIVE_INFINITY;
                return true;
            }
            if (Character.isDigit(word.charAt(0)) || word.charAt(0) == '.') {
                count = Lengths.number(Cursor.over(word));
                return true;
            }
            Keyword known = Keyword.named(word).orElse(Keyword.AUTO);
            direction = DIRECTIONS.contains(known) ? known : direction;
            fill = FILLS.contains(known) ? known : fill;
            play = PLAYS.contains(known) ? known : play;
            return DIRECTIONS.contains(known) || FILLS.contains(known) || PLAYS.contains(known);
        }

        Animations.Rounds rounds() {
            return new Animations.Rounds(count, direction, fill, play);
        }
    }
}
