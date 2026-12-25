package io.github.akayashuu.marquetry.preview;

import io.github.akayashuu.marquetry.geometry.Size;
import io.github.akayashuu.marquetry.raster.ImageCanvas;
import io.github.akayashuu.marquetry.raster.Letters;
import io.github.akayashuu.marquetry.script.Page;
import io.github.akayashuu.marquetry.source.SyntaxException;
import io.github.akayashuu.marquetry.view.Surroundings;
import java.awt.FontFormatException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Draws a page into an image: preview page.html image.png [width height [scale [ms [font]]]]. */
public final class Main {
    private static final double FRAME = 16;

    private Main() {}

    /** Draws the page named by the arguments, after letting some time pass. */
    public static void main(String[] arguments)
            throws IOException, FontFormatException, SyntaxException {
        if (arguments.length < 2) {
            System.err.println("preview page.html image.png [width height [scale [ms [font]]]]");
            System.exit(2);
        }
        Wishes wishes = Wishes.read(arguments);
        Folder folder = new Folder(wishes.page().toAbsolutePath().resolveSibling("").normalize());
        Letters letters = new Letters(wishes.font(), folder::picture);
        Size size = wishes.size();
        try (Page page =
                Page.open(
                        Files.readString(wishes.page()),
                        folder,
                        Surroundings.alone(letters),
                        size)) {
            for (double passed = 0; passed < wishes.milliseconds(); passed += FRAME) {
                page.advance(FRAME);
            }
            ImageCanvas canvas = new ImageCanvas(size, wishes.scale(), letters);
            page.view().draw(canvas);
            Path image = wishes.image();
            ImageIO.write(canvas.image(), "png", image.toFile());
        }
    }
}
