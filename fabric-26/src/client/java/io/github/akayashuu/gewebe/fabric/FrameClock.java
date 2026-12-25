package io.github.akayashuu.gewebe.fabric;

import net.minecraft.util.Util;

final class FrameClock {
    private static final double LONGEST_FRAME = 100;
    private static final double NANOS = 1.0E6;

    private long before = Util.getNanos();

    double passed() {
        long now = Util.getNanos();
        double passed = Math.min(LONGEST_FRAME, (now - before) / NANOS);
        before = now;
        return passed;
    }
}
