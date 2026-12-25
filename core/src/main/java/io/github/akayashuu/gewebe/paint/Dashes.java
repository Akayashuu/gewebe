package io.github.akayashuu.gewebe.paint;

import io.github.akayashuu.gewebe.geometry.Point;
import io.github.akayashuu.gewebe.style.Colour;
import java.util.ArrayList;
import java.util.List;

final class Dashes {
    private static final double CLOSE = 1.0E-6;
    private static final double THICK = 3;
    private static final double LONG = 2;
    private static final double LONG_THIN = 3;
    private static final int ROUND = 12;

    enum Ends {
        OPEN,
        JOINED
    }

    private final Canvas canvas;
    private final double width;
    private final Colour colour;

    Dashes(Canvas canvas, double width, Colour colour) {
        this.canvas = canvas;
        this.width = width;
        this.colour = colour;
    }

    void dashed(Trail trail, Ends ends) {
        double dash = width * (width >= THICK ? LONG : LONG_THIN);
        pieces(trail, ends, dash, width >= THICK ? width : width * LONG);
    }

    void dotted(Trail trail, Ends ends) {
        if (width < THICK) {
            pieces(trail, ends, width, width);
            return;
        }
        double around = ends == Ends.JOINED ? trail.length() : trail.length() - width;
        double gap = gap(new Room(around, ends), 0, width * 2);
        double start = ends == Ends.JOINED ? 0 : width / 2;
        for (double at = start; at < start + around + (ends == Ends.JOINED ? -1 : 1); at += gap) {
            double place = Math.min(at, trail.length());
            List<Point> middle = trail.points(place, Math.max(place, 0) + CLOSE, 0);
            if (!middle.isEmpty()) {
                dot(middle.getFirst());
            }
        }
    }

    private void pieces(Trail trail, Ends ends, double dash, double wanted) {
        double whole = trail.length();
        double gap = gap(new Room(whole, ends), dash, wanted);
        for (double at = 0; at < whole - CLOSE; at += dash + gap) {
            double end = Math.min(whole, at + dash);
            canvas.ribbon(
                    trail.points(at, end, width / 2), trail.points(at, end, -width / 2), colour);
        }
    }

    private void dot(Point centre) {
        List<Point> above = new ArrayList<>();
        List<Point> below = new ArrayList<>();
        for (int step = 0; step <= ROUND; step++) {
            double angle = Math.PI * step / ROUND;
            double across = centre.x() - Math.cos(angle) * width / 2;
            double down = Math.sin(angle) * width / 2;
            above.add(new Point(across, centre.y() - down));
            below.add(new Point(across, centre.y() + down));
        }
        canvas.ribbon(above, below, colour);
    }

    private record Room(double length, Ends ends) {}

    private static double gap(Room room, double dash, double wanted) {
        boolean joined = room.ends == Ends.JOINED;
        double space = joined ? room.length : room.length + wanted;
        double few = Math.max(1, Math.floor(space / (dash + wanted)));
        double most = few + 1;
        double fewGaps = joined ? few : few - 1;
        double mostGaps = joined ? most : most - 1;
        double wide = fewGaps <= 0 ? Double.MAX_VALUE : (room.length - few * dash) / fewGaps;
        double tight = (room.length - most * dash) / mostGaps;
        boolean wider = tight <= 0 || Math.abs(wide - wanted) < Math.abs(tight - wanted);
        return wider ? wide : tight;
    }
}
