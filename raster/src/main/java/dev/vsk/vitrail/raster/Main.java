package dev.vsk.vitrail.raster;

import dev.vsk.vitrail.dom.Markup;
import dev.vsk.vitrail.geometry.Size;
import dev.vsk.vitrail.source.SyntaxException;
import dev.vsk.vitrail.style.Stylesheet;
import dev.vsk.vitrail.view.View;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Shows a page as an image: markup, style sheet, font file, image to write, width, height. */
public final class Main {
    private static final int ARGUMENTS = 6;
    private static final int TILE = 8;
    private static final double SCALE = 3;

    private Main() {}

    /** Draws the page named by the arguments. */
    public static void main(String[] arguments)
            throws IOException, FontFormatException, SyntaxException {
        if (arguments.length != ARGUMENTS) {
            throw new IllegalArgumentException("markup sheet font image width height");
        }
        int at = 0;
        String markup = Files.readString(Path.of(arguments[at++]));
        String sheet = Files.readString(Path.of(arguments[at++]));
        Font font = Font.createFont(Font.TRUETYPE_FONT, Path.of(arguments[at++]).toFile());
        Path image = Path.of(arguments[at++]);
        Size size = new Size(Integer.parseInt(arguments[at++]), Integer.parseInt(arguments[at]));
        Letters letters = new Letters(font);
        View view = new View(Markup.parse(markup), Stylesheet.parse(sheet), letters, size);
        ImageCanvas canvas =
                new ImageCanvas(size, SCALE, new ImageCanvas.Supplies(letters, Main::tile));
        view.draw(canvas);
        ImageIO.write(canvas.image(), "png", image.toFile());
    }

    private static BufferedImage tile(String source) {
        BufferedImage tile = new BufferedImage(TILE, TILE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D pen = tile.createGraphics();
        pen.setColor(Color.getHSBColor(source.hashCode() % TILE / (float) TILE, 1, 1));
        pen.fillOval(0, 0, TILE, TILE);
        pen.dispose();
        return tile;
    }
}
