package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Length;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

final class Lengths {
    private static final double PERCENT = 0.01;
    private static final int CLAMPED = 3;
    private static final Pattern NUMBER = Pattern.compile("[+-]?(\\d+(\\.\\d*)?|\\.\\d+)");

    private sealed interface Term {
        record Plain(double number) implements Term {}

        record Distance(Length length) implements Term {}
    }

    private final Cursor cursor;
    private final Scale scale;

    private Lengths(Cursor cursor, Scale scale) {
        this.cursor = cursor;
        this.scale = scale;
    }

    static Length read(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.takeWord("auto") || cursor.takeWord("none") || cursor.takeWord("normal")) {
            return Length.Linear.AUTO;
        }
        return new Lengths(cursor, scale).length(new Lengths(cursor, scale).term());
    }

    static Length loose(Cursor cursor, Scale scale) throws SyntaxException {
        Lengths lengths = new Lengths(cursor, scale);
        return switch (lengths.term()) {
            case Term.Plain plain -> Length.pixels(plain.number);
            case Term.Distance distance -> distance.length;
        };
    }

    static double number(Cursor cursor) throws SyntaxException {
        String sign = cursor.take("-") ? "-" : "";
        cursor.take("+");
        String written =
                sign + cursor.takeWhile(letter -> Character.isDigit(letter) || letter == '.');
        if (!NUMBER.matcher(written).matches()) {
            throw cursor.fault("expected a number");
        }
        return Double.parseDouble(written);
    }

    static double amount(Cursor cursor) throws SyntaxException {
        Term term = new Lengths(cursor, Scale.ANY).term();
        return switch (term) {
            case Term.Plain plain -> plain.number;
            case Term.Distance distance -> distance.length.within(1, 1);
        };
    }

    private Length length(Term term) throws SyntaxException {
        if (term instanceof Term.Distance distance) {
            return distance.length;
        }
        if (plain(term) != 0) {
            throw cursor.fault("expected a unit such as \"px\"");
        }
        return Length.Linear.ZERO;
    }

    private Term term() throws SyntaxException {
        if (cursor.take("(") || cursor.take("calc(")) {
            Term sum = sum();
            cursor.expect(")");
            return sum;
        }
        if (cursor.take("min(")) {
            return extreme(Length.Pick.SMALLEST, list());
        }
        if (cursor.take("max(")) {
            return extreme(Length.Pick.LARGEST, list());
        }
        if (cursor.take("clamp(")) {
            List<Term> three = list();
            if (three.size() != CLAMPED) {
                throw cursor.fault("clamp takes 3 distances");
            }
            Term most = extreme(Length.Pick.SMALLEST, three.subList(1, CLAMPED));
            return extreme(Length.Pick.LARGEST, List.of(three.getFirst(), most));
        }
        return written();
    }

    private Term written() throws SyntaxException {
        double number = number(cursor);
        if (cursor.take("%")) {
            return new Term.Distance(new Length.Linear(0, number * PERCENT));
        }
        String unit = cursor.takeWhile(Character::isLetter);
        if (unit.isEmpty()) {
            return new Term.Plain(number);
        }
        double pixels = scale.pixelsPer(unit);
        if (Double.isNaN(pixels)) {
            throw cursor.fault("unknown unit \"" + unit + "\"");
        }
        return new Term.Distance(Length.pixels(number * pixels));
    }

    private List<Term> list() throws SyntaxException {
        List<Term> terms = new ArrayList<>();
        do {
            terms.add(sum());
        } while (cursor.take(","));
        cursor.expect(")");
        return terms;
    }

    private Term extreme(Length.Pick pick, List<Term> terms) throws SyntaxException {
        List<Length> lengths = new ArrayList<>();
        List<Double> numbers = new ArrayList<>();
        for (Term term : terms) {
            if (term instanceof Term.Plain plain && plain.number != 0) {
                numbers.add(plain.number);
            } else {
                lengths.add(length(term));
            }
        }
        if (lengths.isEmpty()) {
            var all = numbers.stream().mapToDouble(Double::doubleValue);
            return new Term.Plain(
                    pick == Length.Pick.SMALLEST ? all.min().orElse(0) : all.max().orElse(0));
        }
        return new Term.Distance(new Length.Extreme(pick, lengths));
    }

    private Term sum() throws SyntaxException {
        cursor.skipBlanks();
        Term sum = product();
        cursor.skipBlanks();
        while (cursor.sees("+") || cursor.sees("-")) {
            int sign = cursor.sees("+") ? 1 : -1;
            cursor.expect(sign > 0 ? "+" : "-");
            cursor.skipBlanks();
            sum = plus(sum, times(product(), sign));
            cursor.skipBlanks();
        }
        return sum;
    }

    private Term product() throws SyntaxException {
        Term product = term();
        cursor.skipBlanks();
        while (cursor.sees("*") || cursor.sees("/")) {
            boolean shared = cursor.sees("/");
            cursor.expect(shared ? "/" : "*");
            cursor.skipBlanks();
            Term factor = term();
            product = shared ? times(product, 1 / plain(factor)) : multiplied(product, factor);
            cursor.skipBlanks();
        }
        return product;
    }

    private Term multiplied(Term left, Term right) throws SyntaxException {
        return left instanceof Term.Plain plain
                ? times(right, plain.number)
                : times(left, plain(right));
    }

    private double plain(Term term) throws SyntaxException {
        if (term instanceof Term.Plain plain) {
            return plain.number;
        }
        throw cursor.fault("expected a number without a unit");
    }

    private Term plus(Term left, Term right) throws SyntaxException {
        if (left instanceof Term.Plain one && right instanceof Term.Plain two) {
            return new Term.Plain(one.number + two.number);
        }
        return new Term.Distance(length(left).plus(length(right)));
    }

    private static Term times(Term term, double factor) {
        return switch (term) {
            case Term.Plain plain -> new Term.Plain(plain.number * factor);
            case Term.Distance distance -> new Term.Distance(distance.length.times(factor));
        };
    }
}
