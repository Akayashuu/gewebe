package dev.vsk.vitrail.style;

import dev.vsk.vitrail.geometry.Size;

record Scale(double letters, Size viewport) {
    private static final double HUNDREDTH = 0.01;

    double pixelsPer(String unit) {
        return switch (unit) {
            case "", "px" -> 1;
            case "em" -> letters;
            case "vw" -> viewport.width() * HUNDREDTH;
            case "vh" -> viewport.height() * HUNDREDTH;
            default -> Double.NaN;
        };
    }
}
