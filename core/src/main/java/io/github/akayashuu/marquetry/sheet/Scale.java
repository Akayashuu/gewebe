package io.github.akayashuu.marquetry.sheet;

import io.github.akayashuu.marquetry.geometry.Size;

record Scale(double letters, double rootLetters, Size viewport) {
    static final Scale ANY = new Scale(1, 1, new Size(1, 1));

    private static final double HUNDREDTH = 0.01;
    private static final double INCH = 96;
    private static final double POINTS = 72;

    double pixelsPer(String unit) {
        return switch (unit) {
            case "px" -> 1;
            case "em" -> letters;
            case "ex", "ch" -> letters / 2;
            case "rem" -> rootLetters;
            case "pt" -> INCH / POINTS;
            case "vw", "dvw", "svw" -> viewport.width() * HUNDREDTH;
            case "vh", "dvh", "svh" -> viewport.height() * HUNDREDTH;
            case "vmin" -> Math.min(viewport.width(), viewport.height()) * HUNDREDTH;
            case "vmax" -> Math.max(viewport.width(), viewport.height()) * HUNDREDTH;
            default -> Double.NaN;
        };
    }
}
