package io.github.akayashuu.marquetry.preview;

import io.github.akayashuu.marquetry.geometry.Size;
import java.awt.Font;
import java.awt.FontFormatException;
import java.io.IOException;
import java.nio.file.Path;

record Wishes(Path page, Path image, Size size, double scale, double milliseconds, Font font) {
    private static final int WIDTH = 2;
    private static final int HEIGHT = 3;
    private static final int SCALE = 4;
    private static final int TIME = 5;
    private static final int FONT = 6;

    static Wishes read(String[] arguments) throws IOException, FontFormatException {
        Size size = new Size(number(arguments, WIDTH, "480"), number(arguments, HEIGHT, "270"));
        Font font =
                arguments.length > FONT
                        ? Font.createFont(Font.TRUETYPE_FONT, Path.of(arguments[FONT]).toFile())
                        : new Font(Font.SANS_SERIF, Font.PLAIN, 1);
        return new Wishes(
                Path.of(arguments[0]),
                Path.of(arguments[1]),
                size,
                number(arguments, SCALE, "2"),
                number(arguments, TIME, "0"),
                font);
    }

    private static double number(String[] arguments, int rank, String usual) {
        return Double.parseDouble(arguments.length > rank ? arguments[rank] : usual);
    }
}
