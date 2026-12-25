package io.github.akayashuu.marquetry.fabric;

import net.minecraft.util.Util;

final class FrameClock {
    private static final double LONGEST_FRAME = 100;
    private static final double NANOS = 1.0E6;

    private long before = Util.getMeasuringTimeNano();

    double passed() {
        long now = Util.getMeasuringTimeNano();
        double passed = Math.min(LONGEST_FRAME, (now - before) / NANOS);
        before = now;
        return passed;
    }
}
