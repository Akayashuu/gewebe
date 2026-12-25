package io.github.akayashuu.gewebe.vector;

import io.github.akayashuu.gewebe.geometry.Matrix;
import io.github.akayashuu.gewebe.geometry.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the short way paths and numbers are written. */
public final class Written {
    private static final Pattern NUMBER =
            Pattern.compile("[-+]?(?:\\d+\\.?\\d*|\\.\\d+)(?:[eE][-+]?\\d+)?");
    private static final String BETWEEN = " ,\t\r\n\f";

    private final String text;
    private final Path path = new Path();
    private int at;
    private Point held = Point.ZERO;
    private char before = ' ';

    private Written(String text) {
        this.text = text;
    }

    /** Every number of a text, in order. */
    public static List<Double> numbers(String text) {
        List<Double> numbers = new ArrayList<>();
        Matcher found = NUMBER.matcher(text);
        while (found.find()) {
            numbers.add(Double.parseDouble(found.group()));
        }
        return numbers;
    }

    /** The path written with letters and numbers, up to the first mistake. */
    public static Path path(String text) {
        Written written = new Written(text);
        written.read();
        return written.path;
    }

    private void read() {
        char letter = ' ';
        while (true) {
            skip();
            if (at >= text.length()) {
                return;
            }
            char next = text.charAt(at);
            if (Character.isLetter(next)) {
                letter = next;
                at++;
            } else if (letter == 'M' || letter == 'm') {
                letter = letter == 'M' ? 'L' : 'l';
            } else if (letter == 'Z' || letter == 'z') {
                return;
            }
            if (!step(letter)) {
                return;
            }
            before = Character.toUpperCase(letter);
        }
    }

    private boolean step(char letter) {
        char kind = Character.toUpperCase(letter);
        if (kind == 'Z') {
            path.close();
            return true;
        }
        if (kind == 'A') {
            return arc(letter);
        }
        int count = count(kind);
        double[] given = new double[count];
        for (int one = 0; one < count; one++) {
            given[one] = number();
            if (Double.isNaN(given[one])) {
                return false;
            }
        }
        if (count == 0) {
            return false;
        }
        Point from = Character.isLowerCase(letter) ? path.last() : Point.ZERO;
        go(kind, given, from);
        return true;
    }

    private static int count(char kind) {
        return switch (kind) {
            case 'M', 'L', 'T' -> 2;
            case 'H', 'V' -> 1;
            case 'S', 'Q' -> 2 * 2;
            case 'C' -> 2 * 2 + 2;
            default -> 0;
        };
    }

    private void go(char kind, double[] given, Point from) {
        Point now = path.last();
        Point end = given.length < 2 ? now : point(given, given.length - 2, from);
        switch (kind) {
            case 'M' -> path.move(end);
            case 'L' -> path.line(end);
            case 'H' -> path.line(new Point(from.x() + given[0], now.y()));
            case 'V' -> path.line(new Point(now.x(), from.y() + given[0]));
            case 'C' -> {
                held = point(given, 2, from);
                path.curve(point(given, 0, from), held, end);
            }
            case 'S' -> {
                Point first = before == 'C' || before == 'S' ? mirrored(now) : now;
                held = point(given, 0, from);
                path.curve(first, held, end);
            }
            case 'Q' -> {
                held = point(given, 0, from);
                path.bend(held, end);
            }
            default -> {
                held = before == 'Q' || before == 'T' ? mirrored(now) : now;
                path.bend(held, end);
            }
        }
    }

    private Point mirrored(Point now) {
        return new Point(2 * now.x() - held.x(), 2 * now.y() - held.y());
    }

    private static Point point(double[] given, int start, Point from) {
        return new Point(from.x() + given[start], from.y() + given[start + 1]);
    }

    private boolean arc(char letter) {
        Point from = path.last();
        double across = Math.abs(number());
        double down = Math.abs(number());
        double degrees = number();
        int large = flag();
        int clockwise = flag();
        double x = number();
        double y = number();
        if (Double.isNaN(across + down + degrees + x + y) || large < 0 || clockwise < 0) {
            return false;
        }
        boolean moved = Character.isLowerCase(letter);
        Point to = moved ? new Point(from.x() + x, from.y() + y) : new Point(x, y);
        if (across == 0 || down == 0 || from.equals(to)) {
            path.line(to);
            return true;
        }
        Path.Oval oval = new Path.Oval(from, across, down, degrees);
        sweep(oval, to, large == clockwise ? -1 : 1, clockwise == 1 ? 1 : -1);
        return true;
    }

    private void sweep(Path.Oval oval, Point to, int side, int way) {
        Point from = oval.centre();
        Matrix turned = Matrix.turn(oval.degrees()).around(Matrix.grow(oval.across(), oval.down()));
        Point start = turned.undo(from);
        Point end = turned.undo(to);
        double half = Math.hypot(end.x() - start.x(), end.y() - start.y()) / 2;
        double grown = Math.max(1, half);
        double high = Math.sqrt(Math.max(0, grown * grown - half * half)) * side / half / 2;
        Point centre =
                new Point(
                        (start.x() + end.x()) / 2 - high * (end.y() - start.y()),
                        (start.y() + end.y()) / 2 + high * (end.x() - start.x()));
        double first = Math.atan2(start.y() - centre.y(), start.x() - centre.x());
        double last = Math.atan2(end.y() - centre.y(), end.x() - centre.x());
        double sweep = last - first;
        if (sweep * way < 0) {
            sweep += way * 2 * Math.PI;
        }
        path.around(
                new Path.Oval(
                        turned.apply(centre),
                        oval.across() * grown,
                        oval.down() * grown,
                        oval.degrees()),
                first,
                sweep);
    }

    private int flag() {
        skip();
        if (at < text.length() && (text.charAt(at) == '0' || text.charAt(at) == '1')) {
            return text.charAt(at++) - '0';
        }
        return -1;
    }

    private double number() {
        skip();
        Matcher found = NUMBER.matcher(text).region(at, text.length());
        if (!found.lookingAt()) {
            return Double.NaN;
        }
        at = found.end();
        return Double.parseDouble(found.group());
    }

    private void skip() {
        while (at < text.length() && BETWEEN.indexOf(text.charAt(at)) >= 0) {
            at++;
        }
    }
}
