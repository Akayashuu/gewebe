package io.github.akayashuu.gewebe.raster;

import io.github.akayashuu.gewebe.geometry.Box;
import io.github.akayashuu.gewebe.style.Gradient;

final class Ramp implements Tint {
    private static final double UPRIGHT = 90;
    private static final double FLAT = 1e-9;
    private static final double LEAST = 0.001;
    private static final int STEPS = 1024;

    private final int[] colours;
    private final boolean round;
    private final double middleX;
    private final double middleY;
    private final double across;
    private final double down;

    Ramp(Box box, Gradient gradient, int[] colours) {
        this.colours = colours;
        this.round = gradient.shape() == Gradient.Shape.RADIAL;
        if (round) {
            Gradient.Reach reach = gradient.reach(box.size());
            this.middleX = box.x() + reach.x();
            this.middleY = box.y() + reach.y();
            this.across = 1 / Math.max(LEAST, reach.across());
            this.down = 1 / Math.max(LEAST, reach.down());
        } else {
            this.middleX = box.x() + box.width() / 2;
            this.middleY = box.y() + box.height() / 2;
            double angle = Math.toRadians(gradient.degrees() - UPRIGHT);
            double right = Math.cos(angle);
            double under = Math.sin(angle);
            double length =
                    Math.max(1, Math.abs(right) * box.width() + Math.abs(under) * box.height());
            this.across = Math.abs(right) < FLAT ? 0 : right / length;
            this.down = under / length;
        }
    }

    static int[] colours(Gradient gradient) {
        int[] colours = new int[STEPS + 1];
        for (int step = 0; step <= STEPS; step++) {
            colours[step] = Tint.packed(gradient.at(step / (double) STEPS));
        }
        return colours;
    }

    @Override
    public boolean level() {
        return !round && across == 0;
    }

    @Override
    public int at(double x, double y) {
        double right = (x - middleX) * across;
        double under = (y - middleY) * down;
        double place = round ? Math.sqrt(right * right + under * under) : right + under + 1.0 / 2;
        return colours[(int) Math.round(Math.clamp(place, 0, 1) * STEPS)];
    }
}
