package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.source.Cursor;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.style.Length;
import io.github.akayashuu.marquetry.style.Transform;
import java.util.ArrayList;
import java.util.List;

final class Transforms {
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
            case "skewX" -> new Transform.Step.Lean(angle(first), 0);
            case "skewY" -> new Transform.Step.Lean(0, angle(first));
            default -> throw Cursor.over(name).fault("unknown transformation \"" + name + "\"");
        };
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
        return Fills.angle(cursor, cursor.takeWhile(Character::isLetter), number);
    }
}
