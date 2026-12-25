package io.github.akayashuu.gewebe.sheet;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.source.Cursor;
import io.github.akayashuu.gewebe.source.SyntaxException;
import io.github.akayashuu.gewebe.style.Length;
import io.github.akayashuu.gewebe.style.Transform;
import io.github.akayashuu.gewebe.vector.Written;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Transforms {
    private static final Pattern CALL = Pattern.compile("(\\w+)\\s*\\(([^)]*)\\)");
    private static final int WHOLE = 6;

    private Transforms() {}

    static Transform read(Cursor cursor, Scale scale) throws SyntaxException {
        if (cursor.takeWord("none")) {
            return Transform.NONE;
        }
        List<Transform.Step> steps = new ArrayList<>();
        while (!cursor.done()) {
            String name = cursor.name();
            cursor.expect("(");
            List<String> parts = new ArrayList<>();
            do {
                cursor.skipBlanks();
                parts.add(cursor.takeOutside(",)").strip());
            } while (cursor.take(","));
            cursor.expect(")");
            cursor.skipBlanks();
            try {
                steps.add(step(name, parts, scale));
            } catch (SyntaxException inside) {
                throw cursor.fault(inside);
            }
        }
        return new Transform(steps);
    }

    private static Transform.Step step(String name, List<String> parts, Scale scale)
            throws SyntaxException {
        String first = parts.getFirst();
        String second = parts.size() > 1 ? parts.get(1) : "";
        return switch (name) {
            case "translate", "translate3d" ->
                    new Transform.Step.Move(length(first, scale), length(second, scale));
            case "translateX" -> new Transform.Step.Move(length(first, scale), Length.Linear.ZERO);
            case "translateY" -> new Transform.Step.Move(Length.Linear.ZERO, length(first, scale));
            case "scale" ->
                    new Transform.Step.Grow(
                            number(first), number(second.isEmpty() ? first : second));
            case "scaleX" -> new Transform.Step.Grow(number(first), 1);
            case "scaleY" -> new Transform.Step.Grow(1, number(first));
            case "rotate", "rotateZ" -> new Transform.Step.Turn(angle(first));
            case "skew" ->
                    new Transform.Step.Lean(angle(first), second.isEmpty() ? 0 : angle(second));
            case "matrix" -> new Transform.Step.Whole(matrix(parts));
            case "skewX" -> new Transform.Step.Lean(angle(first), 0);
            case "skewY" -> new Transform.Step.Lean(0, angle(first));
            default -> throw Cursor.over(name).fault("unknown transformation \"" + name + "\"");
        };
    }

    static Transform attribute(String written) {
        List<Transform.Step> steps = new ArrayList<>();
        Matcher found = CALL.matcher(written);
        while (found.find()) {
            List<Double> given = Written.numbers(found.group(2));
            if (!given.isEmpty()) {
                steps.add(new Transform.Step.Whole(called(found.group(1), given)));
            }
        }
        return new Transform(steps);
    }

    private static Matrix called(String name, List<Double> given) {
        double first = given.getFirst();
        double second = given.size() > 1 ? given.get(1) : 0;
        return switch (name) {
            case "translate" -> Matrix.move(first, second);
            case "scale" -> Matrix.grow(first, given.size() > 1 ? second : first);
            case "rotate" ->
                    given.size() > 2
                            ? Matrix.turn(first).about(second, given.get(2))
                            : Matrix.turn(first);
            case "skewX" -> Matrix.lean(first, 0);
            case "skewY" -> Matrix.lean(0, first);
            case "matrix" -> given.size() < WHOLE ? Matrix.NONE : matrix(given.iterator());
            default -> Matrix.NONE;
        };
    }

    private static Matrix matrix(List<String> parts) throws SyntaxException {
        if (parts.size() != WHOLE) {
            throw Cursor.over("").fault("a matrix has 6 numbers");
        }
        List<Double> numbers = new ArrayList<>();
        for (String part : parts) {
            numbers.add(number(part));
        }
        return matrix(numbers.iterator());
    }

    private static Matrix matrix(Iterator<Double> given) {
        return new Matrix(
                given.next(), given.next(), given.next(), given.next(), given.next(), given.next());
    }

    private static Length length(String written, Scale scale) throws SyntaxException {
        return written.isEmpty() ? Length.Linear.ZERO : Lengths.read(Cursor.over(written), scale);
    }

    private static double number(String written) throws SyntaxException {
        return Lengths.amount(Cursor.over(written));
    }

    private static double angle(String written) throws SyntaxException {
        Cursor cursor = Cursor.over(written);
        double number = Lengths.number(cursor);
        return Blends.degrees(cursor, cursor.takeWhile(Character::isLetter), number);
    }
}
