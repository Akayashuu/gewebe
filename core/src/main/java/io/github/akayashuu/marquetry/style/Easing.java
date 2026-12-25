package io.github.akayashuu.marquetry.style;

/** How a change speeds up and slows down. */
public sealed interface Easing {
    /** The middle of a change. */
    double HALFWAY = 0.5;

    /** A curve drawn by its two handles. */
    record Curve(double x1, double y1, double x2, double y2) implements Easing {
        /** The usual one: quick at first, soft at the end. */
        public static final Easing EASE = new Curve(0.25, 0.1, 0.25, 1);

        /** The same speed all along. */
        public static final Easing LINEAR = new Curve(0, 0, 1, 1);

        private boolean straight() {
            return x1 == y1 && x2 == y2;
        }
    }

    /** Jumps instead of moving. */
    record Steps(int count, Jump jump) implements Easing {}

    /** When a step jumps. */
    enum Jump {
        /** As soon as it starts. */
        START,
        /** Once it ends. */
        END
    }

    /** How far the change is when this share of the time has passed. */
    default double at(double time) {
        return switch (this) {
            case Curve curve ->
                    time <= 0 || time >= 1 || curve.straight()
                            ? Math.clamp(time, 0, 1)
                            : solve(curve, time);
            case Steps steps -> {
                double jumps = Math.floor(time * steps.count) + (steps.jump == Jump.START ? 1 : 0);
                yield Math.clamp(jumps / steps.count, 0, 1);
            }
        };
    }

    private static double solve(Curve curve, double time) {
        double low = 0;
        double high = 1;
        while (high - low > 1.0 / Short.MAX_VALUE) {
            double middle = (low + high) / 2;
            if (axis(curve.x1, curve.x2, middle) < time) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return axis(curve.y1, curve.y2, low);
    }

    private static double axis(double first, double second, double along) {
        double left = 1 - along;
        double start = left * left * along * first;
        double end = left * along * along * second;
        return start + start + start + end + end + end + along * along * along;
    }
}
